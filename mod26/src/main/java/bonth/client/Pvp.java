package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mods de PvP: FOV Changer, nametag propio, particulas, hit sound, Auto GG, TPS, TNT Timer y Block Overlay. */
public final class Pvp {
    private Pvp() {}

    // ---------- FOV Changer (como el de Lunar) ----------
    /** Cambia el FOV que calcula el juego: un FOV fijo propio y/o sin los cambios al correr, volar o con efectos. */
    public static double fov(double v) {
        if (!Module.FOVMOD.on()) return v;
        Minecraft mc = Minecraft.getInstance();
        double game;
        try { game = mc.options.fov().get(); } catch (Throwable t) { game = 70; }
        double base = Module.FOVMOD.flag("custom") ? Module.FOVMOD.num("fov") : game;
        if (Module.FOVMOD.flag("static")) return base;
        return game > 1 ? v * base / game : v;
    }

    // ---------- Nametag propio ----------
    /** Tu nombre sobre tu cabeza en tercera persona. */
    public static boolean ownTag(Entity e) {
        if (!Module.OWNTAG.on()) return false;
        Minecraft mc = Minecraft.getInstance();
        return e != null && e == mc.player && !e.isInvisible() && !"FIRST_PERSON".equals(String.valueOf(R26.call(mc.options, "getCameraType")));
    }

