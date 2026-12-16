package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import org.lwjgl.opengl.GL11;

/** Hitbox: la misma que la de F3+B (caja, linea roja de los ojos y la flecha azul de hacia donde mira), pero del color que elijas. */
public final class Hitboxes {
    private Hitboxes() {}
    private static final double RANGE = 48;

    public static void render(float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Module.HITBOX.on() || mc.thePlayer == null || mc.theWorld == null) return;
        Module hb = Module.HITBOX;
        boolean items = hb.flag("items"), proj = hb.flag("proj"), tgt = hb.flag("tgt");
        Entity aimed = mc.objectMouseOver != null ? mc.objectMouseOver.entityHit : null;
        boolean eyes = Module.HITBOX.flag("eyes"), look = Module.HITBOX.flag("look"), self = mc.gameSettings.thirdPersonView != 0;
        double cx = mc.getRenderManager().viewerPosX, cy = mc.getRenderManager().viewerPosY, cz = mc.getRenderManager().viewerPosZ;
        GlStateManager.pushMatrix();
        GlStateManager.depthMask(false);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GL11.glLineWidth((float) Math.max(1, Math.min(5, hb.num("width"))));
        int n = 0;
        for (Entity e : mc.theWorld.loadedEntityList) {
            if (e == mc.thePlayer && !self) continue;
            if (e.isInvisible() || e.getDistanceSqToEntity(mc.thePlayer) > RANGE * RANGE || ++n > 64) continue;
            double x = e.lastTickPosX + (e.posX - e.lastTickPosX) * pt - cx, y = e.lastTickPosY + (e.posY - e.lastTickPosY) * pt - cy, z = e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt - cz;
            boolean isItem = e instanceof net.minecraft.entity.item.EntityItem, isProj = e instanceof net.minecraft.entity.IProjectile || e instanceof net.minecraft.entity.projectile.EntityFireball;
            if ((isItem && !items) || (isProj && !proj)) continue;
            // color por tipo, como el mod de hitbox de Lunar: jugadores, monstruos, animales, items, proyectiles y el resto
            String key = e instanceof net.minecraft.entity.player.EntityPlayer ? "color" : e instanceof net.minecraft.entity.monster.IMob ? "cmob"
                : e instanceof net.minecraft.entity.passive.IAnimals ? "canimal" : isItem ? "citem" : isProj ? "cproj" : "cother";
            int col = Config.pick(hb.num(tgt && e == aimed ? "tcolor" : key));
            int r = col >> 16 & 255, g = col >> 8 & 255, b = col & 255;
            AxisAlignedBB bb = e.getEntityBoundingBox().offset(-e.posX + x, -e.posY + y, -e.posZ + z);
            RenderGlobal.drawOutlinedBoundingBox(bb, r, g, b, 255);
            if (e instanceof EntityLivingBase) {
                double ey = y + e.getEyeHeight();
                if (eyes) RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(bb.minX, ey - 0.01, bb.minZ, bb.maxX, ey + 0.01, bb.maxZ), 255, 0, 0, 255);
                if (look) {
                    Vec3 d = e.getLook(pt);
                    Tessellator t = Tessellator.getInstance(); WorldRenderer w = t.getWorldRenderer();
                    w.begin(3, DefaultVertexFormats.POSITION_COLOR);
                    w.pos(x, ey, z).color(0, 0, 255, 255).endVertex();
                    w.pos(x + d.xCoord * 2, ey + d.yCoord * 2, z + d.zCoord * 2).color(0, 0, 255, 255).endVertex();
                    t.draw();
                }
            }
        }
        GL11.glLineWidth(1.0f);
        GlStateManager.enableTexture2D();
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.depthMask(true);
        GlStateManager.popMatrix();
    }
}
