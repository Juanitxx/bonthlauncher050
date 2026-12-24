package bonth.client;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.player.PlayerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mini-Me: una copia pequena del jugador, con SU skin (la que tenga en ese momento), sentada en su hombro DERECHO.
 * No es una entidad: se dibuja junto con los cosmeticos del jugador, con las mismas cajas que el modelo de Minecraft
 * (cabeza, cuerpo, brazos y piernas con codos y rodillas, y las capas de encima de la skin). Las poses salen de MiniAnim.
 * Hombro derecho: en el modelo de Minecraft el brazo derecho esta en x negativa, asi que el asiento va en x = -7 px.
 */
public final class MiniMe {
    private MiniMe() { }

    private static final float SC = 0.38f;
    private static final Map<UUID, MiniAnim.Brain> BRAINS = new HashMap<>();
    private static final Map<UUID, double[]> LASTPOS = new HashMap<>();
    private static final MiniAnim.Pose POSE = new MiniAnim.Pose();
    private static final MiniAnim.Input IN = new MiniAnim.Input();

    /** Olvida a los jugadores que ya no estan (lo llama CosmeticsRender.prune). */
    public static void prune(net.minecraft.client.Minecraft mc) {
        if (mc.level == null) { BRAINS.clear(); BEARS.clear(); GHOSTS.clear(); LASTPOS.clear(); return; }
        BRAINS.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
        BEARS.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
        GHOSTS.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
        LASTPOS.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
    }

