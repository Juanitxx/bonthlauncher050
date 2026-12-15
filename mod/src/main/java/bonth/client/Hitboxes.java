package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Hitbox: la misma que la de F3+B (caja, linea roja de los ojos y la flecha azul de hacia donde mira), pero del color que elijas. */
public class Hitboxes {
    private static final double RANGE = 48;
    private static final int MAX = 64;
    private static boolean vanillaOn;
    private static int lastAge = -1;
    private static long tickAt;

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        // Antes se usaba la hitbox oficial (F3+B); si quedo prendida por eso, se apaga una vez.
        if (vanillaOn) { try { Compat.vanillaHitbox(false); } catch (Throwable t) { } vanillaOn = false; }
        if (!Module.HITBOX.on() || mc.player == null || mc.world == null || !Waypoints.setupCamera(c, mc)) return;
        int age = mc.player.age; long now = System.nanoTime();
        if (age != lastAge) { lastAge = age; tickAt = now; }
        float pt = (float) Math.min(1.0, (now - tickAt) / 50_000_000.0);
        int col = Config.COLORS[Math.floorMod((int) Module.HITBOX.num("color"), Config.COLORS.length)];
        boolean eyes = Module.HITBOX.flag("eyes"), look = Module.HITBOX.flag("look"), self = !mc.options.getPerspective().isFirstPerson();
        int n = 0;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player && !self) continue;
            if (e.isInvisible() || mc.player.squaredDistanceTo(e) > RANGE * RANGE || ++n > MAX) continue;
            Vec3d p = e.getLerpedPos(pt), o = new Vec3d(e.getX(), e.getY(), e.getZ());
            Box b = e.getBoundingBox().offset(p.subtract(o));
            box(c, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, col);
            if (e instanceof LivingEntity) {
                double eyeY = p.y + (e.getEyePos().y - e.getY());
                if (eyes) box(c, b.minX, eyeY - 0.01, b.minZ, b.maxX, eyeY + 0.01, b.maxZ, 0xFFFF0000);
                if (look) {
                    Vec3d d = e.getRotationVec(pt);
                    line(c, p.x, eyeY, p.z, p.x + d.x * 2, eyeY + d.y * 2, p.z + d.z * 2, 0xFF0000FF);
                }
            }
        }
    }

    private static void box(DrawContext c, double x1, double y1, double z1, double x2, double y2, double z2, int col) {
        line(c, x1, y1, z1, x2, y1, z1, col); line(c, x2, y1, z1, x2, y1, z2, col); line(c, x2, y1, z2, x1, y1, z2, col); line(c, x1, y1, z2, x1, y1, z1, col);
        line(c, x1, y2, z1, x2, y2, z1, col); line(c, x2, y2, z1, x2, y2, z2, col); line(c, x2, y2, z2, x1, y2, z2, col); line(c, x1, y2, z2, x1, y2, z1, col);
        line(c, x1, y1, z1, x1, y2, z1, col); line(c, x2, y1, z1, x2, y2, z1, col); line(c, x2, y1, z2, x2, y2, z2, col); line(c, x1, y1, z2, x1, y2, z2, col);
    }

    /** Linea 3D proyectada a la pantalla; se salta si queda detras de la camara. */
    private static void line(DrawContext c, double ax, double ay, double az, double bx, double by, double bz, int col) {
        double[] a = Waypoints.project(ax, ay, az), b = Waypoints.project(bx, by, bz);
        if (a == null || b == null || a[2] <= 0.05 || b[2] <= 0.05) return;
        double dx = b[0] - a[0], dy = b[1] - a[1];
        if (dx * dx + dy * dy > 4000 * 4000) return;
        Draw.line(c, (int) a[0], (int) a[1], (int) b[0], (int) b[1], 1, col);
    }
}
