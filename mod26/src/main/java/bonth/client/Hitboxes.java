package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Hitbox: la misma que la de F3+B (caja, linea roja de los ojos y la flecha azul de hacia donde mira), pero del color que elijas. */
public class Hitboxes {
    private static final double RANGE = 48;
    private static final int MAX = 64;
    private static int lastAge = -1;
    private static long tickAt;

    public static void render(GuiGraphicsExtractor c) {
        Minecraft mc = Minecraft.getInstance();
        if (!Module.HITBOX.on() || mc.player == null || mc.level == null || !Waypoints.setupCamera(c, mc)) return;
        int age = mc.player.tickCount; long now = System.nanoTime();
        if (age != lastAge) { lastAge = age; tickAt = now; }
        float pt = (float) Math.min(1.0, (now - tickAt) / 50_000_000.0);
        int col = Config.COLORS[Math.floorMod((int) Module.HITBOX.num("color"), Config.COLORS.length)];
        boolean eyes = Module.HITBOX.flag("eyes"), look = Module.HITBOX.flag("look"), self = !"FIRST_PERSON".equals(String.valueOf(R26.call(mc.options, "getCameraType")));
        int n = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player && !self) continue;
            if (e.isInvisible() || mc.player.distanceToSqr(e) > RANGE * RANGE || ++n > MAX) continue;
            Vec3 p = e.getPosition(pt);
            AABB b = e.getBoundingBox().move(p.subtract(e.position()));
            box(c, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, col);
            if (e instanceof LivingEntity) {
                double eyeY = p.y + (e.getEyeY() - e.getY());
                if (eyes) box(c, b.minX, eyeY - 0.01, b.minZ, b.maxX, eyeY + 0.01, b.maxZ, 0xFFFF0000);
                if (look) { Vec3 d = e.getViewVector(pt); line(c, p.x, eyeY, p.z, p.x + d.x * 2, eyeY + d.y * 2, p.z + d.z * 2, 0xFF0000FF); }
            }
        }
    }

    private static void box(GuiGraphicsExtractor c, double x1, double y1, double z1, double x2, double y2, double z2, int col) {
        line(c, x1, y1, z1, x2, y1, z1, col); line(c, x2, y1, z1, x2, y1, z2, col); line(c, x2, y1, z2, x1, y1, z2, col); line(c, x1, y1, z2, x1, y1, z1, col);
        line(c, x1, y2, z1, x2, y2, z1, col); line(c, x2, y2, z1, x2, y2, z2, col); line(c, x2, y2, z2, x1, y2, z2, col); line(c, x1, y2, z2, x1, y2, z1, col);
        line(c, x1, y1, z1, x1, y2, z1, col); line(c, x2, y1, z1, x2, y2, z1, col); line(c, x2, y1, z2, x2, y2, z2, col); line(c, x1, y1, z2, x1, y2, z2, col);
    }

    private static void line(GuiGraphicsExtractor c, double ax, double ay, double az, double bx, double by, double bz, int col) {
        double[] a = Waypoints.project(ax, ay, az), b = Waypoints.project(bx, by, bz);
        if (a == null || b == null || a[2] <= 0.05 || b[2] <= 0.05) return;
        double dx = b[0] - a[0], dy = b[1] - a[1];
        if (dx * dx + dy * dy > 4000 * 4000) return;
        Draw.line(c, (int) a[0], (int) a[1], (int) b[0], (int) b[1], 1, col);
    }
}
