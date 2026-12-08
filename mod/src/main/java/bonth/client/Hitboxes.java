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

    /** Segmento 3D recortado contra el plano cercano de la camara (asi las lineas cerca de ti no se estiran por toda la pantalla). */
    private static void seg3(DrawContext c, double x1, double y1, double z1, double x2, double y2, double z2, int t, int col) {
        double d1 = (x1 - ex) * fx + (y1 - ey) * fy + (z1 - ez) * fz, d2 = (x2 - ex) * fx + (y2 - ey) * fy + (z2 - ez) * fz, n = 0.08;
        if (d1 < n && d2 < n) return;
        if (d1 < n) { double k = (n - d1) / (d2 - d1); x1 += (x2 - x1) * k; y1 += (y2 - y1) * k; z1 += (z2 - z1) * k; }
        else if (d2 < n) { double k = (n - d2) / (d1 - d2); x2 += (x1 - x2) * k; y2 += (y1 - y2) * k; z2 += (z1 - z2) * k; }
        seg(c, project(x1, y1, z1), project(x2, y2, z2), t, col);
    }

    private static boolean vanillaOn;

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean want = mc.player != null && mc.world != null && Module.HITBOX.on();
        // Primero se usa la hitbox oficial del juego (la de F3+B), igual que Lunar. Solo si la version no lo permite se dibuja la propia.
        if (want && !vanillaOn && Compat.vanillaHitbox(true)) vanillaOn = true;
        else if (!want && vanillaOn) { Compat.vanillaHitbox(false); vanillaOn = false; }
        if (!want || vanillaOn) return;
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
        boolean mobs = m.flag("mobs"), fill = m.flag("fill"), eye = m.flag("eye"), look = m.flag("look"), walls = m.flag("walls");
        int t = Math.max(1, Math.min(3, (int) m.num("thick")));
        boolean first = mc.options.getPerspective().isFirstPerson();
        int shown = 0;
        for (Entity e : mc.world.getEntities()) {
            if (shown >= 30) break;
            if (e == mc.player && first) continue;
            boolean pl = e instanceof PlayerEntity;
            if (!pl && !(mobs && e instanceof LivingEntity)) continue;
            if (e.squaredDistanceTo(mc.player) > 40 * 40) continue;
            if (walls && e != mc.player && !mc.player.canSee(e)) continue; // como la oficial: no se ve a traves de bloques
            Box b = e.getBoundingBox();
            double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
            int col = pl ? colP : colM;
            if (fill) {
                int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, ok = 0;
                for (int i = 0; i < 8; i++) {
                    int[] p = project(xs[i & 1], ys[(i >> 1) & 1], zs[(i >> 2) & 1]);
                    if (p == null) continue;
                    ok++; minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
                }
                if (ok == 8) c.fill(Math.max(0, minX), Math.max(0, minY), Math.min(W, maxX), Math.min(H, maxY), Draw.alpha(col, 0x28));
            }
            for (int[] ed : EDGES) {
                int p = ed[0], q = ed[1];
                seg3(c, xs[p & 1], ys[(p >> 1) & 1], zs[(p >> 2) & 1], xs[q & 1], ys[(q >> 1) & 1], zs[(q >> 2) & 1], t, col);
            }
            if (eye) {
                double y = e.getEyeY();
                seg3(c, b.minX, y, b.minZ, b.maxX, y, b.minZ, t, colEye); seg3(c, b.maxX, y, b.minZ, b.maxX, y, b.maxZ, t, colEye);
                seg3(c, b.maxX, y, b.maxZ, b.minX, y, b.maxZ, t, colEye); seg3(c, b.minX, y, b.maxZ, b.minX, y, b.minZ, t, colEye);
            }
            if (look) {
                double x0 = e.getX(), y0 = e.getEyeY(), z0 = e.getZ();
                Vec3d dir = e.getRotationVec(1.0f).multiply(2.0);
                double x1 = x0 + dir.x, y1 = y0 + dir.y, z1 = z0 + dir.z;
                seg3(c, x0, y0, z0, x1, y1, z1, t, colLook);
                // punta de flecha, como en las versiones nuevas
                double hl = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
                double px = hl > 1e-4 ? -dir.z / hl : 1, pz = hl > 1e-4 ? dir.x / hl : 0;
                double bx = x1 - dir.x * 0.13, by = y1 - dir.y * 0.13, bz = z1 - dir.z * 0.13;
                seg3(c, x1, y1, z1, bx + px * 0.1, by, bz + pz * 0.1, t, colLook); seg3(c, x1, y1, z1, bx - px * 0.1, by, bz - pz * 0.1, t, colLook);
                seg3(c, x1, y1, z1, bx, by + 0.1, bz, t, colLook); seg3(c, x1, y1, z1, bx, by - 0.1, bz, t, colLook);
            }
            shown++;
        }
    }
}
