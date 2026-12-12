package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/** Hit Range: un circulo en el suelo alrededor de cada jugador del tamano del alcance de golpe (3 bloques).
 *  Verde = estas fuera de su alcance (y el del tuyo); rojo = ya estan a distancia de golpe. */
public class HitRange {
    private static final double REACH = 3.0, RANGE = 20.0; // solo para PvP: mas lejos no se dibuja
    private static final int SEG = 40, MAXP = 8;
    private static final double[] COS = new double[SEG + 1], SIN = new double[SEG + 1];
    static { for (int i = 0; i <= SEG; i++) { COS[i] = Math.cos(i * Math.PI * 2 / SEG); SIN[i] = Math.sin(i * Math.PI * 2 / SEG); } }
    private static final double[][] PTS = new double[SEG + 1][];
    /** Que puntos del circulo se ven (no tapados por bloques), por jugador; se recalcula cada 100 ms. */
    private static final java.util.HashMap<Integer, Object[]> SEEN = new java.util.HashMap<>();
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
        int shown = 0;
        if (Module.HITRANGE.flag("self")) { Vec3 me = mc.player.getPosition(pt); circle(c, mc, mc.player.getId(), me.x, me.y + 0.02, me.z, REACH, 0xFF5AB4FF); }
        for (Player p : mc.level.players()) {
            if (p == mc.player || p.isInvisible() || !p.isAlive() || p.isSpectator()) continue;
            if (mc.player.distanceToSqr(p) > RANGE * RANGE || ++shown > MAXP) continue;
            AABB b = p.getBoundingBox();
            double dx = Math.max(Math.max(b.minX - eye.x, 0), eye.x - b.maxX), dy = Math.max(Math.max(b.minY - eye.y, 0), eye.y - b.maxY), dz = Math.max(Math.max(b.minZ - eye.z, 0), eye.z - b.maxZ);
            boolean in = Math.sqrt(dx * dx + dy * dy + dz * dz) <= REACH;
            Vec3 pos = p.getPosition(pt);
            circle(c, mc, p.getId(), pos.x, pos.y + 0.02, pos.z, REACH, in ? 0xFFFF3B3B : 0xFF3BE070);
        }
    }

    /** Circulo proyectado a la pantalla. Barato: 40 tramos, sin sombra, y se salta lo que queda detras o pegado a la camara
     *  (eso era lo que hacia lineas de miles de pixeles y tiraba los FPS). */
    private static void circle(GuiGraphicsExtractor c, Minecraft mc, int id, double x, double y, double z, double r, int col) {
        // De lado (camara casi a la altura del suelo del jugador) el circulo se vuelve una raya: se desvanece y desaparece.
        double[] cm = Waypoints.cam();
        double hd = Math.hypot(cm[0] - x, cm[2] - z), elev = Math.toDegrees(Math.atan2(cm[1] - y, Math.max(0.01, hd - r * 0.5)));
        // Si esta mas arriba que tu (lo ves de lado o desde abajo), solo se dibuja de cerca: maximo 5 bloques
        boolean above = elev < 8;
        if (above && hd > 5.0) return;
        int alpha = above ? 255 : (int) (255 * Math.min(1.0, (elev - 8) / 14.0));
        col = (alpha << 24) | (col & 0xFFFFFF);
        // Paredes: un rayo de la camara a cada punto; lo que tapa un bloque no se dibuja
        long now = System.currentTimeMillis();
        Object[] sv = SEEN.get(id);
        if (sv == null || now - (Long) sv[0] > 100) {
            boolean[] ok = new boolean[SEG + 1];
            Vec3 from = new Vec3(cm[0], cm[1], cm[2]);
            for (int i = 0; i <= SEG; i++) {
                double px = x + COS[i] * r, py = y + 0.15, pz = z + SIN[i] * r;
                if (cm[1] < y) { ok[i] = true; continue; }
                try { ok[i] = mc.level.clip(new ClipContext(from, new Vec3(px, py, pz), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS; } catch (Throwable t) { ok[i] = true; }
            }
            sv = new Object[]{now, ok};
            if (SEEN.size() > 64) SEEN.clear();
            SEEN.put(id, sv);
        }
        boolean[] ok = (boolean[]) sv[1];
        int vis = 0;
        for (int i = 0; i <= SEG; i++) { double[] q = Waypoints.project(x + COS[i] * r, y, z + SIN[i] * r); PTS[i] = q != null && q[2] > 0.3 && ok[i] ? q : null; if (PTS[i] != null) vis++; }
        if (vis < 2) return;
        int W = c.guiWidth(), H = c.guiHeight();
        for (int i = 1; i <= SEG; i++) {
            double[] a = PTS[i - 1], b = PTS[i];
            if (a == null || b == null) continue;
            double dx = b[0] - a[0], dy = b[1] - a[1];
            if (dx * dx + dy * dy > 160 * 160) continue; // tramo enorme (muy cerca de la camara): no se dibuja
            if (Math.max(a[0], b[0]) < -2 || Math.min(a[0], b[0]) > W + 2 || Math.max(a[1], b[1]) < -2 || Math.min(a[1], b[1]) > H + 2) continue;
            Draw.line(c, (int) a[0], (int) a[1], (int) b[0], (int) b[1], 2, col);
        }
    }
}
