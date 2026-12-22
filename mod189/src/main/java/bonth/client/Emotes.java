package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import java.util.Map;

/** Emotes: movimiento del cuerpo segun pistas {base, amplitud, frecuencia, fase, grados/s}, igual que en las otras versiones. */
public final class Emotes {
    private static Look.Emote local;
    private static long localStart;
    private static int savedView = -1;

    private Emotes() {}

    public static boolean active() { return local != null; }

    public static void play(Look.Emote e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (local != null && BoatEmote.is(local)) BoatEmote.onStop(mc);
        local = e; localStart = System.currentTimeMillis();
        // la camara pasa a tercera persona (de frente) para ver el emote, y vuelve al terminar
        if (savedView < 0) savedView = mc.gameSettings.thirdPersonView;
        if (BoatEmote.is(e)) BoatEmote.onStart(mc); // el bote: la camara se queda como la tengas (en primera persona se ve al mirar abajo)
        else mc.gameSettings.thirdPersonView = 2;
        Cloud.sendEmote(e.id);
    }

    public static void stop() {
        if (local == null) return;
        boolean boat = BoatEmote.is(local);
        local = null;
        Minecraft mc = Minecraft.getMinecraft();
        if (boat) BoatEmote.onStop(mc);
        if (savedView >= 0) { mc.gameSettings.thirdPersonView = savedView; savedView = -1; }
        Cloud.sendEmote("");
    }

    /** El bote es mi emote ahora. */
    static boolean boatLocal() { return local != null && BoatEmote.is(local); }
    /** Segundos desde que empece mi emote. */
    static double localTime() { return local == null ? 0 : (System.currentTimeMillis() - localStart) / 1000.0; }
    /** Cuando empezo el emote del bote de este jugador (-1 si no lo esta haciendo). */
    static long boatStart(AbstractClientPlayer p) { Look.Emote e = of(p); return BoatEmote.is(e) ? start(p) : -1; }

    private static long lastSmoke;

    public static void tick(Minecraft mc) {
        if (mc.theWorld != null && mc.thePlayer != null) {
            long now = mc.theWorld.getTotalWorldTime();
            if (now != lastSmoke && now % 30 == 0) {
                lastSmoke = now;
                for (EntityPlayer p : mc.theWorld.playerEntities) {
                    if (!(p instanceof AbstractClientPlayer) || p.getDistanceSqToEntity(mc.thePlayer) > 24 * 24) continue;
                    Look.Emote a = of((AbstractClientPlayer) p);
                    if (a == null || !"fumar".equals(a.id)) continue;
                    double yaw = Math.toRadians(p.renderYawOffset);
                    for (int i = 0; i < 2; i++)
                        mc.theWorld.spawnParticle(EnumParticleTypes.SMOKE_LARGE, p.posX - Math.sin(yaw) * 0.32, p.posY + p.getEyeHeight() - 0.12, p.posZ + Math.cos(yaw) * 0.32, 0, 0.02 + 0.01 * i, 0);
                }
            }
        }
        sound(mc);
        if (local == null) return;
        if (mc.thePlayer == null) { local = null; return; }
        double t = (System.currentTimeMillis() - localStart) / 1000.0;
        if (BoatEmote.is(local)) { if (mc.thePlayer.isSneaking()) stop(); return; } // el bote dura hasta que lo canceles (lo demas lo mira BoatEmote)
        double vx = mc.thePlayer.motionX, vz = mc.thePlayer.motionZ;
        boolean moving = t > 0.3 && vx * vx + vz * vz > 0.004;
        if (mc.thePlayer.isSneaking() || moving || (!local.loop && t > local.dur + 0.6)) stop();
    }

