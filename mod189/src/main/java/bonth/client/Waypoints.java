package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/** Waypoints: crear uno donde estas y dibujar en el mundo un haz de luz, el contorno del bloque y el nombre con la distancia. */
public final class Waypoints {
    private Waypoints() {}

    public static String dimension(Minecraft mc) {
        if (mc.theWorld == null) return "";
        int d = mc.theWorld.provider.getDimensionId();
        return d == -1 ? "minecraft:the_nether" : d == 1 ? "minecraft:the_end" : d == 0 ? "minecraft:overworld" : "dim:" + d;
    }

    public static double dist(Entity p, Config.Waypoint w) {
        double dx = p.posX - (w.x + 0.5), dy = p.posY - w.y, dz = p.posZ - (w.z + 0.5);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static void addHere(Minecraft mc) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        int n = Config.data.waypoints.size() + 1;
        Config.Waypoint w = new Config.Waypoint("Waypoint " + n, dimension(mc), MathHelper.floor_double(mc.thePlayer.posX), MathHelper.floor_double(mc.thePlayer.posY), MathHelper.floor_double(mc.thePlayer.posZ));
        w.color = Math.floorMod(n - 1, Config.COLORS.length);
        Config.data.waypoints.add(w);
        Module.WAYPOINTS.state().enabled = true;
        Config.save();
        mc.thePlayer.addChatMessage(new ChatComponentText("§c[Bonth]§r " + Tr.t("Waypoint creado:") + " " + w.name + " (" + w.x + " " + w.y + " " + w.z + ")"));
    }

    /** Se llama en RenderWorldLastEvent: todo en 3D real, asi no se mueve al girar la camara. */
    public static void render(float pt) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || !Module.WAYPOINTS.on() || !Module.WAYPOINTS.flag("world") || Config.data.waypoints.isEmpty()) return;
        RenderManager rm = mc.getRenderManager();
        double cx = rm.viewerPosX, cy = rm.viewerPosY, cz = rm.viewerPosZ;
        String dim = dimension(mc);
        int beamA = (int) (Module.WAYPOINTS.num("beama") * 2.55);
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.depthMask(false);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
        for (Config.Waypoint w : Config.data.waypoints) {
            if (!w.enabled || !w.dim.equals(dim)) continue;
            int col = Config.COLORS[Math.floorMod(w.color, Config.COLORS.length)];
            int r = (col >> 16) & 255, g = (col >> 8) & 255, b = col & 255;
            double x = w.x - cx, y = w.y - cy, z = w.z - cz;
            if (w.beam && Module.WAYPOINTS.flag("beamon")) {
                beam(x + 0.5, y, z + 0.5, 0.3, 300, r, g, b, beamA / 2);
                beam(x + 0.5, y, z + 0.5, 0.12, 300, 255, 255, 255, Math.min(255, beamA));
            }
            if (Module.WAYPOINTS.flag("boxon")) {
                GL11.glLineWidth(2f);
                RenderGlobal.drawOutlinedBoundingBox(new AxisAlignedBB(x, y, z, x + 1, y + 1, z + 1), r, g, b, 230);
            }
        }
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        // nombres (se ven a traves de las paredes)
        GlStateManager.disableDepth();
        FontRenderer fr = mc.fontRendererObj;
        for (Config.Waypoint w : Config.data.waypoints) {
            if (!w.enabled || !w.dim.equals(dim)) continue;
            int col = Config.COLORS[Math.floorMod(w.color, Config.COLORS.length)];
            double x = w.x + 0.5 - cx, y = w.y + 1.6 - cy, z = w.z + 0.5 - cz;
            double d = Math.sqrt(x * x + y * y + z * z);
            // lejos: el nombre se acerca a 10 bloques en la misma direccion, asi siempre se lee del mismo tamano
            if (d > 10) { double k = 10 / d; x *= k; y *= k; z *= k; }
            String label = w.name + (w.showDist ? " [" + (int) dist(mc.thePlayer, w) + "m]" : "");
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-rm.playerViewY, 0f, 1f, 0f);
            GlStateManager.rotate(rm.playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1 : 1), 1f, 0f, 0f);
            float s = 0.027f * (float) Math.max(1.0, Math.min(d, 10) / 5);
            GlStateManager.scale(-s, -s, s);
            int tw = fr.getStringWidth(label) / 2;
            GlStateManager.disableTexture2D();
            Tessellator ts = Tessellator.getInstance();
            WorldRenderer wr = ts.getWorldRenderer();
            wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            wr.pos(-tw - 3, -2, 0).color(0, 0, 0, 170).endVertex();
            wr.pos(-tw - 3, 10, 0).color(0, 0, 0, 170).endVertex();
            wr.pos(tw + 3, 10, 0).color(0, 0, 0, 170).endVertex();
            wr.pos(tw + 3, -2, 0).color(0, 0, 0, 170).endVertex();
            wr.pos(-tw - 3, 10, 0).color((col >> 16) & 255, (col >> 8) & 255, col & 255, 255).endVertex();
            wr.pos(-tw - 3, 11, 0).color((col >> 16) & 255, (col >> 8) & 255, col & 255, 255).endVertex();
            wr.pos(tw + 3, 11, 0).color((col >> 16) & 255, (col >> 8) & 255, col & 255, 255).endVertex();
            wr.pos(tw + 3, 10, 0).color((col >> 16) & 255, (col >> 8) & 255, col & 255, 255).endVertex();
            ts.draw();
            GlStateManager.enableTexture2D();
            fr.drawString(label, -tw, 0, -1);
            GlStateManager.popMatrix();
        }
        GlStateManager.enableDepth();
        GlStateManager.disableBlend();
        GlStateManager.enableLighting();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    /** Haz de luz vertical (cuatro caras), como el de un beacon. */
    private static void beam(double x, double y, double z, double half, double h, int r, int g, int b, int a) {
        Tessellator ts = Tessellator.getInstance();
        WorldRenderer wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        double[][] c = {{-half, -half}, {half, -half}, {half, half}, {-half, half}, {-half, -half}};
        for (int i = 0; i < 4; i++) {
            wr.pos(x + c[i][0], y, z + c[i][1]).color(r, g, b, a).endVertex();
            wr.pos(x + c[i][0], y + h, z + c[i][1]).color(r, g, b, 0).endVertex();
            wr.pos(x + c[i + 1][0], y + h, z + c[i + 1][1]).color(r, g, b, 0).endVertex();
            wr.pos(x + c[i + 1][0], y, z + c[i + 1][1]).color(r, g, b, a).endVertex();
        }
        ts.draw();
    }
}
