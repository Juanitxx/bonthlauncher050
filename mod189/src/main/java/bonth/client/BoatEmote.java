package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Emote "bote" (1.8.9): igual que en las otras versiones. El jugador saca el bote de Minecraft (el de 1.8.9, con su textura),
 * salta y se sienta; W avanza y S retrocede a velocidad de caminar con el movimiento REAL del jugador (choques, escalones,
 * gravedad de Minecraft); A, D, ESPACIO, agacharse o el agua lo cancelan. El bote y la pose sentada solo los ven
 * los jugadores con Bonth Client.
 */
public final class BoatEmote {
    private BoatEmote() {}

    public static final String ID = "bote";
    static final double SUMMON = 1.8;
    private static final double WALK = 0.2158, BACK = 0.14;
    private static final float SEAT = 7.7f;
    private static final ResourceLocation TEX = new ResourceLocation("textures/entity/boat.png");

    // W y S son el caminar NORMAL de Minecraft (choques, escalones y gravedad de verdad); el bote solo quita correr,
    // los lados y el salto (A, D y ESPACIO cancelan el emote). Mientras saca el bote, W/S quedan quietas.
    private static boolean grabbed, locked;

    /** El bote y el Mini Kart (KartEmote) comparten todo el manejo: W/S, girar con el raton y cancelar. */
    static boolean is(Look.Emote e) { return e != null && (ID.equals(e.id) || KartEmote.ID.equals(e.id)); }

    static void onStart(Minecraft mc) { grabbed = true; locked = true; }

    static void onStop(Minecraft mc) {
        if (!grabbed) return;
        grabbed = false;
        if (locked) release(mc);
        locked = false;
    }

    /** W y S vuelven a funcionar al momento si los sigues apretando. */
    private static void release(Minecraft mc) {
        try {
            KeyBinding f = mc.gameSettings.keyBindForward, b = mc.gameSettings.keyBindBack;
            KeyBinding.setKeyBindState(f.getKeyCode(), down(f));
            KeyBinding.setKeyBindState(b.getKeyCode(), down(b));
        } catch (Throwable ignored) { }
    }

    /** La tecla esta apretada de verdad (teclado o raton). */
    private static boolean down(KeyBinding k) {
        try {
            int code = k.getKeyCode();
            if (code > 0) return Keyboard.isKeyDown(code);
            if (code < 0) return Mouse.isButtonDown(code + 100);
        } catch (Throwable ignored) { }
        return false;
    }

