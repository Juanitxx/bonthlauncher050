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
        boolean fly = false, sprint = false; int sp = 0;
        try {
            if (mc.player != null) {
                fly = mc.player.getAbilities().flying; sprint = mc.player.isSprinting();
                for (net.minecraft.world.effect.MobEffectInstance e : mc.player.getActiveEffects())
                    if ("effect.minecraft.speed".equals(e.getDescriptionId())) sp = e.getAmplifier() + 1;
            }
        } catch (Throwable t) { }
        return smooth(target(fly, sprint, sp));
    }

    /** FOV exacto que elegiste para lo que estas haciendo: volando > Speed > corriendo > normal. */
    static double target(boolean fly, boolean sprint, int speed) {
        if (fly) return Module.FOVMOD.num("ffly");
        if (speed >= 2) return Module.FOVMOD.num("fspeed2");
        if (speed == 1) return Module.FOVMOD.num("fspeed1");
        if (sprint) return Module.FOVMOD.num("fsprint");
        return Module.FOVMOD.num("fov");
    }
    private static double fovNow = -1;
    private static long fovAt;
    /** Pasa de un FOV a otro poco a poco (como hace Minecraft), sin saltos. */
    private static double smooth(double want) {
        long now = System.nanoTime();
        if (fovNow < 0) fovNow = want;
        double dt = Math.min(0.1, (now - fovAt) / 1e9);
        fovAt = now;
        fovNow += (want - fovNow) * Math.min(1, dt * 12);
        return fovNow;
    }

    // ---------- Botones de las opciones de los mods ----------
    public static void action(Module m, String key) {
        Minecraft mc = Minecraft.getInstance();
        if (m == Module.CHAT && key.equals("clear")) {
            Object gui = R26.field(mc, "gui");
            Object chat = R26.call(gui, "getChat");
            if (chat == null) chat = R26.field(gui, "chat");
            if (chat != null) R26.invoke(chat, "clearMessages", true);
        }
    }

    // ---------- Chat infinito ----------
    public static int chatLimit(int max) { return Module.CHAT.on() && Module.CHAT.flag("infinite") ? 100000 : max; }

    // ---------- Animaciones 1.7 ----------
    public static boolean oldAnim() { return Module.ANIM17.on() && Module.ANIM17.flag("nocool"); }
    /** Golpear mientras usas un item (comer, arco, escudo): la mano se mueve como en 1.7. Solo se ve en tu pantalla. */
    private static void blockhit(Minecraft mc) {
        if (!Module.ANIM17.on() || !Module.ANIM17.flag("blockhit") || Bonth26.screen(mc) != null) return;
        if (!mc.player.isUsingItem() || !R26.down(R26.field(mc.options, "keyAttack"))) return;
        // los campos del brazo no son publicos en 26.x: se cambian por reflexion (si no existen, no pasa nada)
        Object sw = getF(mc.player, "swinging"), st = getF(mc.player, "swingTime");
        int time = st instanceof Integer ? (Integer) st : 0;
        if (!Boolean.TRUE.equals(sw) || time >= 3 || time < 0) {
            setF(mc.player, "swingTime", -1);
            setF(mc.player, "swinging", true);
            setF(mc.player, "swingingArm", net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    private static java.lang.reflect.Field findF(Object o, String name) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try { java.lang.reflect.Field f = c.getDeclaredField(name); f.setAccessible(true); return f; } catch (Throwable ignored) { }
        }
        return null;
    }
    private static Object getF(Object o, String name) { try { java.lang.reflect.Field f = findF(o, name); return f == null ? null : f.get(o); } catch (Throwable t) { return null; } }
    private static void setF(Object o, String name, Object v) { try { java.lang.reflect.Field f = findF(o, name); if (f != null) f.set(o, v); } catch (Throwable ignored) { } }
    /** Recalcula el tamano de la GUI (el nombre del metodo cambia entre versiones). */
    private static void resize(Minecraft mc) { if (!R26.invoke(mc, "resizeDisplay")) R26.invoke(mc, "resizeGui"); }

    // ---------- Fog Changer ----------
    public static float fogDistance(float d) {
        if (!Module.FOG.on()) return d;
        double a = Module.FOG.num("amount");
        return (float) (a <= 0.5 ? d * 32 : d * Math.min(32, 100.0 / a));
    }

    // ---------- GUI Scale ----------
    public static float hotbarScale() { return Module.GUISCALE.on() ? (float) Module.GUISCALE.num("hotbar") : 1f; }
    private static boolean invScaled;
    /** Con un inventario abierto se usa otra escala de GUI; al cerrarlo vuelve la tuya. */
    private static void invScale(Minecraft mc) {
        int want = Module.GUISCALE.on() ? (int) Module.GUISCALE.num("inv") : 0;
        boolean inv = Bonth26.screen(mc) instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
        if (inv && want > 0 && !invScaled) {
            Integer mine = mc.options.guiScale().get();
            mc.options.guiScale().set(want);
            resize(mc);
            mc.options.guiScale().set(mine);
            invScaled = true;
        } else if (invScaled && (!inv || want <= 0)) {
            invScaled = false;
            resize(mc);
        }
    }

    // ---------- Nametag propio ----------
    /** Tu nombre sobre tu cabeza en tercera persona. */
    public static boolean ownTag(Entity e) {
        if (!Module.OWNTAG.on()) return false;
        Minecraft mc = Minecraft.getInstance();
        return e != null && e == mc.player && !e.isInvisible() && !"FIRST_PERSON".equals(String.valueOf(R26.call(mc.options, "getCameraType"))) && !serverTag;
    }

    /** true si el servidor ya pone un nombre sobre tu cabeza (armor stand o text display con nombre encima de ti): entonces el nuestro no sale. */
    private static boolean serverTag;
    private static int tagTick;
    private static void checkServerTag(Minecraft mc) {
        if (++tagTick % 10 != 0) return;
        boolean found = false;
        if (Module.OWNTAG.on() && mc.level != null) {
            Entity me = mc.player;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == me) continue;
                // 26.x no esta ofuscado: se reconoce por el nombre de la clase (asi no depende de como se llamen las constantes de EntityType)
                String cn = e.getClass().getSimpleName();
                boolean text = cn.contains("TextDisplay")
                        || ((cn.contains("ArmorStand") || !(e instanceof LivingEntity)) && e.hasCustomName() && e.isCustomNameVisible());
                if (!text) continue;
                double dx = e.getX() - me.getX(), dz = e.getZ() - me.getZ(), dy = e.getY() - me.getY();
                if (dx * dx + dz * dz < 1.0 && dy > 0.3 && dy < 3.5) { found = true; break; }
            }
        }
        serverTag = found;
    }

    /** Texto del nametag propio: el nombre del tab (asi sale tu rango del servidor) o null si el tab no trae uno. */
    public static net.minecraft.network.chat.Component ownTagText(Minecraft mc) {
        try {
            if (mc.player == null || mc.getConnection() == null) return null;
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return info == null ? null : info.getTabListDisplayName();
        } catch (Throwable t) { return null; }
    }

    // ---------- Particulas y Hit Sound (al golpear) ----------

    // ---------- Hit Sound: con el sonido propio encendido, se callan los golpes de Minecraft ----------
    private static long hitAt;
    private static double hx, hy, hz, mx, my, mz;
    /** Nombre del sonido (el metodo cambia de nombre entre versiones). */
    public static String soundId(Object s) {
        Object id = R26.call(s, "getIdentifier");
        if (id == null) id = R26.call(s, "getLocation");
        return String.valueOf(id);
    }
    /** true si es el sonido de golpe de Minecraft (ataque, o el quejido del que acabas de golpear) y hay que callarlo. */
    /** Mientras suena tu propio Hit Sound no se calla nada (el "Critico" es el mismo sonido de golpe critico de Minecraft y se callaba solo). */
    private static boolean ownHit;
    public static boolean muteHit(String id, double x, double y, double z) {
        if (ownHit) return false;
        if (id == null || !Module.HITSOUND.on() || System.currentTimeMillis() - hitAt > 450) return false; // solo justo despues de TU golpe
        // tu golpe suena donde estas tu; el de otro jugador que te pega suena donde esta el (eso si se escucha)
        if (id.contains("player.attack")) { double ax = x - mx, ay = y - my, az = z - mz; return ax * ax + ay * ay + az * az < 1.6 * 1.6; }
        if (!id.contains(".hurt")) return false;
        // el quejido del que golpeaste (pegado a el) si se calla; el tuyo cuando te pegan, no
        double dx = x - hx, dy = y - hy, dz = z - hz, ox = x - mx, oy = y - my, oz = z - mz;
        return dx * dx + dy * dy + dz * dz < 1.6 * 1.6 && ox * ox + oy * oy + oz * oz > 1.0;
    }
    public static void onAttack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(target instanceof LivingEntity)) return;
        mx = mc.player.getX(); my = mc.player.getY(); mz = mc.player.getZ(); hitAt = System.currentTimeMillis(); hx = target.getX(); hy = target.getY(); hz = target.getZ();
        try {
            if (Module.PARTICLES.on()) {
                int n = (int) Module.PARTICLES.num("mult");
                if (!Module.PARTICLES.flag("tint")) {
                    for (int i = 0; i < n; i++) {
                        if (Module.PARTICLES.flag("sharp")) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.ENCHANTED_HIT);
                        if (Module.PARTICLES.flag("crit")) mc.particleEngine.createTrackingEmitter(target, ParticleTypes.CRIT);
                    }
                } else {
                    int rgb = Config.pick(Module.PARTICLES.num("color"));
                    net.minecraft.world.phys.AABB bb = target.getBoundingBox();
                    java.util.Random r = new java.util.Random();
                    for (int i = 0; i < n * 12; i++) {
                        double x = bb.minX + r.nextDouble() * (bb.maxX - bb.minX), y = bb.minY + r.nextDouble() * (bb.maxY - bb.minY), z = bb.minZ + r.nextDouble() * (bb.maxZ - bb.minZ);
                        double vx = (r.nextDouble() - 0.5) * 0.8, vy = r.nextDouble() * 0.4, vz = (r.nextDouble() - 0.5) * 0.8;
                        if (Module.PARTICLES.flag("sharp")) tint(mc.particleEngine.createParticle(ParticleTypes.ENCHANTED_HIT, x, y, z, vx, vy, vz), rgb);
                        if (Module.PARTICLES.flag("crit")) tint(mc.particleEngine.createParticle(ParticleTypes.CRIT, x, y, z, vx, vy, vz), rgb);
                    }
                }
            }
        } catch (Throwable t) { }
        try {
            if (Module.HITSOUND.on()) {
                int k = (int) Module.HITSOUND.num("sound");
                SoundEvent s = k == 1 ? SoundEvents.EXPERIENCE_ORB_PICKUP : k == 2 ? SoundEvents.PLAYER_ATTACK_CRIT : SoundEvents.ARROW_HIT_PLAYER;
                ownHit = true;
                try { mc.player.playSound(s, (float) (Module.HITSOUND.num("vol") / 100.0), 1f); } finally { ownHit = false; }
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

    /** Hit Color: el tinte rojo de cuando golpean a alguien, del color e intensidad elegidos. Minecraft lo pinta una vez al
     *  abrir el juego (textura "overlay"), por eso el cambio se ve al reiniciar. abgr: el formato de color de esa version. */
    /** Overlay del mob que se esta dibujando (lo guarda HitOverlayMixin); su armadura lo usa si "Hit Color > armadura" esta activo. */
    public static volatile int lastOverlay = 10 << 16;
    /** Item Size: tamano del item que se esta dibujando en primera persona (0 = normal). */
    public static float fpScale;
    public static int armorOverlay() {
        try { if (Module.HITCOLOR.on() && Module.HITCOLOR.flag("armor")) return lastOverlay; } catch (Throwable ignored) { }
        return 10 << 16; // sin color (lo normal de Minecraft)
    }
    public static int hitColor(int orig, boolean abgr) {
        try {
            if (Config.data.modules == null || Config.data.modules.isEmpty()) Config.load();
            if (!Module.HITCOLOR.on()) return orig;
            // el shader de Minecraft mezcla: color final = mezcla(color del golpe, color del jugador, alfa) -> el alfa es cuanto
            // se ve del jugador. Intensidad 100% = alfa 0 = todo del color elegido (solido); 30% = casi el jugador normal.
            int rgb = Config.pick(Module.HITCOLOR.num("color")) & 0xFFFFFF, a = (int) Math.round((100 - Module.HITCOLOR.num("alpha")) * 2.55);
            return abgr ? (a << 24) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF) : (a << 24) | rgb;
        } catch (Throwable t) { return orig; }
    }


    // Hit Color al momento: si cambias el color o la transparencia, se vuelve a crear la textura del golpe (Minecraft la hace una vez al abrir).
    private static String hitKey;
    private static void hitColorLive(Minecraft mc) {
        String k = Module.HITCOLOR.on() + ":" + Module.HITCOLOR.num("color") + ":" + Module.HITCOLOR.num("alpha") + ":" + Config.pick(Module.HITCOLOR.num("color"));
        if (hitKey == null) { hitKey = k; return; }
        if (k.equals(hitKey) || mc.gameRenderer == null) return;
        hitKey = k;
        try {
            for (java.lang.reflect.Field f : mc.gameRenderer.getClass().getDeclaredFields()) {
                if (!f.getType().getSimpleName().equals("OverlayTexture")) continue;
                f.setAccessible(true);
                Object old = f.get(mc.gameRenderer);
                f.set(mc.gameRenderer, f.getType().getDeclaredConstructor().newInstance());
                if (old instanceof AutoCloseable c) try { c.close(); } catch (Throwable ignored) { }
            }
        } catch (Throwable t) { System.err.println("[Bonth] hit color: " + t); }
    }
    public static void tick(Minecraft mc) {
        try { hitColorLive(mc); } catch (Throwable t) { }
        try { invScale(mc); } catch (Throwable t) { }
        try { Media.tick(mc); } catch (Throwable t) { }
        try { Ping.tick(mc); } catch (Throwable t) { }
        try { Servers.status(mc); } catch (Throwable t) { }
        if (mc.player == null) { lastTimePkt = 0; tps = 20; ggAt = 0; return; }
        checkServerTag(mc);
        try { blockhit(mc); } catch (Throwable t) { }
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
            // detras de una pared se sigue viendo, pero apagado y solo si esta cerca (que no sea un ESP)
            boolean vis = seen(mc, e);
            if (!vis && mc.player.distanceToSqr(e) > 16 * 16) continue;
            double[] p = Waypoints.project(e.getX(), e.getY() + e.getBbHeight() + 0.5, e.getZ());
            if (p == null || p[2] <= 0.05) continue;
            int fuse = t.getFuse();
            String s = String.format(java.util.Locale.ROOT, "%.1f", fuse / 20.0);
            int col = fuse > 40 ? 0xFF3BE070 : fuse > 20 ? 0xFFFFD23F : 0xFFFF3B3B;
            int w = Draw.width(s);
            if (vis) {
                c.fill((int) p[0] - w / 2 - 3, (int) p[1] - 2, (int) p[0] + w / 2 + 3, (int) p[1] + 10, 0x90000000);
                Draw.textShadow(c, s, (int) p[0] - w / 2, (int) p[1], col);
            } else {   // detras de una pared: tenue y sin sombra, como los nombres de Minecraft a traves de bloques
                c.fill((int) p[0] - w / 2 - 3, (int) p[1] - 2, (int) p[0] + w / 2 + 3, (int) p[1] + 10, 0x26000000);
                Draw.text(c, s, (int) p[0] - w / 2, (int) p[1], Draw.alpha(col, 72));
            }
        }
        if (block && mc.hitResult instanceof BlockHitResult bh && bh.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bh.getBlockPos();
            VoxelShape sh = mc.level.getBlockState(pos).getShape(mc.level, pos);
            if (sh.isEmpty()) return;
            AABB b = sh.bounds().move(pos).inflate(0.002);
            int col = Config.pick(Module.BLOCKOVERLAY.num("color"));
            hidden = covered(mc, pos, sh.bounds());
            // se dibuja en pixeles reales de la ventana (no en los de la escala del GUI): lineas finas y rectas que no saltan
            px = fbScale(mc, c);
            Compat.push(c, 0f, 0f, (float) (1.0 / px));
            try {
                if (Module.BLOCKOVERLAY.flag("fill")) fillBox(c, b, Draw.alpha(col, (int) (255 * Module.BLOCKOVERLAY.num("alpha") / 100.0)));
                int th = Math.max(1, (int) Math.round(Module.BLOCKOVERLAY.num("width") * Math.max(1.0, px) / 2.0));
                edges(c, b, col | 0xFF000000, th);
            } finally { Compat.pop(c); }
        }
    }

    static double fbScale(Minecraft mc, GuiGraphicsExtractor c) {
        try {
            int[] fb = R26.framebuffer(mc);
            if (fb[0] > 0) return fb[0] / (double) Math.max(1, c.guiWidth());
        } catch (Throwable t) { }
        return 1;
    }
    /** Pixeles reales por cada pixel del GUI en este cuadro. */
    private static double px = 1;
    private static double[] pt(double[] v) {
        double[] a = Waypoints.project(v[0], v[1], v[2]);
        if (a == null || a[2] <= 0.05) return null;
        return new double[]{a[0] * px, a[1] * px, a[2]};
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
    private static final double[][] NORM = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static double[][] corners(AABB b) {
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) p[i] = new double[]{(i & 4) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 1) == 0 ? b.minZ : b.maxZ};
        return p;
    }
    /** Solo las aristas que se ven: las de las caras que miran a la camara (las de atras no se dibujan). Las esquinas se tapan
     *  con un cuadrito para que las lineas se unan limpias. */
    private static void edges(GuiGraphicsExtractor c, AABB b, int col, int th) {
        double[][] p = corners(b), s = new double[8][];
        for (int i = 0; i < 8; i++) s[i] = pt(p[i]);
        boolean[] vis = visibleFaces(b), corner = new boolean[8];
        java.util.Set<Integer> done = new java.util.HashSet<>();
        int half = th / 2;
        for (int f = 0; f < 6; f++) {
            if (!vis[f]) continue;
            for (int k = 0; k < 4; k++) {
                int i0 = FACES[f][k], i1 = FACES[f][(k + 1) % 4];
                if (!done.add(Math.min(i0, i1) * 8 + Math.max(i0, i1))) continue;
                double[] a = s[i0], z = s[i1];
                if (a == null || z == null) continue;
                Draw.line(c, (int) Math.round(a[0]) - half, (int) Math.round(a[1]) - half, (int) Math.round(z[0]) - half, (int) Math.round(z[1]) - half, th, col);
                corner[i0] = corner[i1] = true;
            }
        }
        for (int i = 0; i < 8; i++) if (corner[i] && s[i] != null) {
            int x = (int) Math.round(s[i][0]) - half, y = (int) Math.round(s[i][1]) - half;
            c.fill(x, y, x + th, y + th, col);
        }
    }
    /** La TNT se ve desde la camara (si hay una pared en medio, su tiempo sale apagado). El vidrio no tapa. */
    private static boolean seen(Minecraft mc, Entity e) {
        double[] c = Waypoints.cam();
        net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(c[0], c[1], c[2]);
        for (double dy : new double[]{e.getBbHeight() * 0.5, e.getBbHeight() + 0.5, e.getBbHeight()}) {
            net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(e.getX(), e.getY() + dy, e.getZ());
            try {
                BlockHitResult r = mc.level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
                if (r == null || r.getType() == HitResult.Type.MISS) return true;
            } catch (Throwable t) { return true; }
        }
        return false;
    }
    /** Caras tapadas por un bloque solido pegado (por ejemplo las de un bloque metido en el suelo): no se ven, asi que no se dibujan. */
    private static boolean[] hidden = new boolean[6];
    private static final int[][] DIR = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static boolean[] covered(Minecraft mc, BlockPos pos, AABB local) {
        boolean[] h = new boolean[6];
        double[] lo = {local.minX, local.minY, local.minZ}, hi = {local.maxX, local.maxY, local.maxZ};
        for (int f = 0; f < 6; f++) {
            int axis = f / 2;
            boolean edge = (f % 2 == 0) ? lo[axis] < 0.01 : hi[axis] > 0.99; // la cara toca el borde del bloque
            if (!edge) continue;
            BlockPos n = pos.offset(DIR[f][0], DIR[f][1], DIR[f][2]);
            try { h[f] = mc.level.getBlockState(n).isRedstoneConductor(mc.level, n); } catch (Throwable t) { }
        }
        return h;
    }
    private static boolean[] visibleFaces(AABB b) {
        double[] cam = Waypoints.cam();
        double cx = (b.minX + b.maxX) / 2, cy = (b.minY + b.maxY) / 2, cz = (b.minZ + b.maxZ) / 2;
        boolean[] v = new boolean[6];
        for (int f = 0; f < 6; f++) {
            double fx = cx + NORM[f][0] * (b.maxX - b.minX) / 2, fy = cy + NORM[f][1] * (b.maxY - b.minY) / 2, fz = cz + NORM[f][2] * (b.maxZ - b.minZ) / 2;
            v[f] = !hidden[f] && (cam[0] - fx) * NORM[f][0] + (cam[1] - fy) * NORM[f][1] + (cam[2] - fz) * NORM[f][2] > 0;
        }
        return v;
    }
    /** Relleno: solo las caras que miran a la camara, pintadas fila por fila. */
    private static void fillBox(GuiGraphicsExtractor c, AABB b, int col) {
        double[][] p = corners(b);
        boolean[] vis = visibleFaces(b);
        int H = (int) Math.round(c.guiHeight() * px);
        for (int f = 0; f < 6; f++) {
            if (!vis[f]) continue;
            double[][] q = new double[4][];
            boolean ok = true;
            for (int i = 0; i < 4; i++) { q[i] = pt(p[FACES[f][i]]); if (q[i] == null) ok = false; }
            if (ok) poly(c, q, col, H);
        }
    }
    private static void poly(GuiGraphicsExtractor c, double[][] q, int col, int H) {
        double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] v : q) { minY = Math.min(minY, v[1]); maxY = Math.max(maxY, v[1]); }
        int y0 = (int) Math.max(0, Math.ceil(minY)), y1 = (int) Math.min(H, Math.floor(maxY));
        if (y1 - y0 > 6000) return;
        for (int y = y0; y <= y1; y++) {
            double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                double[] a = q[i], z = q[(i + 1) % 4];
                if ((a[1] <= y && z[1] > y) || (z[1] <= y && a[1] > y)) {
                    double x = a[0] + (y - a[1]) * (z[0] - a[0]) / (z[1] - a[1]);
                    lo = Math.min(lo, x); hi = Math.max(hi, x);
                }
            }
            if (hi > lo) c.fill((int) Math.round(lo), y, (int) Math.round(hi), y + 1, col);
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
