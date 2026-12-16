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
        if (BoatEmote.is(e)) { // el bote se conduce con el raton: tercera persona por detras
            if (mc.gameSettings.thirdPersonView == 0) mc.gameSettings.thirdPersonView = 1;
            BoatEmote.onStart(mc);
        } else mc.gameSettings.thirdPersonView = 2;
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
            if (d2 > 32 * 32) continue;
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

    private static double angle(double[] tr, double t) { return tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + tr[4] * t; }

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
        return true;
    }
}
