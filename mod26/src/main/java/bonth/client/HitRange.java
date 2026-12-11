package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Hit Range: un circulo en el suelo alrededor de cada jugador del tamano del alcance de golpe (3 bloques).
 *  Verde = estas fuera de su alcance (y el del tuyo); rojo = ya estan a distancia de golpe. */
public class HitRange {
    private static final double REACH = 3.0;
    private static int lastAge = -1;
    private static long tickAt;

    public static void render(GuiGraphicsExtractor c) {
        Minecraft mc = Minecraft.getInstance();
        if (!Module.HITRANGE.on() || mc.player == null || mc.level == null || !Waypoints.setupCamera(c, mc)) return;
        // fraccion del tick actual (para que el circulo siga al jugador suave y no a saltos)
        int age = mc.player.tickCount;
        long now = System.nanoTime();
        if (age != lastAge) { lastAge = age; tickAt = now; }
        float pt = (float) Math.min(1.0, (now - tickAt) / 50_000_000.0);
        Vec3 eye = mc.player.getEyePosition(pt);
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.isInvisible() || !p.isAlive() || p.isSpectator()) continue;
            if (mc.player.distanceTo(p) > 32) continue;
            AABB b = p.getBoundingBox();
            double dx = Math.max(Math.max(b.minX - eye.x, 0), eye.x - b.maxX), dy = Math.max(Math.max(b.minY - eye.y, 0), eye.y - b.maxY), dz = Math.max(Math.max(b.minZ - eye.z, 0), eye.z - b.maxZ);
            boolean in = Math.sqrt(dx * dx + dy * dy + dz * dz) <= REACH;
            Vec3 pos = p.getPosition(pt);
            circle(c, pos.x, pos.y + 0.02, pos.z, REACH, in ? 0xFFFF3B3B : 0xFF3BE070);
        }
    }

    private static void circle(GuiGraphicsExtractor c, double x, double y, double z, double r, int col) {
        int n = 64; double[] prev = null;
        for (int i = 0; i <= n; i++) {
            double a = i * Math.PI * 2 / n;
            double[] q = Waypoints.project(x + Math.cos(a) * r, y, z + Math.sin(a) * r);
            if (q != null && prev != null && Math.abs(q[0]) < 4000 && Math.abs(q[1]) < 4000 && Math.abs(prev[0]) < 4000 && Math.abs(prev[1]) < 4000) {
                Draw.line(c, (int) prev[0], (int) prev[1], (int) q[0], (int) q[1], 2, Draw.alpha(0, 0x70));
                Draw.line(c, (int) prev[0], (int) prev[1] - 1, (int) q[0], (int) q[1] - 1, 1, col);
            }
            prev = q;
        }
    }
}
