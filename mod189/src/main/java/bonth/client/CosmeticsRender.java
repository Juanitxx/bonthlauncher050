package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dibuja los cosmeticos (cajas de colores y capas con imagen) pegados a cada parte del cuerpo, igual que en las otras versiones. */
public final class CosmeticsRender {
    private static final Map<String, float[]> PIVOT = new HashMap<String, float[]>();
    static {
        PIVOT.put("Head", new float[]{0, 24}); PIVOT.put("Body", new float[]{0, 24}); PIVOT.put("RightArm", new float[]{5, 22});
        PIVOT.put("LeftArm", new float[]{-5, 22}); PIVOT.put("RightLeg", new float[]{1.9f, 12}); PIVOT.put("LeftLeg", new float[]{-1.9f, 12});
    }
    /** Se suma una vez por cuadro: reparte el presupuesto de jugadores dibujados. */
    public static int frame;
    private static int seenFrame = -1, used, budgetFrame = -1, budget;
    private static float swing = 6f, lean, wingAng = 10f;

    private CosmeticsRender() {}

    private static ModelRenderer part(ModelPlayer m, String name) {
        if ("Head".equals(name)) return m.bipedHead;
        if ("Body".equals(name)) return m.bipedBody;
        if ("RightArm".equals(name)) return m.bipedRightArm;
        if ("LeftArm".equals(name)) return m.bipedLeftArm;
        if ("RightLeg".equals(name)) return m.bipedRightLeg;
        if ("LeftLeg".equals(name)) return m.bipedLeftLeg;
        return null;
    }

