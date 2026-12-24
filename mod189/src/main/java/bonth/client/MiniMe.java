package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Mini-Me (1.8.9): copia pequena del jugador, con SU skin, sentada en su hombro DERECHO (x negativa en el modelo de Minecraft).
 * Son cajas de modelo normales (como las del jugador: cabeza, cuerpo, brazos y piernas en dos mitades, con las capas de encima)
 * dibujadas con la textura de la skin; las poses salen de MiniAnim (el mismo archivo que en las otras versiones).
 */
public final class MiniMe {
    private MiniMe() { }

    private static final float SC = 0.38f;
    private static final Map<UUID, MiniAnim.Brain> BRAINS = new HashMap<UUID, MiniAnim.Brain>();
    private static final Map<UUID, double[]> LASTPOS = new HashMap<UUID, double[]>();
    private static final MiniAnim.Pose POSE = new MiniAnim.Pose();
    private static final MiniAnim.Input IN = new MiniAnim.Input();
    private static Mini wide, slim;

    /** El modelo del mini (uno para brazos anchos y otro para delgados). */
    private static final class Mini extends ModelBase {
        final ModelRenderer head, body, lids;
        final ModelRenderer[] up = new ModelRenderer[4], lo = new ModelRenderer[4];
        Mini(boolean thin) {
            textureWidth = 64; textureHeight = 64;
            head = new ModelRenderer(this, 0, 0); head.addBox(-4f, -8f, -4f, 8, 8, 8, 0f);
            head.setTextureOffset(32, 0); head.addBox(-4f, -8f, -4f, 8, 8, 8, 0.5f);
            // parpados: cuadritos con el color de la piel de su cara (pixel 11,13 de la skin)
            lids = new ModelRenderer(this, 11, 13);
            for (float x : new float[]{-3f, -2f, 1f, 2f}) lids.addBox(x, -4f, -4.08f, 1, 1, 0, 0f);
            body = new ModelRenderer(this, 16, 16); body.addBox(-4f, 0f, -2f, 8, 12, 4, 0f);
            body.setTextureOffset(16, 32); body.addBox(-4f, 0f, -2f, 8, 12, 4, 0.25f);
            int w = thin ? 3 : 4;
            int[][] uv = {{40, 16, 40, 32}, {32, 48, 48, 48}, {0, 16, 0, 32}, {16, 48, 0, 48}};
            for (int i = 0; i < 4; i++) {
                boolean arm = i < 2; int dx = arm ? w : 4;
                float x0 = !arm ? -2f : i == 0 ? (thin ? -2f : -3f) : -1f, y0 = arm ? -2f : 0f, cx = x0 + dx / 2f;
                ModelRenderer u = new ModelRenderer(this, uv[i][0], uv[i][1]);
                u.addBox(x0, y0, -2f, dx, 6, 4, 0f);
                u.setTextureOffset(uv[i][2], uv[i][3]); u.addBox(x0, y0, -2f, dx, 6, 4, 0.25f);
                ModelRenderer l = new ModelRenderer(this, uv[i][0], uv[i][1] + 6);
                l.addBox(-dx / 2f, 0f, -2f, dx, 6, 4, 0f);
                l.setTextureOffset(uv[i][2], uv[i][3] + 6); l.addBox(-dx / 2f, 0f, -2f, dx, 6, 4, 0.25f);
                l.setRotationPoint(cx, y0 + 6f, 0f);
                u.addChild(l);
                up[i] = u; lo[i] = l;
            }
            up[0].setRotationPoint(-5f, 2f, 0f); up[1].setRotationPoint(5f, 2f, 0f);
            up[2].setRotationPoint(-1.9f, 12f, 0f); up[3].setRotationPoint(1.9f, 12f, 0f);
        }
    }