    private static void input(AbstractClientPlayer p) {
        double[] st = LASTPOS.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getY(), p.getZ(), p.tickCount, 0, 0});
        if (p.tickCount != (int) st[3]) {
            int dt = Math.max(1, Math.min(10, p.tickCount - (int) st[3]));
            st[4] = Math.hypot(p.getX() - st[0], p.getZ() - st[2]) / dt; st[5] = (p.getY() - st[1]) / dt;
            st[0] = p.getX(); st[1] = p.getY(); st[2] = p.getZ(); st[3] = p.tickCount;
        }
        String pose = p.getPose().name();
        IN.fly = pose.equals("FALL_FLYING") || pose.equals("GLIDING");
        IN.swim = p.isSwimming() || pose.equals("SWIMMING");
        IN.sneak = p.isShiftKeyDown();
        IN.sprint = p.isSprinting() && st[4] > 0.12 && !IN.fly && !IN.swim;
        IN.moving = st[4] > 0.03;
        IN.air = !p.onGround() && Math.abs(st[5]) > 0.08 && !IN.fly;
        IN.rising = st[5] > 0;
        IN.swing = swinging(p);
    }

    // En 26.x el nombre de "esta pegando" cambia entre versiones: se busca una vez por reflexion (si no existe, simplemente no reacciona)
    private static java.lang.reflect.Field swingF;
    private static java.lang.reflect.Method attackM;
    private static boolean swingLooked;
    private static boolean swinging(AbstractClientPlayer p) {
        try {
            if (!swingLooked) {
                swingLooked = true;
                for (Class<?> c = p.getClass(); c != null && swingF == null; c = c.getSuperclass())
                    for (String n : new String[]{"swinging", "isSwinging"}) try { java.lang.reflect.Field f = c.getDeclaredField(n); if (f.getType() == boolean.class) { f.setAccessible(true); swingF = f; break; } } catch (NoSuchFieldException ignored) { }
                if (swingF == null) for (Class<?> c = p.getClass(); c != null && attackM == null; c = c.getSuperclass())
                    try { attackM = c.getDeclaredMethod("getAttackAnim", float.class); attackM.setAccessible(true); } catch (NoSuchMethodException ignored) { }
            }
            if (swingF != null) return swingF.getBoolean(p);
            if (attackM != null) return ((Float) attackM.invoke(p, 1f)) > 0.01f;
        } catch (Throwable ignored) { }
        return false;
    }

    /** Dibuja el Mini-Me de p (skin = caras con la skin del jugador, color = libreta, lapiz y boca). */
    static void draw(PlayerModel model, PoseStack m, AbstractClientPlayer p, CosmeticsRender.Sink skin, CosmeticsRender.Sink color) {
        Identifier tex;
        boolean slim;
        try { var sk = p.getSkin(); tex = sk.body().texturePath(); slim = String.valueOf(sk.model()).toLowerCase(java.util.Locale.ROOT).contains("slim"); } catch (Throwable e) { return; }
        if (tex == null) return;
        MiniAnim.Brain b = BRAINS.computeIfAbsent(p.getUUID(), u -> new MiniAnim.Brain(u.getLeastSignificantBits()));
        input(p);
        MiniAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE);
        MiniAnim.Pose o = POSE;

        m.pushPose();
        model.body.translateAndRotate(m); // va pegado al torso (se agacha y gira con el)
        // asiento: del visor (x a la derecha del jugador, y arriba, 24 = hombros) al modelo (x al reves, y hacia abajo)
        m.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(m, o.root);
        m.scale(SC, SC, SC);
        m.translate(0f, -12f / 16f, 0f); // cadera del mini en el asiento

        // cabeza (+ parpados al dormir y boca al bostezar)
        m.pushPose();
        part(m, 0f, 0f, 0f, o.a[MiniAnim.HEAD]);
        List<Look.Cube> h = new ArrayList<>(4);
        h.add(box(-4, -8, -4, 4, 0, 4, 0, 0, 8, 8, 8));
        h.add(box(-4.5f, -8.5f, -4.5f, 4.5f, 0.5f, 4.5f, 32, 0, 8, 8, 8));
        // parpados: cajitas con el color de la piel de su cara (pixel 11,13 de la skin)
        if (o.lids) { h.add(box(-3f, -4f, -4.08f, -1f, -3f, -4.01f, 11, 13, 1, 1, 0)); h.add(box(1f, -4f, -4.08f, 3f, -3f, -4.01f, 11, 13, 1, 1, 0)); }
        skin.part(m, h, 0f, 0f);
        if (o.mouth) color.part(m, List.of(new Look.Cube(-1f, 25f, -4.09f, 1f, 26.2f, -4.0f, 0xFF3A1D1D)), 0f, 24f);
        m.popPose();

        // cuerpo (+ libreta)
        m.pushPose();
        part(m, 0f, 0f, 0f, o.a[MiniAnim.BODY]);
        skin.part(m, List.of(box(-4, 0, -2, 4, 12, 2, 16, 16, 8, 12, 4), box(-4.25f, -0.25f, -2.25f, 4.25f, 12.25f, 2.25f, 16, 32, 8, 12, 4)), 0f, 0f);
        if (o.book > 0.02f) color.part(m, book(o.book), 0f, 24f);
        m.popPose();

        float aw = slim ? 3f : 4f;
        limb(m, skin, color, -5f, 2f, slim ? -2f : -3f, 1f, -2f, 40, 16, 40, 32, (int) aw, o.a[MiniAnim.RARM], o.a[MiniAnim.RFORE], o.pencil);
        limb(m, skin, color, 5f, 2f, -1f, slim ? 2f : 3f, -2f, 32, 48, 48, 48, (int) aw, o.a[MiniAnim.LARM], o.a[MiniAnim.LFORE], false);
        limb(m, skin, color, -1.9f, 12f, -2f, 2f, 0f, 0, 16, 0, 32, 4, o.a[MiniAnim.RLEG], o.a[MiniAnim.RSHIN], false);
        limb(m, skin, color, 1.9f, 12f, -2f, 2f, 0f, 16, 48, 0, 48, 4, o.a[MiniAnim.LLEG], o.a[MiniAnim.LSHIN], false);
        m.popPose();
    }

    // ---------------------------------------------------------------- Brown Bear (osito de hombro: cajas de color, mismo esqueleto)
    private static final Map<UUID, BearAnim.Brain> BEARS = new HashMap<>();
    private static List<Look.Cube> cubes(float[][] l) { List<Look.Cube> o = new ArrayList<>(l.length); for (float[] b : l) o.add(new Look.Cube(b[0], b[1], b[2], b[3], b[4], b[5], BearAnim.color(b))); return o; }
    /** Cajas de cada pelaje (0 pardo, 1 panda, 2 polar): se arman una vez y se guardan. */
    private static final class BearSet {
        final List<Look.Cube> head, body, rup, rlo, lup, llo, rleg, lleg, lids, mouth, pouch;
        BearSet(int k) {
            head = cubes(BearAnim.skin(BearAnim.HEAD_B, k, BearAnim.HEADP)); body = cubes(BearAnim.skin(BearAnim.BODY_B, k, BearAnim.BODYP));
            rup = cubes(BearAnim.skin(BearAnim.RARM_UP, k, BearAnim.ARMP)); rlo = cubes(BearAnim.skin(BearAnim.RARM_LO, k, BearAnim.ARMP));
            lup = cubes(BearAnim.skin(BearAnim.LARM_UP, k, BearAnim.ARMP)); llo = cubes(BearAnim.skin(BearAnim.LARM_LO, k, BearAnim.ARMP));
            rleg = cubes(BearAnim.skin(BearAnim.RLEG_B, k, BearAnim.LEGP)); lleg = cubes(BearAnim.skin(BearAnim.LLEG_B, k, BearAnim.LEGP));
            lids = cubes(BearAnim.skin(BearAnim.LIDS, k, BearAnim.LIDSP)); mouth = cubes(BearAnim.MOUTH_B); pouch = cubes(BearAnim.skin(BearAnim.POUCH_C, k, BearAnim.BODYP));
        }
    }
    private static final BearSet[] SETS = new BearSet[3];
    private static BearSet bearSet(int k) { k = Math.max(0, Math.min(2, k)); if (SETS[k] == null) SETS[k] = new BearSet(k); return SETS[k]; }
    // galleta: una lista por tamano (se guarda, no se crea en cada cuadro)
    private static final Map<Integer, List<Look.Cube>> COOKIES = new HashMap<>();
    private static List<Look.Cube> cookieCubes(int kind, float k) {
        int key = kind * 1000 + Math.round(k * 50);
        return COOKIES.computeIfAbsent(key, q -> { float[][] t = new float[8][]; int n = BearAnim.food(q / 1000, (q % 1000) / 50f, t); List<Look.Cube> o = new ArrayList<>(n); for (int i = 0; i < n; i++) o.add(new Look.Cube(t[i][0], t[i][1], t[i][2], t[i][3], t[i][4], t[i][5], BearAnim.color(t[i]))); return o; });
    }

    /** Dibuja el Brown Bear de p en su hombro derecho (todo con la textura blanca y colores, como los cosmeticos). */
    static void drawBear(PlayerModel model, PoseStack m, AbstractClientPlayer p, CosmeticsRender.Sink color, int kind) {
        BearSet S = bearSet(kind);
        BearAnim.Brain b = BEARS.computeIfAbsent(p.getUUID(), u -> new BearAnim.Brain(u.getMostSignificantBits()));
        input(p);
        BearAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE);
        MiniAnim.Pose o = POSE;
        m.pushPose();
        model.body.translateAndRotate(m);
        m.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(m, o.root);
        m.scale(0.42f, 0.42f, 0.42f);
        m.translate(0f, -12f / 16f, 0f);
        m.pushPose(); part(m, 0f, 0f, 0f, o.a[MiniAnim.HEAD]);
        color.part(m, S.head, 0f, 24f);
        if (o.lids) color.part(m, S.lids, 0f, 24f);
        if (o.mouth) color.part(m, S.mouth, 0f, 24f);
        m.popPose();
        m.pushPose(); part(m, 0f, 0f, 0f, o.a[MiniAnim.BODY]);
        color.part(m, S.body, 0f, 24f);
        if (o.pouch) color.part(m, S.pouch, 0f, 24f);
        m.popPose();
        bearArm(m, color, -5f, -1f, S.rup, S.rlo, o.a[MiniAnim.RARM], o.a[MiniAnim.RFORE], 5f, o.cookie > 0.02f ? cookieCubes(kind, o.cookie) : null);
        bearArm(m, color, 5f, 1f, S.lup, S.llo, o.a[MiniAnim.LARM], o.a[MiniAnim.LFORE], -5f, null);
        m.pushPose(); part(m, -1.9f, 12f, 0f, o.a[MiniAnim.RLEG]); color.part(m, S.rleg, 1.9f, 12f); m.popPose();
        m.pushPose(); part(m, 1.9f, 12f, 0f, o.a[MiniAnim.LLEG]); color.part(m, S.lleg, -1.9f, 12f); m.popPose();
        m.popPose();
    }

    /** Brazo del oso: pivote del modelo (px, 2), codo a jx px del pivote y 4 px mas abajo; vx = pivote x del visor. */
    private static void bearArm(PoseStack m, CosmeticsRender.Sink color, float px, float jx, List<Look.Cube> up, List<Look.Cube> lo, float[] arm, float[] fore, float vx, List<Look.Cube> extra) {
        m.pushPose();
        part(m, px, 2f, 0f, arm);
        color.part(m, up, vx, 22f);
        m.translate(jx / 16f, 4f / 16f, 0f);
        rot(m, fore);
        m.translate(-jx / 16f, -4f / 16f, 0f);
        color.part(m, lo, vx, 22f);
        if (extra != null) color.part(m, extra, vx, 22f);
        m.popPose();
    }

    /** Brazo o pierna en dos mitades (la de abajo gira en el codo / la rodilla), con la capa de encima. y0 = arriba de la caja. */
    private static void limb(PoseStack m, CosmeticsRender.Sink skin, CosmeticsRender.Sink color, float pvx, float pvy, float x0, float x1, float y0,
                             int u, int v, int ou, int ov, int dx, float[] ang, float[] joint, boolean pencil) {
        m.pushPose();
        part(m, pvx, pvy, 0f, ang);
        float ym = y0 + 6f, y1 = y0 + 12f, cx = (x0 + x1) / 2f;
        List<Look.Cube> up = new ArrayList<>(2), lo = new ArrayList<>(2);
        up.add(half(x0, y0, -2f, x1, ym, 2f, u, v, dx, 0));
        up.add(half(x0 - .25f, y0 - .25f, -2.25f, x1 + .25f, ym, 2.25f, ou, ov, dx, 0));
        lo.add(half(x0 + .03f, ym - 1f, -1.97f, x1 - .03f, y1, 1.97f, u, v, dx, 6));
        lo.add(half(x0 - .25f, ym, -2.25f, x1 + .25f, y1 + .25f, 2.25f, ou, ov, dx, 6));
        skin.part(m, up, 0f, 0f);
        m.translate(cx / 16f, ym / 16f, 0f);
        rot(m, joint);
        m.translate(-cx / 16f, -ym / 16f, 0f);
        skin.part(m, lo, 0f, 0f);
        // lapiz en la mano derecha (coordenadas del visor, pivote del brazo derecho 5, 22)
        if (pencil) color.part(m, List.of(new Look.Cube(5.8f, 11.2f, -0.2f, 6.2f, 14.2f, 0.2f, 0xFFF2C14E)), 5f, 22f);
        m.popPose();
    }

    /** Libreta violeta delante del pecho (coordenadas del visor, pivote del cuerpo 0, 24); open = 0..1 (se abre y se cierra). */
    private static List<Look.Cube> book(float open) {
        float cx = -0.3f, cy = 16.4f, z = -6.0f, hw = 1.6f * open, hh = 1.25f;
        List<Look.Cube> l = new ArrayList<>(5);
        l.add(new Look.Cube(cx - hw - .15f, cy - hh - .15f, z + .05f, cx + hw + .15f, cy + hh + .15f, z + .35f, 0xFF6A3FB5));
        l.add(new Look.Cube(cx - hw, cy - hh, z - .1f, cx + hw, cy + hh, z + .05f, 0xFFF4F1E6));
        if (open > 0.6f) {
            l.add(new Look.Cube(cx - 1.2f, cy + .5f, z - .14f, cx + 1.1f, cy + .65f, z - .1f, 0xFF8A8A98));
            l.add(new Look.Cube(cx - 1.2f, cy - .1f, z - .14f, cx + .6f, cy + .05f, z - .1f, 0xFF8A8A98));
            l.add(new Look.Cube(cx - .08f, cy - hh, z - .14f, cx + .08f, cy + hh, z - .1f, 0xFFC9C2E6));
        }
        return l;
    }

    /** Pivote (px del modelo) y giro de la parte, como ModelPart (Z, Y, X). */
    private static void part(PoseStack m, float px, float py, float pz, float[] a) {
        m.translate(px / 16f, py / 16f, pz / 16f);
        rot(m, a);
    }

    private static void rot(PoseStack m, float[] a) {
        if (a[0] == 0f && a[1] == 0f && a[2] == 0f) return;
        m.mulPose(new org.joml.Matrix4f().rotationZYX(a[2] * 0.017453292f, a[1] * 0.017453292f, a[0] * 0.017453292f));
    }

    /** Caja con la textura de la skin (64x64): 8 esquinas en bloques (orden de las cajas de Minecraft) y {u, v, ancho, alto, fondo}. */
    private static Look.Cube box(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int dx, int dy, int dz) {
        return new Look.Cube(0, 0, 0, 0, 0, 0, -1, 0f, 0f, 1 << 27, corners(x0, y0, z0, x1, y1, z1), new int[]{u, v, dx, dy, dz});
    }

    private static Look.Cube half(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int dx, int off) {
        return new Look.Cube(0, 0, 0, 0, 0, 0, -1, 0f, 0f, 1 << 28, corners(x0, y0, z0, x1, y1, z1), new int[]{u, v, dx, 4, off});
    }

    private static float[] corners(float x0, float y0, float z0, float x1, float y1, float z1) {
        float a = x0 / 16f, b = y0 / 16f, c = z0 / 16f, d = x1 / 16f, e = y1 / 16f, f = z1 / 16f;
        return new float[]{a, b, c, d, b, c, d, e, c, a, e, c, a, b, f, d, b, f, d, e, f, a, e, f};
    }

    // ---------------------------------------------------------------- Ghost (fantasmita enojado con cuchillo, junto a la cabeza)
    private static final Map<UUID, GhostAnim.Brain> GHOSTS = new HashMap<>();
    private static final GhostAnim.Out GOUT = new GhostAnim.Out();
    private static List<Look.Cube> gcubes(float[][] l) { List<Look.Cube> o = new ArrayList<>(l.length); for (float[] b : l) o.add(new Look.Cube(b[0], b[1], b[2], b[3], b[4], b[5], GhostAnim.color(b))); return o; }
    private static List<Look.Cube> gHead, gSkirt, gRarm, gLarm, gAnger;
    @SuppressWarnings("unchecked") private static final List<Look.Cube>[] G_EYES = new List[5], G_MOUTH = new List[4];

    /** Dibuja el Ghost de p flotando junto a su hombro derecho (cajas de color, como los cosmeticos). */
    static void drawGhost(PlayerModel model, PoseStack m, AbstractClientPlayer p, CosmeticsRender.Sink color) {
        if (gHead == null) { gHead = gcubes(GhostAnim.HEAD_G); gSkirt = gcubes(GhostAnim.SKIRT_G); gRarm = gcubes(GhostAnim.RARM_G); gLarm = gcubes(GhostAnim.LARM_G); gAnger = gcubes(GhostAnim.ANGER_G);
            for (int i = 0; i < 5; i++) G_EYES[i] = gcubes(GhostAnim.eyes(i)); for (int i = 0; i < 4; i++) G_MOUTH[i] = gcubes(GhostAnim.mouth(i)); }
        GhostAnim.Brain b = GHOSTS.computeIfAbsent(p.getUUID(), u -> new GhostAnim.Brain(u.getMostSignificantBits() ^ 0x6057L));
        input(p);
        GhostAnim.Out g = GOUT;
        GhostAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE, g);
        MiniAnim.Pose o = POSE;
        m.pushPose();
        model.body.translateAndRotate(m);
        m.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(m, o.root);
        m.scale(g.scale, g.scale, g.scale);
        m.translate(0f, -12f / 16f, 0f);
        m.pushPose(); part(m, 0f, 0f, 0f, o.a[MiniAnim.HEAD]);
        color.part(m, gHead, 0f, 24f);
        color.part(m, G_EYES[Math.max(0, Math.min(4, g.eyes))], 0f, 24f);
        color.part(m, G_MOUTH[Math.max(0, Math.min(3, g.mouth))], 0f, 24f);
        if (g.anger) color.part(m, gAnger, 0f, 24f);
        if (g.zzzT >= 0) color.part(m, gcubes(GhostAnim.zzz(g.zzzT)), 0f, 24f);
        m.popPose();
        m.pushPose(); part(m, 0f, 0f, 0f, o.a[MiniAnim.BODY]);
        color.part(m, gSkirt, 0f, 24f);
        color.part(m, gcubes(GhostAnim.flaps(g.flapT)), 0f, 24f);
        float[][] sp = GhostAnim.sparkles(g.now); if (sp.length > 0) color.part(m, gcubes(sp), 0f, 24f);
        m.popPose();
        m.pushPose(); part(m, -5f, 2f, 0f, o.a[MiniAnim.RARM]); color.part(m, gRarm, 5f, 22f); m.popPose();
        m.pushPose(); part(m, 5f, 2f, 0f, o.a[MiniAnim.LARM]); color.part(m, gLarm, -5f, 22f); m.popPose();
        m.popPose();
    }
}
