package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.shape.VoxelShape;

/** Mods de PvP: FOV Changer, nametag propio, particulas, hit sound, Auto GG, TPS, TNT Timer y Block Overlay. */
public final class Pvp {
    private Pvp() {}

    // ---------- FOV Changer (como el de Lunar) ----------
    /** Cambia el FOV que calcula el juego: un FOV fijo propio y/o sin los cambios al correr, volar o con efectos. */
    public static double fov(double v) {
        if (!Module.FOVMOD.on()) return v;
        MinecraftClient mc = MinecraftClient.getInstance();
        double game;
        try { game = mc.options.getFov().getValue(); } catch (Throwable t) { game = 70; }
        double base = Module.FOVMOD.flag("custom") ? Module.FOVMOD.num("fov") : game, add = 0;
        try {
            if (mc.player != null) {
                if (mc.player.getAbilities().flying) add += Module.FOVMOD.num("fly");
                else if (mc.player.isSprinting()) add += Module.FOVMOD.num("sprint");
                int sp = 0;
                for (net.minecraft.entity.effect.StatusEffectInstance e : mc.player.getStatusEffects())
                    if ("effect.minecraft.speed".equals(e.getTranslationKey())) sp = e.getAmplifier() + 1;
                if (sp == 1) add += Module.FOVMOD.num("speed1"); else if (sp >= 2) add += Module.FOVMOD.num("speed2");
            }
        } catch (Throwable t) { }
        return base * (1 + add / 100.0);
    }