    public static void prune(Minecraft mc) {
        if (mc.theWorld == null) { BRAINS.clear(); BEARS.clear(); GHOSTS.clear(); LASTPOS.clear(); return; }
        for (Iterator<UUID> it = BRAINS.keySet().iterator(); it.hasNext(); ) if (mc.theWorld.getPlayerEntityByUUID(it.next()) == null) it.remove();
        for (Iterator<UUID> it = BEARS.keySet().iterator(); it.hasNext(); ) if (mc.theWorld.getPlayerEntityByUUID(it.next()) == null) it.remove();
        for (Iterator<UUID> it = GHOSTS.keySet().iterator(); it.hasNext(); ) if (mc.theWorld.getPlayerEntityByUUID(it.next()) == null) it.remove();
        for (Iterator<UUID> it = LASTPOS.keySet().iterator(); it.hasNext(); ) if (mc.theWorld.getPlayerEntityByUUID(it.next()) == null) it.remove();
    }

    private static void input(AbstractClientPlayer p) {
        double[] st = LASTPOS.get(p.getUniqueID());
        if (st == null) { st = new double[]{p.posX, p.posY, p.posZ, p.ticksExisted, 0, 0}; LASTPOS.put(p.getUniqueID(), st); }
        if (p.ticksExisted != (int) st[3]) {
            int dt = Math.max(1, Math.min(10, p.ticksExisted - (int) st[3]));
            st[4] = Math.hypot(p.posX - st[0], p.posZ - st[2]) / dt; st[5] = (p.posY - st[1]) / dt;
            st[0] = p.posX; st[1] = p.posY; st[2] = p.posZ; st[3] = p.ticksExisted;
        }
        IN.fly = false;
        IN.moving = st[4] > 0.03;
        IN.swim = p.isInWater() && IN.moving;
        IN.sneak = p.isSneaking();
        IN.sprint = p.isSprinting() && st[4] > 0.12 && !IN.swim;
        IN.air = !p.onGround && Math.abs(st[5]) > 0.08 && !p.isInWater();
        IN.rising = st[5] > 0;
        IN.swing = p.isSwingInProgress;
    }

    /** Desde CosmeticsRender.draw (capa de cosmeticos): el modelo del jugador ya esta colocado. */
    private static int calls;
    static void draw(ModelPlayer model, AbstractClientPlayer p) {
        if (++calls % 3000 == 0) prune(Minecraft.getMinecraft()); // olvida a los que se fueron
        boolean thin = "slim".equals(p.getSkinType());
        Mini mm = thin ? (slim != null ? slim : (slim = new Mini(true))) : (wide != null ? wide : (wide = new Mini(false)));
        MiniAnim.Brain b = BRAINS.get(p.getUniqueID());
        if (b == null) { b = new MiniAnim.Brain(p.getUniqueID().getLeastSignificantBits()); BRAINS.put(p.getUniqueID(), b); }
        input(p);
        MiniAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE);
        MiniAnim.Pose o = POSE;
        ResourceLocation skin = p.getLocationSkin();
        if (skin == null) return;

