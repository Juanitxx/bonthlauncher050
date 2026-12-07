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

    /** Dibuja las marcas de los waypoints de esta dimension: nombre, distancia, un cuadro sobre el bloque y un haz de luz. */
    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || !Module.WAYPOINTS.on() || !Module.WAYPOINTS.flag("world")) return;
        Camera cam = mc.gameRenderer.getCamera();
        if (cam == null) return;
        String dim = dimension(mc);
        int W = c.getScaledWindowWidth(), H = c.getScaledWindowHeight();
        double fov = Math.toRadians(mc.options.getFov().getValue());
        double tv = Math.tan(fov / 2), th = tv * W / (double) H;
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        // Direccion de la camara (Minecraft: yaw 0 mira a +Z, pitch positivo mira abajo).
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        Vec3d eye = mc.player.getEyePos();
        for (Config.Waypoint w : Config.data.waypoints) {
            if (!w.enabled || !w.dim.equals(dim)) continue;
            double dx = w.x + 0.5 - eye.x, dy = w.y + 0.5 - eye.y, dz = w.z + 0.5 - eye.z;
            double z = dx * fx + dy * fy + dz * fz;
            if (z < 0.5) continue;
            double x = dx * rx + dz * rz, y = dx * ux + dy * uy + dz * uz;
            int sx = (int) (W / 2.0 + (x / z) / th * (W / 2.0)), sy = (int) (H / 2.0 - (y / z) / tv * (H / 2.0));
            if (sx < -40 || sx > W + 40 || sy < -40 || sy > H + 40) continue;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int col = Config.COLORS[Math.floorMod(w.color, Config.COLORS.length)];
            int s = (int) Math.max(5, Math.min(14, 90 / Math.max(1, dist * 0.25 + 3)));
            if (w.beam) { c.fill(sx - 1, 0, sx + 1, sy - s, Draw.alpha(col, 0x70)); }
            // cuadro sobre el bloque
            c.fill(sx - s, sy - s, sx + s, sy + s, Draw.alpha(col, 0x55));
            Draw.border(c, sx - s, sy - s, s * 2, s * 2, col);
            String label = w.name + (w.showDist ? " [" + (int) dist + "m]" : "");
            int tw = Draw.width(label);
            int ly = Math.max(2, sy - s - 16);
            c.fill(sx - tw / 2 - 4, ly, sx + tw / 2 + 4, ly + 12, 0xB0000000);
            Draw.border(c, sx - tw / 2 - 4, ly, tw + 8, 12, col);
            Draw.text(c, label, sx - tw / 2, ly + 2, -1);
        }
    }
}