    /** Antes de cada tick: controles del bote. */
    public static void preTick(Minecraft mc) {
        if (!Emotes.boatLocal()) { if (grabbed) onStop(mc); return; }
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.theWorld == null) { Emotes.stop(); return; }
        boolean ui = mc.currentScreen != null;
        boolean cancel = !ui && (mc.gameSettings.keyBindLeft.isKeyDown() || mc.gameSettings.keyBindRight.isKeyDown() || mc.gameSettings.keyBindJump.isKeyDown());
        if (cancel || p.isInWater() || p.isInLava() || p.isRiding() || p.capabilities.isFlying || !p.isEntityAlive() || p.isPlayerSleeping()) { Emotes.stop(); return; }
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindSprint.getKeyCode(), false); // en el bote no se corre
        if (p.isSprinting()) p.setSprinting(false);
        p.distanceWalkedOnStepModified = 0f; // el bote se desliza: sin pasos
        if (Emotes.localTime() < (Emotes.kartLocal() ? KartEmote.SUMMON : SUMMON)) { // sacando el bote / subiendose al kart: quieto
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindForward.getKeyCode(), false);
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindBack.getKeyCode(), false);
        } else if (locked) { locked = false; release(mc); } // ya sentado: W/S andan
    }

    /** Despues de cada tick: el bote mira hacia donde miras (se conduce con el raton). */
    public static void postTick(Minecraft mc) {
        if (!Emotes.boatLocal() || mc.thePlayer == null) return;
        mc.thePlayer.renderYawOffset = mc.thePlayer.rotationYaw;
        if (mc.thePlayer.isSprinting()) mc.thePlayer.setSprinting(false);
        mc.thePlayer.distanceWalkedOnStepModified = 0f;
    }

    /** Primera persona: Minecraft no dibuja tu cuerpo, asi que el bote se dibuja aparte en el mundo, debajo de ti,
     *  para que lo veas al mirar hacia abajo (RenderWorldLastEvent). */
    public static void renderFirstPerson(float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.thePlayer;
        if (p == null || mc.gameSettings.thirdPersonView != 0 || !Emotes.boatLocal()) return;
        net.minecraft.client.renderer.entity.RenderManager rm = mc.getRenderManager();
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - rm.viewerPosX;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - rm.viewerPosY;
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - rm.viewerPosZ;
        float yaw = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.rotate(180f - yaw, 0f, 1f, 0f);  // como RendererLivingEntity: el espacio del modelo del jugador
        GlStateManager.scale(-1f, -1f, 1f);
        GlStateManager.scale(0.9375f, 0.9375f, 0.9375f);
        GlStateManager.translate(0f, -1.5078125f, 0f);
        int light = p.getBrightnessForRender(pt);
        net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536f);
        net.minecraft.client.renderer.RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        if (Emotes.kartStart(p) >= 0) { if (KartEmote.visible(p)) KartEmote.render(p); } else render(p);
        GlStateManager.disableRescaleNormal();
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    // ---------------------------------------------------------------- estado visual por jugador
    private static final Map<UUID, double[]> ST = new HashMap<UUID, double[]>();

    public static boolean visible(AbstractClientPlayer p) { return Emotes.boatStart(p) >= 0; }

    private static double[] state(AbstractClientPlayer p) {
        double[] s = ST.get(p.getUniqueID());
        if (s == null) { s = new double[]{0, 0, 1, p.posX, p.posZ, p.ticksExisted, 0, System.nanoTime()}; ST.put(p.getUniqueID(), s); }
        if (ST.size() > 64) {
            Minecraft mc = Minecraft.getMinecraft();
            for (Iterator<UUID> it = ST.keySet().iterator(); it.hasNext(); ) { UUID u = it.next(); if (!u.equals(p.getUniqueID()) && (mc.theWorld == null || mc.theWorld.getPlayerEntityByUUID(u) == null)) it.remove(); }
        }
        double t = (System.currentTimeMillis() - Emotes.boatStart(p)) / 1000.0;
        long now = System.nanoTime();
        double dt = Math.max(0, Math.min(0.1, (now - s[7]) / 1e9));
        s[7] = now;
        double vel;
        {
            if (p.ticksExisted != (int) s[5]) {
                int ticks = Math.max(1, Math.min(10, p.ticksExisted - (int) s[5]));
                double dx = (p.posX - s[3]) / ticks, dz = (p.posZ - s[4]) / ticks, yaw = Math.toRadians(p.renderYawOffset);
                s[6] = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
                s[3] = p.posX; s[4] = p.posZ; s[5] = p.ticksExisted;
            }
            vel = s[6];
        }
        double target = t >= SUMMON && Math.abs(vel) > 0.03 ? 1 : 0;
        if (Math.abs(vel) > 0.03) s[2] = Math.signum(vel);
        s[0] += (target - s[0]) * (1 - Math.exp(-dt * 7));
        s[1] += dt * 7.85 * s[0] * s[2];
        return s;
    }

    private static double clamp01(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    private static double ease(double x) { x = clamp01(x); return x * x * (3 - 2 * x); }
    private static double seg(double t, double a, double b) { return ease((t - a) / (b - a)); }
    private static double lerp(double a, double b, double k) { return a + (b - a) * k; }

    /** Pose del jugador (despues de que Minecraft coloque el modelo). Los pivotes se ponen en valor absoluto: en 1.8.9 Minecraft no los reinicia todos. */
    static void pose(AbstractClientPlayer p, ModelPlayer m, float armY) {
        if (Emotes.kartStart(p) >= 0) { KartEmote.pose(p, m, armY); return; } // Mini Kart: sentado al volante
        double t = (System.currentTimeMillis() - Emotes.boatStart(p)) / 1000.0;
        double[] s = state(p);
        double ride = s[0], ph = s[1];
        double sit = seg(t, 1.2, 1.6), tuck = Math.sin(Math.PI * clamp01((t - 1.15) / 0.45));
        float legP = (float) lerp(0, -1.2566, sit) - (float) (0.55 * tuck), legY = (float) (0.314 * sit);
        m.bipedRightLeg.rotateAngleX = legP; m.bipedRightLeg.rotateAngleY = legY; m.bipedRightLeg.rotateAngleZ = 0f;
        m.bipedLeftLeg.rotateAngleX = legP; m.bipedLeftLeg.rotateAngleY = -legY; m.bipedLeftLeg.rotateAngleZ = 0f;
        double aUp = seg(t, 0.0, 0.35), aLift = seg(t, 0.35, 0.8), aFront = seg(t, 0.8, 1.2), aSeat = seg(t, 1.25, 1.65);
        // atras por encima del hombro (agarra el bote) -> arriba (lo sube) -> delante (lo baja) -> sentado
        double armP = lerp(lerp(lerp(lerp(0, -3.35, aUp), -2.95, aLift), -1.05, aFront), -0.63, aSeat);
        double armR = 0.22 * aUp * (1 - aSeat);
        double row = Math.sin(-ph), idle = t > SUMMON ? Math.sin(t * 1.6) * 0.03 : 0;
        float rP = (float) (armP + aSeat * (ride * (-0.35 + 0.32 * row) + idle));
        float rY = (float) (aSeat * ride * 0.18 * Math.cos(-ph + 1));
        m.bipedRightArm.rotateAngleX = rP; m.bipedRightArm.rotateAngleY = -rY; m.bipedRightArm.rotateAngleZ = (float) armR;
        m.bipedLeftArm.rotateAngleX = rP; m.bipedLeftArm.rotateAngleY = rY; m.bipedLeftArm.rotateAngleZ = (float) -armR;
        m.bipedBody.rotateAngleX = (float) (0.18 * Math.sin(Math.PI * clamp01((t - 0.7) / 0.6)) + aSeat * ride * 0.08 * (row + 0.6));
        if (t > SUMMON) m.bipedHead.rotateAngleX += (float) (Math.sin(t * 1.6 + 0.8) * 0.02);
        float dy = (float) (SEAT * sit - 9 * Math.sin(Math.PI * clamp01((t - 1.15) / 0.45)) + 0.9 * Math.sin(Math.PI * clamp01((t - 1.6) / 0.22)));
        m.bipedHead.rotationPointY = dy; m.bipedBody.rotationPointY = dy;
        m.bipedRightArm.rotationPointY = armY + dy; m.bipedLeftArm.rotationPointY = armY + dy;
        m.bipedRightLeg.rotationPointY = 12f + dy; m.bipedLeftLeg.rotationPointY = 12f + dy;
        m.bipedRightLeg.rotationPointZ = 0.1f - (float) sit; m.bipedLeftLeg.rotationPointZ = 0.1f - (float) sit;
    }

    // ---------------------------------------------------------------- el bote de 1.8.9 (ModelBoat, textura 64x32)
    private static final List<float[]> HULL = new ArrayList<float[]>();
    private static final List<int[]> HULL_UV = new ArrayList<int[]>();
    static {
        part(0, 4, 0, (float) (Math.PI / 2), 0, 0, 0, 8, -12, -8, -3, 24, 16, 4);    // fondo
        part(-11, 4, 0, 0, (float) (Math.PI * 1.5), 0, 0, 0, -10, -7, -1, 20, 6, 2); // lados
        part(11, 4, 0, 0, (float) (Math.PI / 2), 0, 0, 0, -10, -7, -1, 20, 6, 2);
        part(0, 4, -9, 0, (float) Math.PI, 0, 0, 0, -10, -7, -1, 20, 6, 2);
        part(0, 4, 9, 0, 0, 0, 0, 0, -10, -7, -1, 20, 6, 2);
    }

    private static void part(float px, float py, float pz, float pitch, float yaw, float roll, int u, int v,
                             float x, float y, float z, float sx, float sy, float sz) {
        float f = x + sx, g = y + sy, h = z + sz;
        float[][] c = {{x, y, z}, {f, y, z}, {f, g, z}, {x, g, z}, {x, y, h}, {f, y, h}, {f, g, h}, {x, g, h}};
        float[] P = new float[24];
        double cx = Math.cos(pitch), sxn = Math.sin(pitch), cy = Math.cos(yaw), syn = Math.sin(yaw), cz = Math.cos(roll), szn = Math.sin(roll);
        for (int i = 0; i < 8; i++) {
            double a = c[i][0], b = c[i][1], d = c[i][2];
            double b1 = b * cx - d * sxn, d1 = b * sxn + d * cx;
            double a2 = a * cy + d1 * syn, d2 = -a * syn + d1 * cy;
            double a3 = a2 * cz - b1 * szn, b3 = a2 * szn + b1 * cz;
            P[i * 3] = (float) ((a3 + px) / 16.0); P[i * 3 + 1] = (float) ((b3 + py) / 16.0); P[i * 3 + 2] = (float) ((d2 + pz) / 16.0);
        }
        HULL.add(P); HULL_UV.add(new int[]{u, v, (int) sx, (int) sy, (int) sz});
    }

    /** Dibuja el bote de este jugador en el espacio del modelo del jugador (y hacia abajo, pies en y = 1.5). */
    static void render(AbstractClientPlayer p) {
        long st = Emotes.boatStart(p);
        if (st < 0) return;
        double t = (System.currentTimeMillis() - st) / 1000.0;
        double k1 = seg(t, 0.35, 0.8), k2 = seg(t, 0.8, 1.2), k3 = seg(t, 1.2, 1.5);
        double oy = lerp(lerp(lerp(-0.75, -1.9, k1), 0, k2), 0, k3);
        double oz = lerp(lerp(lerp(0.55, 0.0, k1), -0.95, k2), 0, k3);
        double pitch = lerp(lerp(90, 180, k1), 360, k2);
        double scale = lerp(0.15, 1, seg(t, 0, 0.35));
        double land = 0.035 * Math.sin(Math.PI * clamp01((t - 1.6) / 0.22));
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, 1.5078125f, 0f);
        GlStateManager.scale(1f / 0.9375f, 1f / 0.9375f, 1f / 0.9375f);
        GlStateManager.translate(0f, (float) (oy + land), (float) oz);
        GlStateManager.translate(0f, -0.3125f, 0f);
        if (pitch % 360 != 0) GlStateManager.rotate((float) pitch, 1f, 0f, 0f);
        GlStateManager.scale((float) scale, (float) scale, (float) scale);
        GlStateManager.translate(0f, 0.3125f, 0f);
        GlStateManager.translate(0f, -0.4375f, 0f); // el bote de 1.8.9 va medio hundido en el agua: en tierra se sube para que apoye en el suelo
        GlStateManager.rotate(90f, 0f, 1f, 0f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEX);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableCull();
        Tessellator ts = Tessellator.getInstance();
        WorldRenderer wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        for (int i = 0; i < HULL.size(); i++) box(wr, HULL.get(i), HULL_UV.get(i));
        ts.draw();
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static void box(WorldRenderer wr, float[] P, int[] t) {
        float u = t[0], v = t[1], dx = t[2], dy = t[3], dz = t[4];
        float j = u, k = u + dz, l = u + dz + dx, m = u + dz + dx + dx, n = u + dz + dx + dz, o = u + dz + dx + dz + dx;
        float pp = v, q = v + dz, r = v + dz + dy;
        float cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < 8; i++) { cx += P[i * 3]; cy += P[i * 3 + 1]; cz += P[i * 3 + 2]; }
        cx /= 8; cy /= 8; cz /= 8;
        face(wr, P, 5, 4, 0, 1, k, pp, l, q, cx, cy, cz);
        face(wr, P, 2, 3, 7, 6, l, q, m, pp, cx, cy, cz);
        face(wr, P, 0, 4, 7, 3, j, q, k, r, cx, cy, cz);
        face(wr, P, 1, 0, 3, 2, k, q, l, r, cx, cy, cz);
        face(wr, P, 5, 1, 2, 6, l, q, n, r, cx, cy, cz);
        face(wr, P, 4, 5, 6, 7, n, q, o, r, cx, cy, cz);
    }

    private static void face(WorldRenderer wr, float[] P, int a, int b, int c, int d, float u1, float v1, float u2, float v2, float cx, float cy, float cz) {
        float ax = P[a * 3], ay = P[a * 3 + 1], az = P[a * 3 + 2];
        float e1x = P[b * 3] - ax, e1y = P[b * 3 + 1] - ay, e1z = P[b * 3 + 2] - az, e2x = P[d * 3] - ax, e2y = P[d * 3 + 1] - ay, e2z = P[d * 3 + 2] - az;
        float nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) return;
        nx /= len; ny /= len; nz /= len;
        float fx = (ax + P[c * 3]) / 2 - cx, fy = (ay + P[c * 3 + 1]) / 2 - cy, fz = (az + P[c * 3 + 2]) / 2 - cz;
        if (nx * fx + ny * fy + nz * fz < 0) { nx = -nx; ny = -ny; nz = -nz; }
        float W = 64f, H = 32f;
        wr.pos(ax, ay, az).tex(u2 / W, v1 / H).color(255, 255, 255, 255).normal(nx, ny, nz).endVertex();
        wr.pos(P[b * 3], P[b * 3 + 1], P[b * 3 + 2]).tex(u1 / W, v1 / H).color(255, 255, 255, 255).normal(nx, ny, nz).endVertex();
        wr.pos(P[c * 3], P[c * 3 + 1], P[c * 3 + 2]).tex(u1 / W, v2 / H).color(255, 255, 255, 255).normal(nx, ny, nz).endVertex();
        wr.pos(P[d * 3], P[d * 3 + 1], P[d * 3 + 2]).tex(u2 / W, v2 / H).color(255, 255, 255, 255).normal(nx, ny, nz).endVertex();
    }
}
