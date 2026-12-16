package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Waypoints: crear uno donde estas y dibujar las marcas sobre el mundo (se proyectan a la pantalla con la camara, asi funcionan igual en todas las versiones). */
public class Waypoints {
    public static String dimension(MinecraftClient mc) { return mc.world == null ? "" : mc.world.getRegistryKey().getValue().toString(); }

    public static void addHere(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        int n = Config.data.waypoints.size() + 1;
        Config.Waypoint w = new Config.Waypoint("Waypoint " + n, dimension(mc), mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
        w.color = Math.floorMod(n - 1, Config.COLORS.length);
        Config.data.waypoints.add(w);
        Module.WAYPOINTS.state().enabled = true;
        Config.save();
        mc.player.sendMessage(net.minecraft.text.Text.literal("[Bonth] Waypoint creado: " + w.name + " (" + w.x + " " + w.y + " " + w.z + ")"), true);
    }

    /** FOV real del ultimo cuadro (lo guarda el mixin de GameRenderer: incluye correr, zoom y efectos), para que la marca coincida con el mundo. */
    public static volatile double fov = 0;

    private static double fx, fy, fz, rx, rz, ux, uy, uz, ex, ey, ez, tv, th;
    private static int W, H;

    /** Balanceo de la camara al caminar en este cuadro (lo guarda BobMixin): se aplica igual que Minecraft para que lo dibujado no flote. */
    private static org.joml.Matrix4f bob0, bob;
    private static long bobAt;
    private static boolean useBob;
    public static void bobStart(org.joml.Matrix4f m) { bob0 = new org.joml.Matrix4f(m); }
    public static void bobEnd(org.joml.Matrix4f m) {
        if (bob0 == null) return;
        try { bob = new org.joml.Matrix4f(bob0).invert().mul(m); bobAt = System.nanoTime(); } catch (Throwable t) { bob = null; }
    }

    /** Proyecta un punto del mundo; devuelve {x, y, profundidad} o null si queda detras de la camara. */
    private static double[] proj(double x, double y, double z) {
        double dx = x - ex, dy = y - ey, dz = z - ez;
        double d = dx * fx + dy * fy + dz * fz;
        double X = dx * rx + dz * rz, Y = dx * ux + dy * uy + dz * uz;
        if (useBob) {
            org.joml.Vector4f v = bob.transform(new org.joml.Vector4f((float) X, (float) Y, (float) -d, 1f));
            X = v.x; Y = v.y; d = -v.z;
        }
        if (d < 0.05) return null;
        return new double[]{W / 2.0 + (X / d) / th * (W / 2.0), H / 2.0 - (Y / d) / tv * (H / 2.0), d};
    }

    /** Punto del segmento a-b que queda justo delante de la camara (para no perder el haz al mirar hacia arriba). */
    private static double[] clip(double[] a, double[] b) {
        double da = a[0] * fx + a[1] * fy + a[2] * fz - (ex * fx + ey * fy + ez * fz), db = b[0] * fx + b[1] * fy + b[2] * fz - (ex * fx + ey * fy + ez * fz);
        double t = (0.1 - da) / (db - da);
        return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    /** Prepara la camara para pasar puntos del mundo a la pantalla (waypoints y hit range). */
    static boolean setupCamera(DrawContext c, MinecraftClient mc) {
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return false;
        W = c.getScaledWindowWidth(); H = c.getScaledWindowHeight();
        double fovDeg = fov > 1 ? fov : mc.options.getFov().getValue();
        tv = Math.tan(Math.toRadians(fovDeg) / 2); th = tv * W / (double) H;
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); rz = -Math.sin(yaw);
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        Vec3d eye = Compat.camPos(cam);
        ex = eye.x; ey = eye.y; ez = eye.z;
        useBob = bob != null && System.nanoTime() - bobAt < 250_000_000L;
        return true;
    }

    /** {x, y, profundidad} en pantalla, o null si queda detras de la camara. */
    static double[] project(double x, double y, double z) { return proj(x, y, z); }
    /** Posicion de la camara (la que dejo setupCamera). */
    static double[] cam() { return new double[]{ex, ey, ez}; }

    /** Dibuja las marcas: un haz de luz como el de un beacon (del color del waypoint) anclado al bloque, el contorno del bloque y el nombre. Todo se proyecta con la camara real, asi no se mueve al acercarte. */
    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || !Module.WAYPOINTS.on() || !Module.WAYPOINTS.flag("world")) return;
        if (!setupCamera(c, mc)) return;
        String dim = dimension(mc);
        int top = 320; // altura fija: getTopY() cambia entre versiones
        for (Config.Waypoint w : Config.data.waypoints) {
            if (!w.enabled || !w.dim.equals(dim)) continue;
            double cx = w.x + 0.5, cz = w.z + 0.5;
            double dist = Math.sqrt((cx - ex) * (cx - ex) + (w.y + 0.5 - ey) * (w.y + 0.5 - ey) + (cz - ez) * (cz - ez));
            int col = Config.pick(w.color);
            double[] base = proj(cx, w.y, cz), head = proj(cx, w.y + 1.0, cz);
            // ---- haz tipo beacon: dos capas (exterior suave, nucleo claro) que suben hasta el cielo ----
            if (w.beam && Module.WAYPOINTS.flag("beamon")) {
                double[] a = base, b = null;
                double[] wa = new double[]{cx, w.y, cz};
                if (a == null) { double[] k = clip(wa, new double[]{cx, top + 64, cz}); a = proj(k[0], k[1], k[2]); }
                for (int hgt : new int[]{Math.max(8, top + 64 - w.y), 160, 80, 40, 20, 10}) {
                    double[] t = proj(cx, w.y + hgt, cz);
                    if (t == null && a != null) { double[] k = clip(new double[]{cx, w.y + hgt, cz}, wa); t = proj(k[0], k[1], k[2]); }
                    if (t != null && Math.abs(t[0]) < 4000 && Math.abs(t[1]) < 4000) { b = t; break; }
                }
                if (a != null && b != null) {
                    double dd = Math.max(0.5, a[2]);
                    int wOut = (int) Math.max(2, Math.min(40, 0.55 / dd * (H / 2.0) / tv));
                    int wIn = (int) Math.max(1, Math.min(18, 0.25 / dd * (H / 2.0) / tv));
                    int w2 = Math.max(1, wOut * 2 / 3);
                    Draw.line(c, (int) a[0] - wOut / 2, (int) a[1], (int) b[0] - wOut / 2, (int) b[1], wOut, Draw.alpha(col, (int) (Module.WAYPOINTS.num("beama") * 0.57)));
                    Draw.line(c, (int) a[0] - w2 / 2, (int) a[1], (int) b[0] - w2 / 2, (int) b[1], w2, Draw.alpha(col, (int) (Module.WAYPOINTS.num("beama") * 0.8)));
                    Draw.line(c, (int) a[0] - wIn / 2, (int) a[1], (int) b[0] - wIn / 2, (int) b[1], wIn, Draw.alpha(0xFFFFFF, (int) (Module.WAYPOINTS.num("beama") * 1.5)));
                }
            }
            // ---- contorno del bloque donde lo marcaste ----
            int[][] pt = new int[8][];
            int ok = 0;
            double[] xs = {w.x, w.x + 1.0}, ys = {w.y, w.y + 1.0}, zs = {w.z, w.z + 1.0};
            for (int i = 0; i < 8; i++) {
                double[] p = proj(xs[i & 1], ys[(i >> 1) & 1], zs[(i >> 2) & 1]);
                if (p != null) { pt[i] = new int[]{(int) p[0], (int) p[1]}; ok++; }
            }
            if (ok == 8 && Module.WAYPOINTS.flag("boxon")) {
                int[][] ed = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
                for (int[] e : ed) Draw.line(c, pt[e[0]][0], pt[e[0]][1], pt[e[1]][0], pt[e[1]][1], 1, Draw.alpha(col, 0xE0));
            }
            // ---- nombre y distancia, pegados encima del bloque ----
            if (head == null) continue;
            int sx = (int) head[0], sy = (int) head[1];
            if (sx < -60 || sx > W + 60 || sy < -60 || sy > H + 60) continue;
            String label = w.name + (w.showDist ? " [" + (int) dist + "m]" : "");
            int tw = Draw.width(label);
            int ly = Math.max(2, Math.min(H - 14, sy - 16));
            int lx = Math.max(tw / 2 + 5, Math.min(W - tw / 2 - 5, sx));
            c.fill(lx - tw / 2 - 4, ly, lx + tw / 2 + 4, ly + 12, 0xB0000000);
            Draw.border(c, lx - tw / 2 - 4, ly, tw + 8, 12, col);
            Draw.text(c, label, lx - tw / 2, ly + 2, -1);
        }
    }
}