    /** Audio de los emotes que lo tienen, para ti y los jugadores cercanos. */
    private static void sound(Minecraft mc) {
        if (mc.theWorld == null || mc.thePlayer == null || !Config.data.emoteSound || Config.data.emoteVolume <= 0f) { EmoteSound.stopAll(); return; }
        java.util.Set<java.util.UUID> on = new java.util.HashSet<java.util.UUID>();
        for (EntityPlayer ep : mc.theWorld.playerEntities) {
            if (!(ep instanceof AbstractClientPlayer)) continue;
            AbstractClientPlayer p = (AbstractClientPlayer) ep;
            double d2 = p.getDistanceSqToEntity(mc.thePlayer);
            if (d2 > 25 * 25) continue; // los emotes se oyen hasta 25 bloques
            Look.Emote e = of(p);
            if (e == null) continue;
            long st = start(p);
            double t = (System.currentTimeMillis() - st) / 1000.0;
            if (!e.loop && t > e.dur + 0.3) continue;
            on.add(p.getUniqueID());
            EmoteSound.play(p.getUniqueID(), e.id, st, Math.sqrt(d2));
        }
        EmoteSound.retain(on);
    }

    private static Look.Emote of(AbstractClientPlayer p) { return p == Minecraft.getMinecraft().thePlayer ? local : remote(p); }

    private static Look.Emote remote(AbstractClientPlayer p) {
        Looks.Remote r = Looks.REMOTE.get(p.getName().toLowerCase());
        if (r == null || r.look == null || r.emoteId == null) return null;
        return r.look.emote(r.emoteId);
    }

    private static long start(AbstractClientPlayer p) {
        if (p == Minecraft.getMinecraft().thePlayer) return localStart;
        Looks.Remote r = Looks.REMOTE.get(p.getName().toLowerCase());
        return r == null ? 0 : r.emoteStart;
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

    private static void blend(ModelRenderer part, double[][] tr, double t, double k) {
        part.rotateAngleX += (float) ((Math.toRadians(angle(tr[0], t)) - part.rotateAngleX) * k);
        part.rotateAngleY += (float) ((Math.toRadians(angle(tr[1], t)) - part.rotateAngleY) * k);
        part.rotateAngleZ += (float) ((Math.toRadians(angle(tr[2], t)) - part.rotateAngleZ) * k);
    }

    /** Se llama justo despues de que Minecraft coloque el modelo del jugador. Devuelve true si movio algo. */
    public static boolean apply(AbstractClientPlayer p, ModelPlayer m, float armY) {
        Look.Emote e = of(p);
        if (e == null) return false;
        if (BoatEmote.is(e)) { BoatEmote.pose(p, m, armY); return true; }
        double t = (System.currentTimeMillis() - start(p)) / 1000.0;
        if (!e.loop && t > e.dur + 0.6) return false;
        double k = Math.min(1.0, t / 0.25);
        if (!e.loop && t > e.dur) k = Math.max(0.0, 1.0 - (t - e.dur) / 0.3);
        double tc = e.loop ? t : Math.min(t, e.dur);
        for (Map.Entry<String, double[][]> en : e.tracks.entrySet()) {
            String n = en.getKey();
            ModelRenderer part = "Head".equals(n) ? m.bipedHead : "Body".equals(n) ? m.bipedBody : "RightArm".equals(n) ? m.bipedRightArm
                : "LeftArm".equals(n) ? m.bipedLeftArm : "RightLeg".equals(n) ? m.bipedRightLeg : "LeftLeg".equals(n) ? m.bipedLeftLeg : null;
            if (part != null) blend(part, en.getValue(), tc, k);
        }
        // codos y rodillas: angulo de la mitad de abajo (BonthModel dibuja el brazo / la pierna en dos mitades)
        if (m instanceof BonthModel) {
            String[] J = {"RightForearm", "LeftForearm", "RightShin", "LeftShin"};
            for (int i = 0; i < 4; i++) {
                double[][] tr = e.tracks.get(J[i]);
                ((BonthModel) m).bend[i] = tr == null ? null : new float[]{(float) (Math.toRadians(angle(tr[0], tc)) * k), (float) (Math.toRadians(angle(tr[1], tc)) * k), (float) (Math.toRadians(angle(tr[2], tc)) * k)};
            }
        }
        return true;
    }
}