        GlStateManager.pushMatrix();
        if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
        model.bipedBody.postRender(0.0625f); // va pegado al torso
        GlStateManager.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(o.root);
        GlStateManager.scale(SC, SC, SC);
        GlStateManager.translate(0f, -12f / 16f, 0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(skin);
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableCull();

        set(mm.head, o.a[MiniAnim.HEAD]); mm.head.render(0.0625f);
        set(mm.body, o.a[MiniAnim.BODY]); mm.body.render(0.0625f);
        int[][] idx = {{MiniAnim.RARM, MiniAnim.RFORE}, {MiniAnim.LARM, MiniAnim.LFORE}, {MiniAnim.RLEG, MiniAnim.RSHIN}, {MiniAnim.LLEG, MiniAnim.LSHIN}};
        for (int i = 0; i < 4; i++) { set(mm.up[i], o.a[idx[i][0]]); set(mm.lo[i], o.a[idx[i][1]]); mm.up[i].render(0.0625f); }
        if (o.lids) { set(mm.lids, o.a[MiniAnim.HEAD]); mm.lids.render(0.0625f); }

        // lo que no es skin (boca, libreta, lapiz): cajas de color, como los demas cosmeticos
        if (o.mouth) {
            GlStateManager.pushMatrix(); post(o.a[MiniAnim.HEAD], 0f, 0f);
            List<Look.Cube> l = new ArrayList<Look.Cube>(); l.add(new Look.Cube(-1f, 25f, -4.09f, 1f, 26.2f, -4.0f, 0xFF3A1D1D, 0f, 0f, 0));
            CosmeticsRender.boxes(l, 0f, 24f); GlStateManager.popMatrix();
        }
        if (o.book > 0.02f) { GlStateManager.pushMatrix(); post(o.a[MiniAnim.BODY], 0f, 0f); CosmeticsRender.boxes(book(o.book), 0f, 24f); GlStateManager.popMatrix(); }
        if (o.pencil) { // lapiz en la mano derecha (marco de la mitad de abajo del brazo: la mano esta en y = 6)
            GlStateManager.pushMatrix();
            mm.up[0].postRender(0.0625f); mm.lo[0].postRender(0.0625f);
            List<Look.Cube> l = new ArrayList<Look.Cube>(); l.add(new Look.Cube(-0.2f, -7.6f, -0.2f, 0.2f, -4.6f, 0.2f, 0xFFF2C14E, 0f, 0f, 0));
            CosmeticsRender.boxes(l, 0f, 0f);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }

    // ---------------------------------------------------------------- Brown Bear (osito de hombro: cajas de color, mismo esqueleto)
    private static final Map<UUID, BearAnim.Brain> BEARS = new HashMap<UUID, BearAnim.Brain>();
    private static List<Look.Cube> cubes(float[][] l) { List<Look.Cube> o = new ArrayList<Look.Cube>(l.length); for (float[] b : l) o.add(new Look.Cube(b[0], b[1], b[2], b[3], b[4], b[5], BearAnim.color(b), 0f, 0f, 0)); return o; }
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
    private static final Map<Integer, List<Look.Cube>> COOKIES = new HashMap<Integer, List<Look.Cube>>();
    private static List<Look.Cube> cookieCubes(int kind, float k) {
        int key = kind * 1000 + Math.round(k * 50);
        List<Look.Cube> o = COOKIES.get(key);
        if (o == null) { float[][] t = new float[8][]; int n = BearAnim.food(key / 1000, (key % 1000) / 50f, t); o = new ArrayList<Look.Cube>(n); for (int i = 0; i < n; i++) o.add(new Look.Cube(t[i][0], t[i][1], t[i][2], t[i][3], t[i][4], t[i][5], BearAnim.color(t[i]), 0f, 0f, 0)); COOKIES.put(key, o); }
        return o;
    }

    /** Brown Bear en el hombro derecho (cajas de color, como los demas cosmeticos). */
    static void drawBear(ModelPlayer model, AbstractClientPlayer p, int kind) {
        BearSet S = bearSet(kind);
        if (++calls % 3000 == 0) prune(Minecraft.getMinecraft());
        BearAnim.Brain b = BEARS.get(p.getUniqueID());
        if (b == null) { b = new BearAnim.Brain(p.getUniqueID().getMostSignificantBits()); BEARS.put(p.getUniqueID(), b); }
        input(p);
        BearAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE);
        MiniAnim.Pose o = POSE;
        GlStateManager.pushMatrix();
        if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
        model.bipedBody.postRender(0.0625f);
        GlStateManager.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(o.root);
        GlStateManager.scale(0.42f, 0.42f, 0.42f);
        GlStateManager.translate(0f, -12f / 16f, 0f);
        GlStateManager.disableCull();
        GlStateManager.pushMatrix(); post(o.a[MiniAnim.HEAD], 0f, 0f);
        CosmeticsRender.boxes(S.head, 0f, 24f);
        if (o.lids) CosmeticsRender.boxes(S.lids, 0f, 24f);
        if (o.mouth) CosmeticsRender.boxes(S.mouth, 0f, 24f);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); post(o.a[MiniAnim.BODY], 0f, 0f);
        CosmeticsRender.boxes(S.body, 0f, 24f);
        if (o.pouch) CosmeticsRender.boxes(S.pouch, 0f, 24f);
        GlStateManager.popMatrix();
        bearArm(-5f, -1f, S.rup, S.rlo, o.a[MiniAnim.RARM], o.a[MiniAnim.RFORE], 5f, o.cookie > 0.02f ? cookieCubes(kind, o.cookie) : null);
        bearArm(5f, 1f, S.lup, S.llo, o.a[MiniAnim.LARM], o.a[MiniAnim.LFORE], -5f, null);
        GlStateManager.pushMatrix(); GlStateManager.translate(-1.9f / 16f, 12f / 16f, 0f); rot(o.a[MiniAnim.RLEG]); CosmeticsRender.boxes(S.rleg, 1.9f, 12f); GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); GlStateManager.translate(1.9f / 16f, 12f / 16f, 0f); rot(o.a[MiniAnim.LLEG]); CosmeticsRender.boxes(S.lleg, -1.9f, 12f); GlStateManager.popMatrix();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static void bearArm(float px, float jx, List<Look.Cube> up, List<Look.Cube> lo, float[] arm, float[] fore, float vx, List<Look.Cube> extra) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(px / 16f, 2f / 16f, 0f); rot(arm);
        CosmeticsRender.boxes(up, vx, 22f);
        GlStateManager.translate(jx / 16f, 4f / 16f, 0f); rot(fore); GlStateManager.translate(-jx / 16f, -4f / 16f, 0f);
        CosmeticsRender.boxes(lo, vx, 22f);
        if (extra != null) CosmeticsRender.boxes(extra, vx, 22f);
        GlStateManager.popMatrix();
    }

    private static void set(ModelRenderer r, float[] a) { r.rotateAngleX = a[0] * 0.017453292f; r.rotateAngleY = a[1] * 0.017453292f; r.rotateAngleZ = a[2] * 0.017453292f; }

    private static void post(float[] a, float px, float py) {
        GlStateManager.translate(px / 16f, py / 16f, 0f);
        rot(a);
    }

    private static void rot(float[] a) {
        if (a[2] != 0f) GlStateManager.rotate(a[2], 0f, 0f, 1f);
        if (a[1] != 0f) GlStateManager.rotate(a[1], 0f, 1f, 0f);
        if (a[0] != 0f) GlStateManager.rotate(a[0], 1f, 0f, 0f);
    }

    private static List<Look.Cube> book(float open) {
        float cx = -0.3f, cy = 16.4f, z = -6.0f, hw = 1.6f * open, hh = 1.25f;
        List<Look.Cube> l = new ArrayList<Look.Cube>(5);
        l.add(new Look.Cube(cx - hw - .15f, cy - hh - .15f, z + .05f, cx + hw + .15f, cy + hh + .15f, z + .35f, 0xFF6A3FB5, 0f, 0f, 0));
        l.add(new Look.Cube(cx - hw, cy - hh, z - .1f, cx + hw, cy + hh, z + .05f, 0xFFF4F1E6, 0f, 0f, 0));
        if (open > 0.6f) {
            l.add(new Look.Cube(cx - 1.2f, cy + .5f, z - .14f, cx + 1.1f, cy + .65f, z - .1f, 0xFF8A8A98, 0f, 0f, 0));
            l.add(new Look.Cube(cx - 1.2f, cy - .1f, z - .14f, cx + .6f, cy + .05f, z - .1f, 0xFF8A8A98, 0f, 0f, 0));
            l.add(new Look.Cube(cx - .08f, cy - hh, z - .14f, cx + .08f, cy + hh, z - .1f, 0xFFC9C2E6, 0f, 0f, 0));
        }
        return l;
    }

    // ---------------------------------------------------------------- Ghost (fantasmita enojado con cuchillo, junto a la cabeza)
    private static final Map<UUID, GhostAnim.Brain> GHOSTS = new HashMap<UUID, GhostAnim.Brain>();
    private static final GhostAnim.Out GOUT = new GhostAnim.Out();
    private static List<Look.Cube> gcubes(float[][] l) { List<Look.Cube> o = new ArrayList<Look.Cube>(l.length); for (float[] b : l) o.add(new Look.Cube(b[0], b[1], b[2], b[3], b[4], b[5], GhostAnim.color(b), 0f, 0f, 0)); return o; }
    private static List<Look.Cube> gHead, gSkirt, gRarm, gLarm, gAnger;
    @SuppressWarnings("unchecked") private static final List<Look.Cube>[] G_EYES = new List[5], G_MOUTH = new List[4];

    /** Ghost junto al hombro derecho (cajas de color, como los demas cosmeticos). */
    static void drawGhost(ModelPlayer model, AbstractClientPlayer p) {
        if (gHead == null) { gHead = gcubes(GhostAnim.HEAD_G); gSkirt = gcubes(GhostAnim.SKIRT_G); gRarm = gcubes(GhostAnim.RARM_G); gLarm = gcubes(GhostAnim.LARM_G); gAnger = gcubes(GhostAnim.ANGER_G);
            for (int i = 0; i < 5; i++) G_EYES[i] = gcubes(GhostAnim.eyes(i)); for (int i = 0; i < 4; i++) G_MOUTH[i] = gcubes(GhostAnim.mouth(i)); }
        if (++calls % 3000 == 0) prune(Minecraft.getMinecraft());
        GhostAnim.Brain b = GHOSTS.get(p.getUniqueID());
        if (b == null) { b = new GhostAnim.Brain(p.getUniqueID().getMostSignificantBits() ^ 0x6057L); GHOSTS.put(p.getUniqueID(), b); }
        input(p);
        GhostAnim.Out g = GOUT;
        GhostAnim.update(b, IN, System.nanoTime() / 1.0e9, POSE, g);
        MiniAnim.Pose o = POSE;
        GlStateManager.pushMatrix();
        if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
        model.bipedBody.postRender(0.0625f);
        GlStateManager.translate(-o.sx / 16f, (24f - o.sy - o.bob) / 16f, o.sz / 16f);
        rot(o.root);
        GlStateManager.scale(g.scale, g.scale, g.scale);
        GlStateManager.translate(0f, -12f / 16f, 0f);
        GlStateManager.disableCull();
        GlStateManager.pushMatrix(); post(o.a[MiniAnim.HEAD], 0f, 0f);
        CosmeticsRender.boxes(gHead, 0f, 24f);
        CosmeticsRender.boxes(G_EYES[Math.max(0, Math.min(4, g.eyes))], 0f, 24f);
        CosmeticsRender.boxes(G_MOUTH[Math.max(0, Math.min(3, g.mouth))], 0f, 24f);
        if (g.anger) CosmeticsRender.boxes(gAnger, 0f, 24f);
        if (g.zzzT >= 0) CosmeticsRender.boxes(gcubes(GhostAnim.zzz(g.zzzT)), 0f, 24f);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); post(o.a[MiniAnim.BODY], 0f, 0f);
        CosmeticsRender.boxes(gSkirt, 0f, 24f);
        CosmeticsRender.boxes(gcubes(GhostAnim.flaps(g.flapT)), 0f, 24f);
        float[][] sp = GhostAnim.sparkles(g.now); if (sp.length > 0) CosmeticsRender.boxes(gcubes(sp), 0f, 24f);
        GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); GlStateManager.translate(-5f / 16f, 2f / 16f, 0f); rot(o.a[MiniAnim.RARM]); CosmeticsRender.boxes(gRarm, 5f, 22f); GlStateManager.popMatrix();
        GlStateManager.pushMatrix(); GlStateManager.translate(5f / 16f, 2f / 16f, 0f); rot(o.a[MiniAnim.LARM]); CosmeticsRender.boxes(gLarm, -5f, 22f); GlStateManager.popMatrix();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }
}
