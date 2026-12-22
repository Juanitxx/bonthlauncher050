package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

/**
 * Hit Range: circulo de 3 bloques en los pies de cada jugador cercano (verde = fuera de alcance, rojo = le puedes pegar).
 * En 1.8.9 se dibuja en el mundo de verdad (con profundidad): no se ve a traves de las paredes y de lado se ve normal.
 */
public final class HitRange {
    private static final double REACH = 3.0, RANGE = 20.0;
    private static final int SEG = 72, MAXP = 8;
    private static final double[] COS = new double[SEG + 1], SIN = new double[SEG + 1];
    static { for (int i = 0; i <= SEG; i++) { COS[i] = Math.cos(i * Math.PI * 2 / SEG); SIN[i] = Math.sin(i * Math.PI * 2 / SEG); } }

    private HitRange() {}

    public static void render(float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Module.HITRANGE.on() || mc.thePlayer == null || mc.theWorld == null) return;
        double cx = mc.getRenderManager().viewerPosX, cy = mc.getRenderManager().viewerPosY, cz = mc.getRenderManager().viewerPosZ;
        Vec3 eye = mc.thePlayer.getPositionEyes(pt);
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.enableDepth(); // paredes y jugadores tapan la linea (no se ve a traves)
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GL11.glLineWidth(2.5f);
        int shown = 0;
        if (Module.HITRANGE.flag("self")) ring(mc.thePlayer, pt, cx, cy, cz, 0xFF5AB4FF);
        for (EntityPlayer p : mc.theWorld.playerEntities) {
            if (p == mc.thePlayer || p.isInvisible() || !p.isEntityAlive() || p.isSpectator()) continue;
            double dy = p.posY - mc.thePlayer.posY, hd = Math.hypot(p.posX - mc.thePlayer.posX, p.posZ - mc.thePlayer.posZ);
            if (hd > RANGE) continue;
            if (dy > 1.0 && hd > 5.0) continue; // si esta mas arriba que tu, solo de cerca
            if (++shown > MAXP) break;
            AxisAlignedBB box = p.getEntityBoundingBox();
            double nx = Math.max(box.minX, Math.min(eye.xCoord, box.maxX)), ny = Math.max(box.minY, Math.min(eye.yCoord, box.maxY)), nz = Math.max(box.minZ, Math.min(eye.zCoord, box.maxZ));
            boolean in = eye.squareDistanceTo(new Vec3(nx, ny, nz)) <= REACH * REACH;
            ring(p, pt, cx, cy, cz, in ? 0xFFFF3B3B : 0xFF3BE070);
        }
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static void ring(EntityPlayer p, float pt, double cx, double cy, double cz, int col) {
        double x = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt - cx;
        double y = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt - cy + 0.02;
        double z = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt - cz;
        int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
        Tessellator ts = Tessellator.getInstance();
        WorldRenderer wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= SEG; i++) wr.pos(x + COS[i] * REACH, y, z + SIN[i] * REACH).color(r, g, b, 230).endVertex();
        ts.draw();
    }
}