    // ---------- Particulas y Hit Sound (al golpear) ----------
    public static void onAttack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(target instanceof LivingEntity)) return;
        try {
            if (Module.PARTICLES.on()) {
                int n = (int) Module.PARTICLES.num("mult");
                for (int i = 0; i < n; i++) {
                    if (Module.PARTICLES.flag("sharp")) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
                    if (Module.PARTICLES.flag("crit")) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
                }
            }
        } catch (Throwable t) { }
        try {
            if (Module.HITSOUND.on()) {
                int k = (int) Module.HITSOUND.num("sound");
                SoundEvent s = k == 1 ? SoundEvents.EXPERIENCE_ORB_PICKUP : k == 2 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.ARROW_HIT_PLAYER;
                mc.player.playSound(s, (float) (Module.HITSOUND.num("vol") / 100.0), 1f);
            }
        } catch (Throwable t) { }
    }

    // ---------- Auto GG ----------
    private static final String[] END = {"WINNER!", "1st Killer -", "1st Place -", "Winner: ", "Winning Team", "Reward Summary", "Top Survivors", "VICTORY!", "You won", "#1 Victory"};
    private static long ggAt, lastGg;
    public static void onChat(String msg) {
        if (msg == null || !Module.AUTOGG.on()) return;
        for (String k : END) if (msg.contains(k)) {
            long now = System.currentTimeMillis();
            if (now - lastGg > 15000 && ggAt == 0) ggAt = now + (long) (Module.AUTOGG.num("delay") * 1000);
            return;
        }
    }
    private static final String[] GG = {"gg", "GG", "gg wp", "good game"};

    // ---------- TPS (con el paquete de la hora del mundo, que el servidor manda cada 20 ticks) ----------
    private static long lastTimePkt;
    private static double tps = 20;
    public static void onTimePacket() {
        long now = System.currentTimeMillis();
        if (lastTimePkt > 0) {
            long dt = now - lastTimePkt;
            if (dt > 100 && dt < 10000) tps = tps * 0.6 + Math.min(20.0, 20000.0 / dt) * 0.4;
        }
        lastTimePkt = now;
    }
    public static String tpsText() { return String.format(java.util.Locale.ROOT, "%.1f TPS", tps); }

    public static void tick(Minecraft mc) {
        if (mc.player == null) { lastTimePkt = 0; tps = 20; ggAt = 0; return; }
        if (ggAt > 0 && System.currentTimeMillis() >= ggAt) {
            ggAt = 0; lastGg = System.currentTimeMillis();
            try { mc.player.connection.sendChat(GG[Math.floorMod((int) Module.AUTOGG.num("msg"), GG.length)]); } catch (Throwable t) { }
        }
    }

    // ---------- TNT Timer y Block Overlay (dibujados sobre la pantalla con la camara real) ----------
    public static void render(GuiGraphicsExtractor c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        boolean tnt = Module.TNTTIMER.on(), block = Module.BLOCKOVERLAY.on();
        if ((!tnt && !block) || !Waypoints.setupCamera(c, mc)) return;
        if (tnt) for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof PrimedTnt t) || mc.player.distanceToSqr(e) > 64 * 64) continue;
            double[] p = Waypoints.project(e.getX(), e.getY() + e.getBbHeight() + 0.5, e.getZ());
            if (p == null || p[2] <= 0.05) continue;
            int fuse = t.getFuse();
            String s = String.format(java.util.Locale.ROOT, "%.1f", fuse / 20.0);
            int col = fuse > 40 ? 0xFF3BE070 : fuse > 20 ? 0xFFFFD23F : 0xFFFF3B3B;
            int w = Draw.width(s);
            c.fill((int) p[0] - w / 2 - 3, (int) p[1] - 2, (int) p[0] + w / 2 + 3, (int) p[1] + 10, 0x90000000);
            Draw.textShadow(c, s, (int) p[0] - w / 2, (int) p[1], col);
        }
        if (block && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bh.getBlockPos();
            VoxelShape sh = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (sh.isEmpty()) return;
            AABB b = sh.bounds().move(pos).inflate(0.002);
            int col = Config.COLORS[Math.floorMod((int) Module.BLOCKOVERLAY.num("color"), Config.COLORS.length)];
            if (Module.BLOCKOVERLAY.flag("fill")) fillBox(c, b, Draw.alpha(col, (int) (255 * Module.BLOCKOVERLAY.num("alpha") / 100.0)));
            int th = (int) Module.BLOCKOVERLAY.num("width");
            edges(c, b, col | 0xFF000000, th);
        }
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final double[][] NORM = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static double[][] corners(AABB b) {
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) p[i] = new double[]{(i & 4) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 1) == 0 ? b.minZ : b.maxZ};
        return p;
    }
    private static void edges(GuiGraphicsExtractor c, AABB b, int col, int th) {
        double[][] p = corners(b);
        int[][] E = {{0, 1}, {0, 2}, {0, 4}, {1, 3}, {1, 5}, {2, 3}, {2, 6}, {3, 7}, {4, 5}, {4, 6}, {5, 7}, {6, 7}};
        for (int[] e : E) {
            double[] a = Waypoints.project(p[e[0]][0], p[e[0]][1], p[e[0]][2]), z = Waypoints.project(p[e[1]][0], p[e[1]][1], p[e[1]][2]);
            if (a == null || z == null || a[2] <= 0.05 || z[2] <= 0.05) continue;
            Draw.line(c, (int) a[0], (int) a[1], (int) z[0], (int) z[1], th, col);
        }
    }
    /** Relleno: solo las caras que miran a la camara, pintadas fila por fila. */
    private static void fillBox(GuiGraphicsExtractor c, AABB b, int col) {
        double[][] p = corners(b);
        double[] cam = Waypoints.cam();
        double cx = (b.minX + b.maxX) / 2, cy = (b.minY + b.maxY) / 2, cz = (b.minZ + b.maxZ) / 2;
        for (int f = 0; f < 6; f++) {
            double fx = cx + NORM[f][0] * (b.maxX - b.minX) / 2, fy = cy + NORM[f][1] * (b.maxY - b.minY) / 2, fz = cz + NORM[f][2] * (b.maxZ - b.minZ) / 2;
            if ((cam[0] - fx) * NORM[f][0] + (cam[1] - fy) * NORM[f][1] + (cam[2] - fz) * NORM[f][2] <= 0) continue;
            double[][] q = new double[4][];
            boolean ok = true;
            for (int i = 0; i < 4; i++) { double[] v = p[FACES[f][i]]; q[i] = Waypoints.project(v[0], v[1], v[2]); if (q[i] == null || q[i][2] <= 0.05) ok = false; }
            if (ok) poly(c, q, col);
        }
    }
    private static void poly(GuiGraphicsExtractor c, double[][] q, int col) {
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] v : q) { minY = Math.min(minY, v[1]); maxY = Math.max(maxY, v[1]); }
        int H = c.guiHeight();
        int y0 = (int) Math.max(0, Math.ceil(minY)), y1 = (int) Math.min(H, Math.floor(maxY));
        if (y1 - y0 > 2000) return;
        for (int y = y0; y <= y1; y++) {
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                double[] a = q[i], z = q[(i + 1) % 4];
                if ((a[1] <= y && z[1] > y) || (z[1] <= y && a[1] > y)) {
                    double x = a[0] + (y - a[1]) * (z[0] - a[0]) / (z[1] - a[1]);
                    lo = Math.min(lo, x); hi = Math.max(hi, x);
                }
            }
            if (hi > lo) c.fill((int) lo, y, (int) Math.ceil(hi), y + 1, col);
        }
    }
}
