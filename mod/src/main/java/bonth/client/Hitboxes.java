package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Hitboxes con color propio: se proyecta la caja de cada entidad a la pantalla (igual en todas las versiones). */
public class Hitboxes {
    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || !Module.HITBOX.on()) return;
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return;
        int W = c.getScaledWindowWidth(), H = c.getScaledWindowHeight();
        double tv = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2), th = tv * W / (double) H;
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        Vec3d eye = mc.player.getEyePos();
        Module m = Module.HITBOX;
        int colP = Config.COLORS[Math.floorMod((int) m.num("color"), Config.COLORS.length)];
        int colM = Config.COLORS[Math.floorMod((int) m.num("mobcolor"), Config.COLORS.length)];
        boolean mobs = m.flag("mobs"), fill = m.flag("fill");
        int shown = 0;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || shown >= 40) continue;
            boolean pl = e instanceof PlayerEntity;
            if (!pl && !(mobs && e instanceof LivingEntity)) continue;
            if (e.squaredDistanceTo(mc.player) > 48 * 48) continue;
            try { if (!mc.player.canSee(e)) continue; } catch (Throwable t) { }
            Box b = e.getBoundingBox();
            double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
            double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
            boolean ok = true;
            for (double px : xs) for (double py : ys) for (double pz : zs) {
                double dx = px - eye.x, dy = py - eye.y, dz = pz - eye.z;
                double z = dx * fx + dy * fy + dz * fz;
                if (z < 0.2) { ok = false; break; }
                double x = dx * rx + dz * rz, y = dx * ux + dy * uy + dz * uz;
                double sx = W / 2.0 + (x / z) / th * (W / 2.0), sy = H / 2.0 - (y / z) / tv * (H / 2.0);
                minX = Math.min(minX, sx); maxX = Math.max(maxX, sx); minY = Math.min(minY, sy); maxY = Math.max(maxY, sy);
            }
            if (!ok || maxX < 0 || minX > W || maxY < 0 || minY > H) continue;
            int x1 = (int) minX, y1 = (int) minY, w = Math.max(2, (int) (maxX - minX)), h = Math.max(2, (int) (maxY - minY));
            int col = pl ? colP : colM;
            if (fill) c.fill(x1, y1, x1 + w, y1 + h, Draw.alpha(col, 0x30));
            Draw.border(c, x1, y1, w, h, col);
            shown++;
        }
    }
}
