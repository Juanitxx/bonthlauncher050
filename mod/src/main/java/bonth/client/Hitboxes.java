package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Hitboxes como las oficiales de Minecraft (F3+B): caja en 3D con sus 12 aristas, linea roja a la altura de los ojos y linea azul hacia donde mira.
 * Se proyectan a la pantalla, asi funciona igual en todas las versiones. Los colores y el grosor son configurables.
 */
public class Hitboxes {
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static double fx, fy, fz, rx, rz, ux, uy, uz, ex, ey, ez, tv, th;
    private static int W, H;

    /** Proyecta un punto del mundo a la pantalla; null si queda detras de la camara o demasiado lejos del cuadro. */
    private static int[] project(double x, double y, double z) {
        double dx = x - ex, dy = y - ey, dz = z - ez;
        double d = dx * fx + dy * fy + dz * fz;
        if (d < 0.1) return null;
        double sx = W / 2.0 + ((dx * rx + dz * rz) / d) / th * (W / 2.0);
        double sy = H / 2.0 - ((dx * ux + dy * uy + dz * uz) / d) / tv * (H / 2.0);
        if (Math.abs(sx) > 5000 || Math.abs(sy) > 5000) return null;
        return new int[]{(int) sx, (int) sy};
    }

    private static void seg(DrawContext c, int[] a, int[] b, int t, int col) {
        if (a == null || b == null) return;
        if ((a[0] < 0 && b[0] < 0) || (a[1] < 0 && b[1] < 0) || (a[0] > W && b[0] > W) || (a[1] > H && b[1] > H)) return;
        Draw.line(c, a[0], a[1], b[0], b[1], t, col);
    }

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || !Module.HITBOX.on()) return;
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return;
        W = c.getScaledWindowWidth(); H = c.getScaledWindowHeight();
        tv = Math.tan(Math.toRadians(Waypoints.fov > 1 ? Waypoints.fov : mc.options.getFov().getValue()) / 2); th = tv * W / (double) H;
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); rz = -Math.sin(yaw);
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        Vec3d pos = Compat.camPos(cam);
        ex = pos.x; ey = pos.y; ez = pos.z;
        Module m = Module.HITBOX;
        int colP = Config.COLORS[Math.floorMod((int) m.num("color"), Config.COLORS.length)];
        int colM = Config.COLORS[Math.floorMod((int) m.num("mobcolor"), Config.COLORS.length)];
        int colEye = Config.COLORS[Math.floorMod((int) m.num("eyecolor"), Config.COLORS.length)];
        int colLook = Config.COLORS[Math.floorMod((int) m.num("lookcolor"), Config.COLORS.length)];
        boolean mobs = m.flag("mobs"), fill = m.flag("fill"), eye = m.flag("eye"), look = m.flag("look");
        int t = Math.max(1, Math.min(3, (int) m.num("thick")));
        boolean first = mc.options.getPerspective().isFirstPerson();
        int shown = 0;
        for (Entity e : mc.world.getEntities()) {
            if (shown >= 30) break;
            if (e == mc.player && first) continue;
            boolean pl = e instanceof PlayerEntity;
            if (!pl && !(mobs && e instanceof LivingEntity)) continue;
            if (e.squaredDistanceTo(mc.player) > 40 * 40) continue;
            Box b = e.getBoundingBox();
            double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
            int[][] pt = new int[8][];
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, ok = 0;
            for (int i = 0; i < 8; i++) {
                pt[i] = project(xs[i & 1], ys[(i >> 1) & 1], zs[(i >> 2) & 1]);
                if (pt[i] == null) continue;
                ok++;
                minX = Math.min(minX, pt[i][0]); maxX = Math.max(maxX, pt[i][0]); minY = Math.min(minY, pt[i][1]); maxY = Math.max(maxY, pt[i][1]);
            }
            if (ok < 8 || maxX < 0 || minX > W || maxY < 0 || minY > H) continue;
            int col = pl ? colP : colM;
            if (fill) c.fill(minX, minY, maxX, maxY, Draw.alpha(col, 0x28));
            for (int[] ed : EDGES) seg(c, pt[ed[0]], pt[ed[1]], t, col);
            if (eye) {
                double y = e.getEyeY();
                int[] a = project(b.minX, y, b.minZ), bb = project(b.maxX, y, b.minZ), cc = project(b.maxX, y, b.maxZ), d = project(b.minX, y, b.maxZ);
                seg(c, a, bb, t, colEye); seg(c, bb, cc, t, colEye); seg(c, cc, d, t, colEye); seg(c, d, a, t, colEye);
            }
            if (look) {
                Vec3d eyePos = new Vec3d(e.getX(), e.getEyeY(), e.getZ());
                Vec3d dir = e.getRotationVec(1.0f).multiply(2.0);
                seg(c, project(eyePos.x, eyePos.y, eyePos.z), project(eyePos.x + dir.x, eyePos.y + dir.y, eyePos.z + dir.z), t, colLook);
            }
            shown++;
        }
    }
}
