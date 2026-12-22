package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.world.phys.Vec3;
import java.util.Map;

/** Emotes: movimiento del cuerpo del jugador segun pistas {base, amplitud, frecuencia, fase, grados/s}. */
public class Emotes {
    private record Active(Look.Emote emote, long start) {}
    private static Active local;

    /** Veces que se aplico un emote al modelo (diagnostico). */
    public static int applied;

    public static boolean active() { return local != null; }

    public static void play(Look.Emote e) {
        Minecraft mc = Minecraft.getInstance();
        if (local != null && BoatEmote.is(local.emote)) BoatEmote.onStop(mc);
        local = new Active(e, System.currentTimeMillis());
        if (BoatEmote.is(e)) { FreeLook.stop(mc); BoatEmote.onStart(mc); } // el bote se conduce con el raton: camara normal en tercera persona
        else if (mc.player != null) FreeLook.start(mc); // la camara pasa a free look para ver el emote
        Cloud.sendEmote(e.id());
    }

    public static void stop() {
        if (local == null) return;
        boolean boat = BoatEmote.is(local.emote);
        local = null;
        if (boat) BoatEmote.onStop(Minecraft.getInstance());
        FreeLook.stop(Minecraft.getInstance());
        Cloud.sendEmote("");
    }

    /** El bote es mi emote ahora. */
    static boolean boatLocal() { return local != null && BoatEmote.is(local.emote); }
    /** Segundos desde que empece mi emote. */
    static double localTime() { return local == null ? 0 : (System.currentTimeMillis() - local.start) / 1000.0; }
    /** Cuando empezo el emote del bote de este jugador (-1 si no lo esta haciendo). */
    static long boatStart(AbstractClientPlayer p) { Active a = of(p); return a != null && BoatEmote.is(a.emote) ? a.start : -1; }

    /** Mi emote se corta al agacharme, caminar o cuando termina. */
    private static long lastSmoke;

