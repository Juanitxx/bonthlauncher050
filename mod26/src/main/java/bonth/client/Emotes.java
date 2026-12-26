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
    /** Variante que me toco en mi emote actual (Rock Paper Scissors). */
    private static int localVar;

    /** Veces que se aplico un emote al modelo (diagnostico). */
    public static int applied;

    public static boolean active() { return local != null; }

    public static void play(Look.Emote e) {
        Minecraft mc = Minecraft.getInstance();
        if (local != null && BoatEmote.is(local.emote)) BoatEmote.onStop(mc);
        local = new Active(e, System.currentTimeMillis());
        if (BoatEmote.is(e)) { FreeLook.stop(mc); BoatEmote.onStart(mc); } // el bote se conduce con el raton: camara normal en tercera persona
        else if (mc.player != null) FreeLook.start(mc); // la camara pasa a free look para ver el emote
        localVar = e.variants() > 1 ? java.util.concurrent.ThreadLocalRandom.current().nextInt(e.variants()) : 0; // al azar cada vez, igual para todos
        Cloud.sendEmote(e.variants() > 1 ? e.id() + "~" + localVar : e.id());
    }

    public static void stop() {
        if (local == null) return;
        boolean boat = BoatEmote.is(local.emote);
        local = null;
        if (boat) BoatEmote.onStop(Minecraft.getInstance());
        FreeLook.stop(Minecraft.getInstance());
        Cloud.sendEmote("");
    }

    /** El 67 de este jugador ya esta en marcha (para dibujar el 6 y el 7 encima de sus manos). */
    public static boolean sixOn(AbstractClientPlayer p) { Active a = of(p); return a != null && "sesenta-siete".equals(a.emote.id()) && System.currentTimeMillis() - a.start > 250; }

    /** El bote es mi emote ahora. */
    static boolean boatLocal() { return local != null && BoatEmote.is(local.emote); }
    /** Segundos desde que empece mi emote. */
    static double localTime() { return local == null ? 0 : (System.currentTimeMillis() - local.start) / 1000.0; }
    /** Cuando empezo el emote del bote de este jugador (-1 si no lo esta haciendo). */
    /** El Mini Kart es mi emote ahora. */
    static boolean kartLocal() { return local != null && KartEmote.is(local.emote); }
    /** Cuando empezo el Mini Kart de este jugador (-1 si no lo esta haciendo). */
    static long kartStart(AbstractClientPlayer p) { Active a = of(p); return a != null && KartEmote.is(a.emote) ? a.start : -1; }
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

    /** Corazones del emote "kiss-toss": salen de la boca una sola vez, cuando la mano se despega de los labios (~1.15 s). */
    private static final java.util.Map<java.util.UUID, Long> kissDone = new java.util.HashMap<>();
    private static void kiss(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p.distanceToSqr(mc.player) > 32 * 32) continue;
            Active a = of(p);
            if (a == null || !"kiss-toss".equals(a.emote.id())) continue;
            double t = (System.currentTimeMillis() - a.start) / 1000.0;
            if (t < 1.15 || t > 1.7) continue;
            Long done = kissDone.get(p.getUUID());
            if (done != null && done == a.start) continue;
            kissDone.put(p.getUUID(), a.start);
            double yaw = Math.toRadians(p.yBodyRot), fx = -Math.sin(yaw), fz = Math.cos(yaw);
            for (int i = 0; i < 3; i++)
                Compat.particle(mc.level, net.minecraft.core.particles.ParticleTypes.HEART, p.getX() + fx * (0.45 + 0.3 * i) + fz * (i - 1) * 0.15, p.getEyeY() - 0.2 + 0.2 * i, p.getZ() + fz * (0.45 + 0.3 * i) - fx * (i - 1) * 0.15, fx * 0.04, 0.02, fz * 0.04);
        }
        if (kissDone.size() > 64) kissDone.clear();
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
            EmoteSound.play(p.getUUID(), a.emote.id(), a.start, Math.sqrt(d2), a.emote.intro(), a.emote.dur());
        }
        EmoteSound.retain(on);
    }

    public static void tick(Minecraft mc) {
        smoke(mc);
        kiss(mc);
        sound(mc);
        if (local == null) return;
        if (mc.player == null) { local = null; return; }
        double t = (System.currentTimeMillis() - local.start) / 1000.0;
        if (BoatEmote.is(local.emote)) { if (mc.player.isShiftKeyDown()) stop(); return; } // el bote dura hasta que lo canceles (lo demas lo mira BoatEmote)
        Vec3 v = mc.player.getDeltaMovement();
        boolean moving = t > 0.3 && v.x * v.x + v.z * v.z > 0.004;
        if (mc.player.isShiftKeyDown() || moving || (!local.emote.loop() && t > local.emote.dur() + 0.6)) stop();
    }

    private static int variantOf(AbstractClientPlayer p) {
        if (p == Minecraft.getInstance().player) return localVar;
        Looks.Remote r = Looks.REMOTE.get(V264.str(p.getName()).toLowerCase());
        return r == null ? 0 : r.emoteVar;
    }
    /** Objetos "v<n>..." de un emote con variantes: solo se dibujan los de la variante que toco. */
    public static boolean propOn(Look.Emote e, String id, int v) {
        if (e.variants() < 2 || id.length() < 2 || id.charAt(0) != 'v' || !Character.isDigit(id.charAt(1))) return true;
        return id.charAt(1) - '0' == v;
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
        // el emote Street Baller mueve estos pivotes: aqui vuelven a su sitio
        m.head.x = 0f; m.head.z = 0f; m.body.x = 0f; m.body.z = 0f; m.rightLeg.x = -1.9f; m.leftLeg.x = 1.9f;
        Active a = of(p);
        if (a == null) { Limbs.set(p, m, null); KartEmote.exitPose(p, m); return; } // si se acaba de bajar del kart, el saltito
        Look.Emote e = a.emote;
        applied++;
        if (BoatEmote.is(e)) { Limbs.set(p, m, null); BoatEmote.pose(p, m); layers(m); return; }
        double t = (System.currentTimeMillis() - a.start) / 1000.0;
        if (!e.loop() && t > e.dur() + 0.6) { Limbs.set(p, m, null); return; }
        double k = Math.min(1.0, t / 0.25);
        if (!e.loop() && t > e.dur()) k = Math.max(0.0, 1.0 - (t - e.dur()) / 0.3);
        double tc = emoteTime(e, t);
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
        body(m, e, tc, k);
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

    /** Pistas Root (todo el cuerpo se mueve, en pixeles) y Waist (el torso con cabeza y brazos se dobla desde la cadera). */
    private static void body(PlayerModel m, Look.Emote e, double tc, double k) {
        double[][] wt = e.tracks().get("Waist"), rt = e.tracks().get("Root");
        if (wt != null) {
            double w = Math.toRadians(angle(wt[0], tc)) * k;
            for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) {
                float[] pv = waistPivot(w, part.y, part.z); part.y = pv[0]; part.z = pv[1];
                double[] r = waistRot(w, part.xRot, part.yRot, part.zRot); part.xRot = (float) r[0]; part.yRot = (float) r[1]; part.zRot = (float) r[2];
            }
        }
        double[][] rr = e.tracks().get("RootR");
        if (rr != null) { // todo el cuerpo gira alrededor de la cadera (montado en el toro)
            double[] R = mat(Math.toRadians(angle(rr[0], tc)) * k, Math.toRadians(angle(rr[1], tc)) * k, Math.toRadians(angle(rr[2], tc)) * k);
            for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
                double px = part.x, dy = part.y - 12.0, pz = part.z;
                part.x = (float) (R[0] * px + R[1] * dy + R[2] * pz); part.y = (float) (12.0 + R[3] * px + R[4] * dy + R[5] * pz); part.z = (float) (R[6] * px + R[7] * dy + R[8] * pz);
                double[] r = compose(R, part.xRot, part.yRot, part.zRot); part.xRot = (float) r[0]; part.yRot = (float) r[1]; part.zRot = (float) r[2];
            }
        }
        if (rt != null) {
            float dx = (float) (angle(rt[0], tc) * k), dy = (float) (angle(rt[1], tc) * k), dz = (float) (angle(rt[2], tc) * k);
            for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) { part.x -= dx; part.y -= dy; part.z += dz; }
        }
    }


    /** Matriz de giro (fila por fila) Rz(z) Ry(y) Rx(x), como gira Minecraft una parte. */
    static double[] mat(double x, double y, double z) {
        double cx = Math.cos(x), sx = Math.sin(x), cy = Math.cos(y), sy = Math.sin(y), cz = Math.cos(z), sz = Math.sin(z);
        return new double[]{cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx, sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx, -sy, cy * sx, cy * cx};
    }
    /** Giro R aplicado encima del giro propio de la parte (R * Rz Ry Rx): devuelve {x, y, z} en radianes. */
    static double[] compose(double[] R, double x, double y, double z) {
        double[] A = mat(x, y, z), M = new double[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) M[i * 3 + j] = R[i * 3] * A[j] + R[i * 3 + 1] * A[3 + j] + R[i * 3 + 2] * A[6 + j];
        return new double[]{Math.atan2(M[7], M[8]), Math.asin(Math.max(-1.0, Math.min(1.0, -M[6]))), Math.atan2(M[3], M[0])};
    }

    /** Gira (pitch) una parte alrededor de la cadera: mueve su pivote y compone el giro (Rx(w) * Rz Ry Rx de la parte). */
    static double[] waistRot(double w, double x, double y, double z) {
        double cx = Math.cos(x), sx = Math.sin(x), cy = Math.cos(y), sy = Math.sin(y), cz = Math.cos(z), sz = Math.sin(z), cw = Math.cos(w), sw = Math.sin(w);
        double a10 = sz * cy, a11 = sz * sy * sx + cz * cx, a12 = sz * sy * cx - cz * sx, a20 = -sy, a21 = cy * sx, a22 = cy * cx;
        double m00 = cz * cy, m10 = cw * a10 - sw * a20, m20 = sw * a10 + cw * a20, m21 = sw * a11 + cw * a21, m22 = sw * a12 + cw * a22;
        return new double[]{Math.atan2(m21, m22), Math.asin(Math.max(-1.0, Math.min(1.0, -m20))), Math.atan2(m10, m00)};
    }
    static float[] waistPivot(double w, float py, float pz) {
        double c = Math.cos(w), s = Math.sin(w), dy = py - 12.0, dz = pz;
        return new float[]{(float) (12.0 + dy * c - dz * s), (float) (dy * s + dz * c)};
    }

    /** Tiempo dentro del emote: sin bucle se queda en el final; con intro, la intro va una vez y despues se repite [intro, dur). */
    static double emoteTime(Look.Emote e, double t) {
        if (!e.loop()) return Math.min(t, e.dur());
        if (e.intro() > 0 && e.dur() > e.intro() + 0.05 && t >= e.intro()) return e.intro() + (t - e.intro()) % (e.dur() - e.intro());
        return t;
    }

    /** Objetos del emote (Saxophone) para dibujar ahora: el emote y su tiempo, o null. */
    public record PropsNow(Look.Emote emote, double tc, int variant) {}
    public static PropsNow props(AbstractClientPlayer p) {
        Active a = of(p); if (a == null || a.emote.props() == null || a.emote.props().isEmpty()) return null;
        double t = (System.currentTimeMillis() - a.start) / 1000.0;
        if (t < 0 || (!a.emote.loop() && t > a.emote.dur())) return null;
        return new PropsNow(a.emote, emoteTime(a.emote, t), variantOf(p));
    }

    /** Pelota del emote (pistas Ball = centro en pixeles como el visor, BallK = [giro/10, escala]): {x, y, z, giro, escala} o null. */
    public static double[] ball(AbstractClientPlayer p) {
        Active a = of(p); if (a == null) return null;
        double[][] b = a.emote.tracks().get("Ball"), bk = a.emote.tracks().get("BallK");
        if (b == null || bk == null) return null;
        double t = (System.currentTimeMillis() - a.start) / 1000.0;
        if (t < 0 || t > a.emote.dur()) return null;
        double k = angle(bk[1], t); if (k < 0.02) return null;
        return new double[]{angle(b[0], t), angle(b[1], t), angle(b[2], t), angle(bk[0], t) * 10.0, Math.min(1.0, k)};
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