    /** Lejos (mas de 36 bloques) no se dibujan; con mucha gente, solo los cercanos y nunca mas de 24. */
    private static boolean allowed(AbstractClientPlayer p) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || p == mc.thePlayer) return true;
        double d2 = p.getDistanceSqToEntity(mc.thePlayer);
        if (d2 > 36 * 36) return false;
        if (seenFrame != frame) { seenFrame = frame; used = 0; }
        used++;
        return !(used > 24 || (used > 12 && d2 > 10 * 10));
    }

    /** Movimiento de la capa como la de vanilla (usa los mismos datos de velocidad del jugador). */
    private static void capeMotion(AbstractClientPlayer p, float pt) {
        double d0 = p.prevChasingPosX + (p.chasingPosX - p.prevChasingPosX) * pt - (p.prevPosX + (p.posX - p.prevPosX) * pt);
        double d1 = p.prevChasingPosY + (p.chasingPosY - p.prevChasingPosY) * pt - (p.prevPosY + (p.posY - p.prevPosY) * pt);
        double d2 = p.prevChasingPosZ + (p.chasingPosZ - p.prevChasingPosZ) * pt - (p.prevPosZ + (p.posZ - p.prevPosZ) * pt);
        float f = p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * pt;
        double s = MathHelper.sin(f * (float) Math.PI / 180f), c = -MathHelper.cos(f * (float) Math.PI / 180f);
        float f1 = MathHelper.clamp_float((float) d1 * 10f, -6f, 32f);
        float f2 = (float) (d0 * s + d2 * c) * 100f;
        float f3 = (float) (d0 * c - d2 * s) * 100f;
        if (f2 < 0f) f2 = 0f;
        float cam = p.prevCameraYaw + (p.cameraYaw - p.prevCameraYaw) * pt;
        f1 += MathHelper.sin((p.prevDistanceWalkedModified + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * pt) * 6f) * 32f * cam;
        if (p.isSneaking()) f1 += 25f;
        swing = 6f + f2 / 2f + f1;
        lean = f3 / 2f;
        double tw = System.nanoTime() / 1.0e9;
        wingAng = (float) (9 + 7 * Math.sin(tw * 2.3 + p.getEntityId()) + Math.max(0, Math.min(55, swing - 9)) * 0.5);
    }

    private static void rot(float x, float y, float z, float degX, float degZ) {
        GlStateManager.translate(x, y, z);
        if (degX != 0f) GlStateManager.rotate(degX, 1f, 0f, 0f);
        if (degZ != 0f) GlStateManager.rotate(degZ, 0f, 0f, 1f);
        GlStateManager.translate(-x, -y, -z);
    }

    private static void rotY(float x, float z, float deg) {
        GlStateManager.translate(x, 0f, z);
        GlStateManager.rotate(deg, 0f, 1f, 0f);
        GlStateManager.translate(-x, 0f, -z);
    }

    /** Se llama desde la capa de cosmeticos con el modelo ya colocado. */
    public static void draw(ModelPlayer model, AbstractClientPlayer p, Look look, float pt) {
        // emote del bote: el bote de Minecraft debajo del jugador (aunque no lleve cosmeticos)
        if (!p.isInvisible() && BoatEmote.visible(p)) { try { BoatEmote.render(p); } catch (Throwable ignored) { } }
        // Mini-Me: copia pequena del jugador en su hombro derecho (con su skin)
        if (look != null && look.minime && !p.isInvisible() && allowed(p)) { try { MiniMe.draw(model, p); } catch (Throwable ignored) { } }
        if (look != null && look.bear && !p.isInvisible() && allowed(p)) { try { MiniMe.drawBear(model, p, look.bearKind); } catch (Throwable ignored) { } }
        if (look == null || (look.cubeCount == 0 && look.capeImg == null) || p.isInvisible() || !allowed(p)) return;
        capeMotion(p, pt);
        GlStateManager.pushMatrix();
        if (p.isSneaking()) GlStateManager.translate(0f, 0.2f, 0f);
        GlStateManager.disableCull();
        for (Map.Entry<String, Look.Parts> e : look.parts().entrySet()) {
            ModelRenderer mp = part(model, e.getKey());
            float[] pv = PIVOT.get(e.getKey());
            if (mp == null || pv == null) continue;
            Look.Parts parts = e.getValue();
            GlStateManager.pushMatrix();
            mp.postRender(0.0625f);
            if (!parts.fixed.isEmpty()) boxes(parts.fixed, pv[0], pv[1]);
            if (!parts.cape.isEmpty() || (look.capeImg != null && "Body".equals(e.getKey()))) {
                GlStateManager.pushMatrix();
                rot(0f, 0f, 2f / 16f, swing, lean);
                if (!parts.cape.isEmpty()) boxes(parts.cape, pv[0], pv[1]);
                if (look.capeImg != null && look.imgCube != null && "Body".equals(e.getKey())) {
                    ResourceLocation tex = CapeImages.get(look.capeImg);
                    if (tex != null) imgQuad(tex, look.imgCube.get(0), pv[0], pv[1]);
                }
                GlStateManager.popMatrix();
            }
            if (!parts.wingR.isEmpty()) { GlStateManager.pushMatrix(); rotY(-1f / 16f, 2.2f / 16f, wingAng); boxes(parts.wingR, pv[0], pv[1]); GlStateManager.popMatrix(); }
            if (!parts.wingL.isEmpty()) { GlStateManager.pushMatrix(); rotY(1f / 16f, 2.2f / 16f, -wingAng); boxes(parts.wingL, pv[0], pv[1]); GlStateManager.popMatrix(); }
            GlStateManager.popMatrix();
        }
        // Capa de Bonth sin cubos en "Body" pero con imagen (la imagen va pegada al cuerpo)
        if (look.capeImg != null && !look.parts().containsKey("Body") && look.imgCube != null) {
            GlStateManager.pushMatrix();
            model.bipedBody.postRender(0.0625f);
            rot(0f, 0f, 2f / 16f, swing, lean);
            ResourceLocation tex = CapeImages.get(look.capeImg);
            if (tex != null) imgQuad(tex, look.imgCube.get(0), 0f, 24f);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    // ---- dibujo de las cajas ----
    private static WorldRenderer wr;
    private static boolean moving;
    private static float tCos, tSin, tDy, tAx;

    private static final float[] PX = new float[4], PY = new float[4], PZ = new float[4];
    static void boxes(List<Look.Cube> cubes, float px, float py) {
        if (budgetFrame != frame) { budgetFrame = frame; budget = 16000; }
        if (cubes.size() > budget) return;
        budget -= cubes.size();
        long ms = System.nanoTime() / 1000000L;
        GlStateManager.disableTexture2D();
        Tessellator ts = Tessellator.getInstance();
        wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        for (Look.Cube c : cubes) {
            if (c.poly == null && c.pcol != null && !inWin(c.pcol, ms)) continue; // fuera de su momento (Duck Hat)
            int n = (c.kind >> 14) & 63;
            if (n > 1 && ((c.kind >> 8) & 63) != (int) ((ms / (((c.kind >> 20) & 255) * 25L)) % n)) continue; // capa animada: solo el cuadro actual
            box(c, px, py);
        }
        ts.draw();
        GlStateManager.enableTexture2D();
    }

    private static void box(Look.Cube c, float px, float py) {
        moving = c.spin != 0f || c.bob != 0f;
        if (moving) {
            double t = System.nanoTime() / 1.0e9;
            double ang = Math.toRadians((c.spin * t) % 360.0);
            tCos = (float) Math.cos(ang); tSin = (float) Math.sin(ang);
            tDy = (float) (-c.bob / 16.0 * Math.sin(t * Math.PI * 2 / 2.4));
            tAx = px / 16f;
        }
        if (c.poly != null) poly(c, px, py); else boxRaw(c, px, py);
        moving = false;
    }

    private static void poly(Look.Cube c, float px, float py) {
        float[] v = c.poly; int[] col = c.pcol;
        float[] X = PX, Y = PY, Z = PZ; // sin crear arreglos en cada pieza (menos tirones)
        for (int i = 0; i < 4; i++) { X[i] = -(v[i * 3] - px) / 16f; Y[i] = (py - v[i * 3 + 1]) / 16f; Z[i] = v[i * 3 + 2] / 16f; }
        float ax = X[1] - X[0], ay = Y[1] - Y[0], az = Z[1] - Z[0], bx = X[3] - X[0], by = Y[3] - Y[0], bz = Z[3] - Z[0];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) return;
        nx /= len; ny /= len; nz /= len;
        for (int i = 0; i < 4; i++) vert(col[i], nx, ny, nz, X[i], Y[i], Z[i], 0f, 0f);
    }

    private static void boxRaw(Look.Cube c, float px, float py) {
        float xa = -(c.x0 - px) / 16f, xb = -(c.x1 - px) / 16f;
        float ya = (py - c.y0) / 16f, yb = (py - c.y1) / 16f;
        float za = c.z0 / 16f, zb = c.z1 / 16f;
        float x0 = Math.min(xa, xb), x1 = Math.max(xa, xb), y0 = Math.min(ya, yb), y1 = Math.max(ya, yb), z0 = Math.min(za, zb), z1 = Math.max(za, zb);
        int col = c.color;
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        if (dz <= 0.02f && dz <= dx && dz <= dy) {
            quad(col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
            quad(col, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
            return;
        }
        int h = (c.kind >> 2) & 63;
        if ((h & 1) == 0) quad(col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        if ((h & 2) == 0) quad(col, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        if ((h & 8) == 0) quad(col, -1, 0, 0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        if ((h & 4) == 0) quad(col, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        if ((h & 32) == 0) quad(col, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        if ((h & 16) == 0) quad(col, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
    }

    private static void quad(int argb, float nx, float ny, float nz, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vert(argb, nx, ny, nz, ax, ay, az, 0f, 0f);
        vert(argb, nx, ny, nz, bx, by, bz, 0f, 1f);
        vert(argb, nx, ny, nz, cx, cy, cz, 1f, 1f);
        vert(argb, nx, ny, nz, dx, dy, dz, 1f, 0f);
    }

    private static void vert(int argb, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        if (moving) {
            float rx = x - tAx;
            float nx2 = nx * tCos + nz * tSin, nz2 = -nx * tSin + nz * tCos;
            x = tAx + rx * tCos + z * tSin; z = -rx * tSin + z * tCos; y += tDy;
            nx = nx2; nz = nz2;
        }
        wr.pos(x, y, z).tex(u, v).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, 255).normal(nx, ny, nz).endVertex();
    }

    /** Capa con imagen: una cara por fuera con el cuadro actual de la tira (spin = cuadros, bob = ms por cuadro). */
    private static void imgQuad(ResourceLocation tex, Look.Cube c, float px, float py) {
        float x0 = -(c.x1 - px) / 16f, x1 = -(c.x0 - px) / 16f, y0 = (py - c.y1) / 16f, y1 = (py - c.y0) / 16f, z = c.z1 / 16f;
        long ms = System.nanoTime() / 1000000L;
        int n = Math.max(1, (int) c.spin), fr = (int) ((ms / Math.max(30L, (long) c.bob)) % n);
        float v0 = fr / (float) n, v1 = (fr + 1) / (float) n;
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GlStateManager.color(1f, 1f, 1f, 1f);
        Tessellator ts = Tessellator.getInstance();
        wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        // x1 = izquierda del jugador = columna 0 de la imagen; arriba = y menor
        wr.pos(x1, y0, z).tex(0, v0).color(255, 255, 255, 255).normal(0, 0, 1).endVertex();
        wr.pos(x1, y1, z).tex(0, v1).color(255, 255, 255, 255).normal(0, 0, 1).endVertex();
        wr.pos(x0, y1, z).tex(1, v1).color(255, 255, 255, 255).normal(0, 0, 1).endVertex();
        wr.pos(x0, y0, z).tex(1, v0).color(255, 255, 255, 255).normal(0, 0, 1).endVertex();
        ts.draw();
    }

    /** True si ms cae dentro de alguna ventana de w = {periodo, desde, hasta, ...}. */
    static boolean inWin(int[] w, long ms) {
        if (w.length < 3 || w[0] <= 0) return true;
        long r = ms % w[0];
        for (int i = 1; i + 1 < w.length; i += 2) if (r >= w[i] && r < w[i + 1]) return true;
        return false;
    }
}