    /** Humito del emote "fumar" (de ti y de los demas), una vez cada 1.5 s. */
    private static void smoke(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        if (now == lastSmoke || now % 30 != 0) return;
        lastSmoke = now;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p.distanceToSqr(mc.player) > 24 * 24) continue;
            Active a = of(p);
            if (a == null || !"fumar".equals(a.emote.id())) continue;
            double yaw = Math.toRadians(p.yBodyRot);
            for (int i = 0; i < 2; i++)
                Compat.particle(mc.level, net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, p.getX() - Math.sin(yaw) * 0.32, p.getEyeY() - 0.12, p.getZ() + Math.cos(yaw) * 0.32, 0, 0.02 + 0.01 * i, 0);
        }
    }

    /** Audio de los emotes que lo tienen: en bucle mientras dura, para ti y para los jugadores cercanos. */
    private static void sound(Minecraft mc) {
        if (mc.level == null || mc.player == null || !Config.data.emoteSound || Config.data.emoteVolume <= 0f) { EmoteSound.stopAll(); return; }
        java.util.Set<java.util.UUID> on = new java.util.HashSet<>();
        for (AbstractClientPlayer p : mc.level.players()) {
            double d2 = p.distanceToSqr(mc.player);
            if (d2 > 25 * 25) continue; // los emotes se oyen hasta 25 bloques
            Active a = of(p);
            if (a == null) continue;
            double t = (System.currentTimeMillis() - a.start) / 1000.0;
            if (!a.emote.loop() && t > a.emote.dur() + 0.3) continue;
            on.add(p.getUUID());
            EmoteSound.play(p.getUUID(), a.emote.id(), a.start, Math.sqrt(d2));
        }
        EmoteSound.retain(on);
    }

    public static void tick(Minecraft mc) {
        smoke(mc);
        sound(mc);
        if (local == null) return;
        if (mc.player == null) { local = null; return; }
        double t = (System.currentTimeMillis() - local.start) / 1000.0;
        if (BoatEmote.is(local.emote)) { if (mc.player.isShiftKeyDown()) stop(); return; } // el bote dura hasta que lo canceles (lo demas lo mira BoatEmote)
        Vec3 v = mc.player.getDeltaMovement();
        boolean moving = t > 0.3 && v.x * v.x + v.z * v.z > 0.004;
        if (mc.player.isShiftKeyDown() || moving || (!local.emote.loop() && t > local.emote.dur() + 0.6)) stop();
    }

    private static Active of(AbstractClientPlayer p) {
        if (p == Minecraft.getInstance().player) return local;
        Looks.Remote r = Looks.REMOTE.get(V264.str(p.getName()).toLowerCase());
        if (r == null || r.look == null || r.emoteId == null) return null;
        Look.Emote e = r.look.emote(r.emoteId);
        return e == null ? null : new Active(e, r.emoteStart);
    }

    /** Un eje: {base, amplitud, frecuencia, fase, grados/s} (una onda) o, con mas de 8 numeros, fotogramas clave
     *  {base, 0, periodo, 0, 0, t0, v0, t1, v1, ...} que se repiten cada periodo (curva suave Hermite). */
    static double angle(double[] tr, double t) {
        if (tr.length < 9) return tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + tr[4] * t;
        int n = (tr.length - 5) / 2;
        double per = tr[2] > 0 ? tr[2] : 1, x = ((t % per) + per) % per;
        int i = -1;
        for (int j = 0; j < n; j++) if (kt(tr, n, per, j) <= x) i = j;
        double t0 = kt(tr, n, per, i), t1 = kt(tr, n, per, i + 1), h = t1 - t0;
        if (h <= 0) h = 1e-6;
        double u = (x - t0) / h, u2 = u * u, u3 = u2 * u;
        double v0 = kv(tr, n, i), v1 = kv(tr, n, i + 1);
        double m0 = (v1 - kv(tr, n, i - 1)) / (t1 - kt(tr, n, per, i - 1)) * h;
        double m1 = (kv(tr, n, i + 2) - v0) / (kt(tr, n, per, i + 2) - t0) * h;
        return tr[0] + (2 * u3 - 3 * u2 + 1) * v0 + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * v1 + (u3 - u2) * m1;
    }
    private static double kt(double[] tr, int n, double per, int i) { return tr[5 + 2 * Math.floorMod(i, n)] + per * Math.floorDiv(i, n); }
    private static double kv(double[] tr, int n, int i) { return tr[6 + 2 * Math.floorMod(i, n)]; }

    private static void blend(ModelPart part, double[][] tr, double t, double k) {
        part.xRot += (float) ((Math.toRadians(angle(tr[0], t)) - part.xRot) * k);
        part.yRot += (float) ((Math.toRadians(angle(tr[1], t)) - part.yRot) * k);
        part.zRot += (float) ((Math.toRadians(angle(tr[2], t)) - part.zRot) * k);
    }

    /** Se llama justo despues de que Minecraft coloque el modelo del jugador. */
    public static void apply(AbstractClientPlayer p, PlayerModel m) {
        BoatEmote.unhide(m); // el bote en primera persona esconde partes: vuelven a verse en cada cuadro
        Limbs.unhide();      // lo mismo con los brazos / piernas que se dibujan doblados
        if (BoatEmote.handNow) return; // la mano de primera persona: tal cual
        FreeLook.headFix(p, m);
        Active a = of(p);
        if (a == null) { Limbs.set(p, m, null); return; }
        Look.Emote e = a.emote;
        applied++;
        if (BoatEmote.is(e)) { Limbs.set(p, m, null); BoatEmote.pose(p, m); layers(m); return; }
        double t = (System.currentTimeMillis() - a.start) / 1000.0;
        if (!e.loop() && t > e.dur() + 0.6) { Limbs.set(p, m, null); return; }
        double k = Math.min(1.0, t / 0.25);
        if (!e.loop() && t > e.dur()) k = Math.max(0.0, 1.0 - (t - e.dur()) / 0.3);
        double tc = e.loop() ? t : Math.min(t, e.dur());
        for (Map.Entry<String, double[][]> en : e.tracks().entrySet()) {
            ModelPart part = switch (en.getKey()) {
                case "Head" -> m.head;
                case "Body" -> m.body;
                case "RightArm" -> m.rightArm;
                case "LeftArm" -> m.leftArm;
                case "RightLeg" -> m.rightLeg;
                case "LeftLeg" -> m.leftLeg;
                default -> null;
            };
            if (part != null) blend(part, en.getValue(), tc, k);
        }
        layers(m);
        // codos y rodillas: angulo de la mitad de abajo (se mezcla igual que el resto al empezar / terminar)
        float[][] b = new float[4][];
        for (int i = 0; i < 4; i++) {
            double[][] tr = e.tracks().get(Limbs.JOINT[i]);
            if (tr == null) continue;
            b[i] = new float[]{(float) (Math.toRadians(angle(tr[0], tc)) * k), (float) (Math.toRadians(angle(tr[1], tc)) * k), (float) (Math.toRadians(angle(tr[2], tc)) * k)};
        }
        Limbs.set(p, m, b);
    }

    /** Las capas de ropa copian la parte base: se vuelven a copiar con el emote aplicado. */
    private static void layers(PlayerModel m) {
        layer(m.hat, m.head, "hat");
        layer(m.jacket, m.body, "jacket");
        layer(m.leftSleeve, m.leftArm, "left_sleeve");
        layer(m.rightSleeve, m.rightArm, "right_sleeve");
        layer(m.leftPants, m.leftLeg, "left_pants");
        layer(m.rightPants, m.rightLeg, "right_pants");
    }

    /** En las versiones nuevas la capa de ropa es hija de la parte base (ya la sigue sola); copiarla otra vez la duplicaria. */
    static void layer(ModelPart dst, ModelPart src, String name) {
        if (src.hasChild(name)) return;
        Compat.copy(dst, src);
    }
}
