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
    /** Variante que me toco en mi emote actual (Rock Paper Scissors). */
    private static int localVar;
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
        localVar = e.variants > 1 ? new java.util.Random().nextInt(e.variants) : 0; // al azar cada vez, igual para todos
        Cloud.sendEmote(e.variants > 1 ? e.id + "~" + localVar : e.id);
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
    /** El Mini Kart es mi emote ahora. */
    static boolean kartLocal() { return local != null && KartEmote.is(local); }
    /** Cuando empezo el Mini Kart de este jugador (-1 si no lo esta haciendo). */
    static long kartStart(AbstractClientPlayer p) { Look.Emote e = of(p); return KartEmote.is(e) ? start(p) : -1; }
    static long boatStart(AbstractClientPlayer p) { Look.Emote e = of(p); return BoatEmote.is(e) ? start(p) : -1; }

    private static long lastSmoke;
    /** El 67 de este jugador ya esta en marcha (para dibujar el 6 y el 7 encima de sus manos). */
    public static boolean sixOn(AbstractClientPlayer p) { Look.Emote e = of(p); return e != null && "sesenta-siete".equals(e.id) && System.currentTimeMillis() - start(p) > 250; }
    private static final java.util.Map<java.util.UUID, Long> kissDone = new java.util.HashMap<>();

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
        if (mc.theWorld != null && mc.thePlayer != null) {   // corazones del emote "kiss-toss": una vez, al despegar la mano de la boca
            for (EntityPlayer p : mc.theWorld.playerEntities) {
                if (!(p instanceof AbstractClientPlayer) || p.getDistanceSqToEntity(mc.thePlayer) > 32 * 32) continue;
                Look.Emote a = of((AbstractClientPlayer) p);
                if (a == null || !"kiss-toss".equals(a.id)) continue;
                long st = start((AbstractClientPlayer) p);
                double t = (System.currentTimeMillis() - st) / 1000.0;
                if (t < 1.15 || t > 1.7) continue;
                Long done = kissDone.get(p.getUniqueID());
                if (done != null && done == st) continue;
                kissDone.put(p.getUniqueID(), st);
                double yaw = Math.toRadians(p.renderYawOffset), fx = -Math.sin(yaw), fz = Math.cos(yaw);
                for (int i = 0; i < 3; i++)
                    mc.theWorld.spawnParticle(EnumParticleTypes.HEART, p.posX + fx * (0.45 + 0.3 * i) + fz * (i - 1) * 0.15, p.posY + p.getEyeHeight() - 0.2 + 0.2 * i, p.posZ + fz * (0.45 + 0.3 * i) - fx * (i - 1) * 0.15, fx * 0.04, 0.02, fz * 0.04);
            }
            if (kissDone.size() > 64) kissDone.clear();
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
            EmoteSound.play(p.getUniqueID(), e.id, st, Math.sqrt(d2), e.intro, e.dur);
        }
        EmoteSound.retain(on);
    }

    private static Look.Emote of(AbstractClientPlayer p) { return p == Minecraft.getMinecraft().thePlayer ? local : remote(p); }

    private static Look.Emote remote(AbstractClientPlayer p) {
        Looks.Remote r = Looks.REMOTE.get(p.getName().toLowerCase());
        if (r == null || r.look == null || r.emoteId == null) return null;
        return r.look.emote(r.emoteId);
    }

    private static int variantOf(AbstractClientPlayer p) {
        if (p == Minecraft.getMinecraft().thePlayer) return localVar;
        Looks.Remote r = Looks.REMOTE.get(p.getName().toLowerCase());
        return r == null ? 0 : r.emoteVar;
    }
    /** Objetos "v<n>..." de un emote con variantes: solo se dibujan los de la variante que toco. */
    public static boolean propOn(Look.Emote e, String id, int v) {
        if (e.variants < 2 || id.length() < 2 || id.charAt(0) != 'v' || !Character.isDigit(id.charAt(1))) return true;
        return id.charAt(1) - '0' == v;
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
        if (e == null) return KartEmote.exitPose(p, m, armY); // si se acaba de bajar del kart, el saltito
        if (BoatEmote.is(e)) { BoatEmote.pose(p, m, armY); return true; }
        double t = (System.currentTimeMillis() - start(p)) / 1000.0;
        if (!e.loop && t > e.dur + 0.6) return false;
        double k = Math.min(1.0, t / 0.25);
        if (!e.loop && t > e.dur) k = Math.max(0.0, 1.0 - (t - e.dur) / 0.3);
        double tc = emoteTime(e, t);
        for (Map.Entry<String, double[][]> en : e.tracks.entrySet()) {
            String n = en.getKey();
            ModelRenderer part = "Head".equals(n) ? m.bipedHead : "Body".equals(n) ? m.bipedBody : "RightArm".equals(n) ? m.bipedRightArm
                : "LeftArm".equals(n) ? m.bipedLeftArm : "RightLeg".equals(n) ? m.bipedRightLeg : "LeftLeg".equals(n) ? m.bipedLeftLeg : null;
            if (part != null) blend(part, en.getValue(), tc, k);
        }
        body(m, e, tc, k);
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

    /** Pistas Root (todo el cuerpo se mueve, en pixeles) y Waist (el torso con cabeza y brazos se dobla desde la cadera). */
    private static void body(ModelPlayer m, Look.Emote e, double tc, double k) {
        double[][] wt = e.tracks.get("Waist"), rt = e.tracks.get("Root");
        if (wt != null) {
            double w = Math.toRadians(angle(wt[0], tc)) * k;
            for (ModelRenderer part : new ModelRenderer[]{m.bipedHead, m.bipedBody, m.bipedRightArm, m.bipedLeftArm}) {
                float[] pv = waistPivot(w, part.rotationPointY, part.rotationPointZ); part.rotationPointY = pv[0]; part.rotationPointZ = pv[1];
                double[] r = waistRot(w, part.rotateAngleX, part.rotateAngleY, part.rotateAngleZ); part.rotateAngleX = (float) r[0]; part.rotateAngleY = (float) r[1]; part.rotateAngleZ = (float) r[2];
            }
        }
        double[][] rr = e.tracks.get("RootR");
        if (rr != null) { // todo el cuerpo gira alrededor de la cadera (montado en el toro)
            double[] R = mat(Math.toRadians(angle(rr[0], tc)) * k, Math.toRadians(angle(rr[1], tc)) * k, Math.toRadians(angle(rr[2], tc)) * k);
            for (ModelRenderer part : new ModelRenderer[]{m.bipedHead, m.bipedBody, m.bipedRightArm, m.bipedLeftArm, m.bipedRightLeg, m.bipedLeftLeg}) {
                double px = part.rotationPointX, dy = part.rotationPointY - 12.0, pz = part.rotationPointZ;
                part.rotationPointX = (float) (R[0] * px + R[1] * dy + R[2] * pz); part.rotationPointY = (float) (12.0 + R[3] * px + R[4] * dy + R[5] * pz); part.rotationPointZ = (float) (R[6] * px + R[7] * dy + R[8] * pz);
                double[] r = compose(R, part.rotateAngleX, part.rotateAngleY, part.rotateAngleZ); part.rotateAngleX = (float) r[0]; part.rotateAngleY = (float) r[1]; part.rotateAngleZ = (float) r[2];
            }
        }
        if (rt != null) {
            float dx = (float) (angle(rt[0], tc) * k), dy = (float) (angle(rt[1], tc) * k), dz = (float) (angle(rt[2], tc) * k);
            for (ModelRenderer part : new ModelRenderer[]{m.bipedHead, m.bipedBody, m.bipedRightArm, m.bipedLeftArm, m.bipedRightLeg, m.bipedLeftLeg}) { part.rotationPointX -= dx; part.rotationPointY -= dy; part.rotationPointZ += dz; }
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
        if (!e.loop) return Math.min(t, e.dur);
        if (e.intro > 0 && e.dur > e.intro + 0.05 && t >= e.intro) return e.intro + (t - e.intro) % (e.dur - e.intro);
        return t;
    }

    /** Objetos del emote (Saxophone): {emote, tiempo} o null. */
    public static Object[] props(AbstractClientPlayer p) {
        Look.Emote e = of(p); if (e == null || e.props == null || e.props.isEmpty()) return null;
        double t = (System.currentTimeMillis() - start(p)) / 1000.0;
        if (t < 0 || (!e.loop && t > e.dur)) return null;
        return new Object[]{e, emoteTime(e, t), variantOf(p)};
    }

    /** Pelota del emote (pistas Ball = centro en pixeles como el visor, BallK = [giro/10, escala]): {x, y, z, giro, escala} o null. */
    public static double[] ball(AbstractClientPlayer p) {
        Look.Emote e = of(p); if (e == null) return null;
        double[][] b = e.tracks.get("Ball"), bk = e.tracks.get("BallK");
        if (b == null || bk == null) return null;
        double t = (System.currentTimeMillis() - start(p)) / 1000.0;
        if (t < 0 || t > e.dur) return null;
        double k = angle(bk[1], t); if (k < 0.02) return null;
        return new double[]{angle(b[0], t), angle(b[1], t), angle(b[2], t), angle(bk[0], t) * 10.0, Math.min(1.0, k)};
    }
}
