package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Hitbox como la oficial (F3+B): caja con sus 12 aristas, linea roja a la altura de los ojos y flecha azul hacia donde mira. Se proyecta a la pantalla. */
final class Hitbox26 {
    private Hitbox26() { }
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static double fx, fy, fz, rx, rz, ux, uy, uz, ex, ey, ez, tv, th;
    private static int W, H;

    private static int[] project(double x, double y, double z) {
        double dx = x - ex, dy = y - ey, dz = z - ez, d = dx * fx + dy * fy + dz * fz;
        if (d < 0.1) return null;
        double sx = W / 2.0 + ((dx * rx + dz * rz) / d) / th * (W / 2.0), sy = H / 2.0 - ((dx * ux + dy * uy + dz * uz) / d) / tv * (H / 2.0);
        if (Math.abs(sx) > 5000 || Math.abs(sy) > 5000) return null;
        return new int[]{(int) sx, (int) sy};
    }

    /** Linea de t pixeles agrupada en tramos rectos (pocos fill). */
    static void line(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col) {
        if ((x0 < 0 && x1 < 0) || (y0 < 0 && y1 < 0) || (x0 > W && x1 > W) || (y0 > H && y1 > H)) return;
        int dx = x1 - x0, dy = y1 - y0, n = Math.max(Math.abs(dx), Math.abs(dy));
        if (n > 6000) return;
        if (n == 0) { g.fill(x0, y0, x0 + 1, y0 + 1, col); return; }
        boolean horiz = Math.abs(dx) >= Math.abs(dy);
        int startMajor = horiz ? x0 : y0, lastMajor = startMajor, minor = horiz ? y0 : x0;
        for (int i = 1; i <= n; i++) {
            int major = (horiz ? x0 : y0) + (int) Math.round((horiz ? dx : dy) * (double) i / n);
            int mn = (horiz ? y0 : x0) + (int) Math.round((horiz ? dy : dx) * (double) i / n);
            if (mn != minor || i == n) {
                int endMajor = mn != minor ? lastMajor : major;
                int a = Math.min(startMajor, endMajor), b = Math.max(startMajor, endMajor) + 1;
                if (horiz) g.fill(a, minor, b, minor + 1, col); else g.fill(minor, a, minor + 1, b, col);
                if (mn != minor && i == n) { if (horiz) g.fill(major, mn, major + 1, mn + 1, col); else g.fill(mn, major, mn + 1, major + 1, col); }
                startMajor = major; minor = mn;
            }
            lastMajor = major;
        }
    }

    /** Segmento 3D recortado contra el plano cercano (las lineas cercanas no se estiran por toda la pantalla). */
    private static void seg3(GuiGraphicsExtractor g, double x1, double y1, double z1, double x2, double y2, double z2, int col) {
        double d1 = (x1 - ex) * fx + (y1 - ey) * fy + (z1 - ez) * fz, d2 = (x2 - ex) * fx + (y2 - ey) * fy + (z2 - ez) * fz, n = 0.08;
        if (d1 < n && d2 < n) return;
        if (d1 < n) { double k = (n - d1) / (d2 - d1); x1 += (x2 - x1) * k; y1 += (y2 - y1) * k; z1 += (z2 - z1) * k; }
        else if (d2 < n) { double k = (n - d2) / (d1 - d2); x2 += (x1 - x2) * k; y2 += (y1 - y2) * k; z2 += (z1 - z2) * k; }
        int[] a = project(x1, y1, z1), b = project(x2, y2, z2);
        if (a != null && b != null) line(g, a[0], a[1], b[0], b[1], col);
    }

    static void render(GuiGraphicsExtractor g, Minecraft mc, int w, int h, double fov) {
        W = w; H = h;
        tv = Math.tan(Math.toRadians(fov) / 2); th = tv * W / (double) H;
        double yaw = Math.toRadians(mc.player.getYRot()), pitch = Math.toRadians(mc.player.getXRot());
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); rz = -Math.sin(yaw);
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        Vec3 eye = mc.player.getEyePosition();
        ex = eye.x; ey = eye.y; ez = eye.z;
        int cp = Bonth26.argb("hitbox", 0), cm = Bonth26.argb("hbmobs", 0), ce = Bonth26.argb("hbeye", 1), cl = Bonth26.argb("hblook", 6);
        boolean mobs = Bonth26.on("hbmobs"), eyeLine = Bonth26.on("hbeye"), look = Bonth26.on("hblook"), walls = Bonth26.on("hbwalls");
        int shown = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || shown >= 40) continue;
            boolean pl = e instanceof Player;
            if (!pl && !(mobs && e instanceof LivingEntity)) continue;
            if (e.distanceToSqr(mc.player) > 48 * 48) continue;
            if (walls) { try { if (!mc.player.hasLineOfSight(e)) continue; } catch (Throwable t) { } }
            AABB b = e.getBoundingBox();
            double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
            int col = pl ? cp : cm;
            for (int[] ed : EDGES) {
                int p = ed[0], q = ed[1];
                seg3(g, xs[p & 1], ys[(p >> 1) & 1], zs[(p >> 2) & 1], xs[q & 1], ys[(q >> 1) & 1], zs[(q >> 2) & 1], col);
            }
            double eyeY = e.getEyeY();
            if (eyeLine) {
                seg3(g, b.minX, eyeY, b.minZ, b.maxX, eyeY, b.minZ, ce); seg3(g, b.maxX, eyeY, b.minZ, b.maxX, eyeY, b.maxZ, ce);
                seg3(g, b.maxX, eyeY, b.maxZ, b.minX, eyeY, b.maxZ, ce); seg3(g, b.minX, eyeY, b.maxZ, b.minX, eyeY, b.minZ, ce);
            }
            if (look) {
                double ya = Math.toRadians(e.getYRot()), pa = Math.toRadians(e.getXRot());
                double dxl = -Math.sin(ya) * Math.cos(pa) * 2, dyl = -Math.sin(pa) * 2, dzl = Math.cos(ya) * Math.cos(pa) * 2;
                double x0 = e.getX(), z0 = e.getZ(), x1 = x0 + dxl, y1 = eyeY + dyl, z1 = z0 + dzl;
                seg3(g, x0, eyeY, z0, x1, y1, z1, cl);
                double hl = Math.sqrt(dxl * dxl + dzl * dzl), px = hl > 1e-4 ? -dzl / hl : 1, pz = hl > 1e-4 ? dxl / hl : 0;
                double bx = x1 - dxl * 0.13, by = y1 - dyl * 0.13, bz = z1 - dzl * 0.13;
                seg3(g, x1, y1, z1, bx + px * 0.1, by, bz + pz * 0.1, cl); seg3(g, x1, y1, z1, bx - px * 0.1, by, bz - pz * 0.1, cl);
                seg3(g, x1, y1, z1, bx, by + 0.1, bz, cl); seg3(g, x1, y1, z1, bx, by - 0.1, bz, cl);
            }
            shown++;
        }
    }
}