    // ---------- Nametag propio ----------
    /** Tu nombre sobre tu cabeza en tercera persona. */
    public static boolean ownTag(Entity e) {
        if (!Module.OWNTAG.on()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        return e != null && e == mc.player && !e.isInvisible() && !mc.options.getPerspective().isFirstPerson() && !serverTag;
    }

    /** true si el servidor ya pone un nombre sobre tu cabeza (armor stand o text display con nombre encima de ti): entonces el nuestro no sale. */
    private static boolean serverTag;
    private static int tagTick;
    private static void checkServerTag(MinecraftClient mc) {
        if (++tagTick % 10 != 0) return;
        boolean found = false;
        if (Module.OWNTAG.on() && mc.world != null) {
            Entity me = mc.player;
            for (Entity e : mc.world.getEntities()) {
                if (e == me) continue;
                boolean text = e.getType() == net.minecraft.entity.EntityType.TEXT_DISPLAY
                        || ((e.getType() == net.minecraft.entity.EntityType.ARMOR_STAND || !(e instanceof LivingEntity)) && e.hasCustomName() && e.isCustomNameVisible());
                if (!text) continue;
                double dx = e.getX() - me.getX(), dz = e.getZ() - me.getZ(), dy = e.getY() - me.getY();
                if (dx * dx + dz * dz < 1.0 && dy > 0.3 && dy < 3.5) { found = true; break; }
            }
        }
        serverTag = found;
    }

    /** Texto del nametag propio: el nombre del tab (asi sale tu rango del servidor) o null si el tab no trae uno. */
    public static net.minecraft.text.Text ownTagText(MinecraftClient mc) {
        try {
            if (mc.player == null || mc.getNetworkHandler() == null) return null;
            var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return entry == null ? null : entry.getDisplayName();
        } catch (Throwable t) { return null; }
    }

    // ---------- Particulas y Hit Sound (al golpear) ----------
    public static void onAttack(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !(target instanceof LivingEntity)) return;
        try {
            if (Module.PARTICLES.on()) {
                int n = (int) Module.PARTICLES.num("mult");
                if (!Module.PARTICLES.flag("tint")) {
                    for (int i = 0; i < n; i++) {
                        if (Module.PARTICLES.flag("sharp")) mc.particleManager.addEmitter(target, ParticleTypes.ENCHANTED_HIT);
                        if (Module.PARTICLES.flag("crit")) mc.particleManager.addEmitter(target, ParticleTypes.CRIT);
                    }
                } else {
                    // Con color: se sueltan a mano (igual que el golpe de Minecraft) y se pintan
                    int rgb = Config.pick(Module.PARTICLES.num("color"));
                    net.minecraft.util.math.Box bb = target.getBoundingBox();
                    java.util.Random r = new java.util.Random();
                    for (int i = 0; i < n * 12; i++) {
                        double x = bb.minX + r.nextDouble() * (bb.maxX - bb.minX), y = bb.minY + r.nextDouble() * (bb.maxY - bb.minY), z = bb.minZ + r.nextDouble() * (bb.maxZ - bb.minZ);
                        double vx = (r.nextDouble() - 0.5) * 0.8, vy = r.nextDouble() * 0.4, vz = (r.nextDouble() - 0.5) * 0.8;
                        if (Module.PARTICLES.flag("sharp")) tint(mc.particleManager.addParticle(ParticleTypes.ENCHANTED_HIT, x, y, z, vx, vy, vz), rgb);
                        if (Module.PARTICLES.flag("crit")) tint(mc.particleManager.addParticle(ParticleTypes.CRIT, x, y, z, vx, vy, vz), rgb);
                    }
                }
            }
        } catch (Throwable t) { }
        try {
            if (Module.HITSOUND.on()) {
                int k = (int) Module.HITSOUND.num("sound");
                SoundEvent s = k == 1 ? SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP : k == 2 ? SoundEvents.ENTITY_PLAYER_ATTACK_CRIT : SoundEvents.ENTITY_ARROW_HIT_PLAYER;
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

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) { lastTimePkt = 0; tps = 20; ggAt = 0; return; }
        checkServerTag(mc);
        if (ggAt > 0 && System.currentTimeMillis() >= ggAt) {
            ggAt = 0; lastGg = System.currentTimeMillis();
            try { mc.player.networkHandler.sendChatMessage(GG[Math.floorMod((int) Module.AUTOGG.num("msg"), GG.length)]); } catch (Throwable t) { }
        }
    }

    // ---------- TNT Timer y Block Overlay (dibujados sobre la pantalla con la camara real) ----------
    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        boolean tnt = Module.TNTTIMER.on(), block = Module.BLOCKOVERLAY.on();
        if ((!tnt && !block) || !Waypoints.setupCamera(c, mc)) return;
        if (tnt) for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof TntEntity t) || mc.player.squaredDistanceTo(e) > 64 * 64) continue;
            double[] p = Waypoints.project(e.getX(), e.getY() + e.getHeight() + 0.5, e.getZ());
            if (p == null || p[2] <= 0.05) continue;
            int fuse = t.getFuse();
            String s = String.format(java.util.Locale.ROOT, "%.1f", fuse / 20.0);
            int col = fuse > 40 ? 0xFF3BE070 : fuse > 20 ? 0xFFFFD23F : 0xFFFF3B3B;
            int w = Draw.width(s);
            c.fill((int) p[0] - w / 2 - 3, (int) p[1] - 2, (int) p[0] + w / 2 + 3, (int) p[1] + 10, 0x90000000);
            Draw.textShadow(c, s, (int) p[0] - w / 2, (int) p[1], col);
        }
        if (block && mc.crosshairTarget instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bh.getBlockPos();
            VoxelShape sh = mc.world.getBlockState(pos).getOutlineShape(mc.world, pos);
            if (sh.isEmpty()) return;
            Box b = sh.getBoundingBox().offset(pos).expand(0.002);
            int col = Config.pick(Module.BLOCKOVERLAY.num("color"));
            if (Module.BLOCKOVERLAY.flag("fill")) fillBox(c, b, Draw.alpha(col, (int) (255 * Module.BLOCKOVERLAY.num("alpha") / 100.0)));
            int th = (int) Module.BLOCKOVERLAY.num("width");
            edges(c, b, col | 0xFF000000, th);
        }
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final double[][] NORM = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static double[][] corners(Box b) {
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) p[i] = new double[]{(i & 4) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 1) == 0 ? b.minZ : b.maxZ};
        return p;
    }
    /** Solo las aristas que se ven: las de las caras que miran a la camara (las de atras no se dibujan). */
    private static void edges(DrawContext c, Box b, int col, int th) {
        double[][] p = corners(b);
        boolean[] vis = visibleFaces(b);
        java.util.Set<Integer> done = new java.util.HashSet<>();
        for (int f = 0; f < 6; f++) {
            if (!vis[f]) continue;
            for (int k = 0; k < 4; k++) {
                int i0 = FACES[f][k], i1 = FACES[f][(k + 1) % 4];
                if (!done.add(Math.min(i0, i1) * 8 + Math.max(i0, i1))) continue;
                double[] a = Waypoints.project(p[i0][0], p[i0][1], p[i0][2]), z = Waypoints.project(p[i1][0], p[i1][1], p[i1][2]);
                if (a == null || z == null || a[2] <= 0.05 || z[2] <= 0.05) continue;
                Draw.line(c, (int) a[0], (int) a[1], (int) z[0], (int) z[1], th, col);
            }
        }
    }
    private static boolean[] visibleFaces(Box b) {
        double[] cam = Waypoints.cam();
        double cx = (b.minX + b.maxX) / 2, cy = (b.minY + b.maxY) / 2, cz = (b.minZ + b.maxZ) / 2;
        boolean[] v = new boolean[6];
        for (int f = 0; f < 6; f++) {
            double fx = cx + NORM[f][0] * (b.maxX - b.minX) / 2, fy = cy + NORM[f][1] * (b.maxY - b.minY) / 2, fz = cz + NORM[f][2] * (b.maxZ - b.minZ) / 2;
            v[f] = (cam[0] - fx) * NORM[f][0] + (cam[1] - fy) * NORM[f][1] + (cam[2] - fz) * NORM[f][2] > 0;
        }
        return v;
    }
    /** Relleno: solo las caras que miran a la camara, pintadas fila por fila. */
    private static void fillBox(DrawContext c, Box b, int col) {
        double[][] p = corners(b);
        boolean[] vis = visibleFaces(b);
        for (int f = 0; f < 6; f++) {
            if (!vis[f]) continue;
            double[][] q = new double[4][];
            boolean ok = true;
            for (int i = 0; i < 4; i++) { double[] v = p[FACES[f][i]]; q[i] = Waypoints.project(v[0], v[1], v[2]); if (q[i] == null || q[i][2] <= 0.05) ok = false; }
            if (ok) poly(c, q, col);
        }
    }
    private static void poly(DrawContext c, double[][] q, int col) {
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] v : q) { minY = Math.min(minY, v[1]); maxY = Math.max(maxY, v[1]); }
        int H = c.getScaledWindowHeight();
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

    /** Pone color a una particula. El metodo cambia de clase segun la version, asi que se busca por su forma: void (float, float, float). */
    private static final java.util.Map<Class<?>, java.lang.reflect.Method> TINT = new java.util.HashMap<>();
    private static void tint(Object pt, int rgb) {
        if (pt == null) return;
        try {
            java.lang.reflect.Method m = TINT.computeIfAbsent(pt.getClass(), k -> {
                java.lang.reflect.Method best = null;
                for (Class<?> c = k; c != null && best == null; c = c.getSuperclass())
                    for (java.lang.reflect.Method x : c.getDeclaredMethods()) {
                        Class<?>[] p = x.getParameterTypes();
                        if (x.getReturnType() == void.class && p.length == 3 && p[0] == float.class && p[1] == float.class && p[2] == float.class && !java.lang.reflect.Modifier.isStatic(x.getModifiers())) {
                            if (best == null || x.getName().equals("setColor")) best = x;
                        }
                    }
                if (best != null) best.setAccessible(true);
                return best;
            });
            if (m != null) m.invoke(pt, (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        } catch (Throwable t) { }
    }
}
