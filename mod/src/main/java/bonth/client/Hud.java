package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.lwjgl.glfw.GLFW;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import net.minecraft.util.Identifier;
import java.util.List;

public class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static final Item[] COOLDOWN_ITEMS = Compat.cooldownItems(new Item[]{Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD});

    private static void trackClicks(MinecraftClient mc) {
        long now = System.currentTimeMillis(), win = mc.getWindow().getHandle();
        boolean l = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        if (l && !wasLeft) LEFT.add(now);
        if (r && !wasRight) RIGHT.add(now);
        wasLeft = l; wasRight = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    public static void render(DrawContext c) {
        BoatEmote.frameYaw(); // el bote mira hacia donde miras, tambien entre ticks
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        try { MotionBlur.frame(mc); } catch (Throwable t) { }
        FrameLimit.frame(mc);
        if (mc.options.hudHidden) return;
        trackClicks(mc);
        CosmeticsRender.frame++;
        if (CosmeticsRender.frame % 1200 == 0) CosmeticsRender.prune(mc);
        LowHealth.render(c, mc, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
        if (mc.currentScreen instanceof HudEditorScreen) return;
        for (Module m : Module.values()) if (m.hud && m.on() && !(m == Module.SATURATION && !m.flag("text"))) draw(c, m, false);
        if (Module.SATURATION.on()) saturationBar(c, mc);
        Waypoints.render(c);
        HitRange.render(c);
        Hitboxes.render(c);
        Pvp.render(c);
        Capturas.render(c);
        Notify.render(c, mc.getWindow().getScaledWidth(), mc.getWindow().getScaledHeight());
    }

    /** Fondo de un mod del HUD segun sus opciones y las globales de Ajustes (opacidad, esquinas redondas, borde). Con opacidad 0 queda transparente. */
    public static void panel(DrawContext c, Module m, int w, int h, int r) {
        int a = (int) Math.round(m.num("bgalpha") * 2.55);
        int rr = Config.data.rounded ? r : 0;
        if (a > 0) { if (rr > 0) Draw.round(c, 0, 0, w, h, rr, (a << 24) | 0x101018); else c.fill(0, 0, w, h, (a << 24) | 0x101018); }
        if (Config.data.border) Draw.border(c, 0, 0, w, h, Draw.alpha(Config.color(), 0xC0));
    }

    /** Dibuja un modulo con su tamano y devuelve {ancho, alto} ya escalados. */
    private static final java.util.EnumMap<Module, int[]> LAST = new java.util.EnumMap<>(Module.class);

    public static int[] draw(DrawContext c, Module m, boolean editing) {
        float sc = (float) m.num("scale");
        // Que nunca quede fuera de la pantalla (con escala de GUI grande o ventana chica las posiciones guardadas pueden quedar afuera)
        Config.State st = m.state();
        int[] last = LAST.getOrDefault(m, new int[]{20, 20});
        int x = Math.max(0, Math.min(st.x, c.getScaledWindowWidth() - Math.max(1, last[0]))), y = Math.max(0, Math.min(st.y, c.getScaledWindowHeight() - Math.max(1, last[1])));
        if (editing) { st.x = x; st.y = y; }
        if (m == Module.MEDIA) Media.at(x, y, sc, editing); // para poder tocarlo con el chat abierto
        Compat.push(c, x, y, sc);
        int[] size = content(c, m, editing);
        Compat.pop(c);
        int[] out = new int[]{Math.round(size[0] * sc), Math.round(size[1] * sc)};
        if (out[0] > 0 && out[1] > 0) LAST.put(m, out);
        return out;
    }

    private static int textColor(Module m) { return Config.pick(m.num("color")); }

    private static int[] content(DrawContext c, Module m, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        boolean bg = m.flag("bg") && Config.data.background;
        int col = textColor(m);
        if (p == null) return new int[]{80, 16};
        if (m == Module.MEDIA) return Media.draw(c, m, editing, bg);
        if (m == Module.POTCOUNTER) {
            // Potion Counter: el icono de la pocion (o de la sopa) y cuantas llevas
            boolean soup = m.num("type") >= 0.5;
            String heal = net.minecraft.text.Text.translatable("item.minecraft.splash_potion.effect.healing").getString();
            int n = 0; ItemStack icon = null;
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (s.isEmpty()) continue;
                boolean ok = soup ? s.isOf(net.minecraft.item.Items.MUSHROOM_STEW) : s.isOf(net.minecraft.item.Items.SPLASH_POTION) && s.getName().getString().equals(heal);
                if (ok) { n += s.getCount(); if (icon == null) icon = s; }
            }
            if (icon == null) icon = new ItemStack(soup ? net.minecraft.item.Items.MUSHROOM_STEW : net.minecraft.item.Items.SPLASH_POTION);
            String txt = String.valueOf(n);
            int w = 26 + Draw.width(txt) + 6, h = 22;
            if (bg) panel(c, m, w, h, 4);
            c.drawItem(icon, 5, 3);
            Draw.text(c, txt, 25, 7, col);
            return new int[]{w, h};
        }
        if (m == Module.KEYS) {
            // Teclado compacto: WASD en cruz, clics con su CPS y barra de salto. Casillas de 22 px con 2 px de separacion.
            key(c, mc.options.forwardKey, "W", 24, 0, 22, bg);
            key(c, mc.options.leftKey, "A", 0, 24, 22, bg);
            key(c, mc.options.backKey, "S", 24, 24, 22, bg);
            key(c, mc.options.rightKey, "D", 48, 24, 22, bg);
            key(c, mc.options.attackKey, "LMB", 0, 48, 34, bg);
            key(c, mc.options.useKey, "RMB", 36, 48, 34, bg);
            if (m.flag("cps")) {
                String l = String.valueOf(LEFT.size()), r = String.valueOf(RIGHT.size());
                Draw.text(c, l, 17 - Draw.width(l) / 2, 59, 0xFFA8ACC0);
                Draw.text(c, r, 53 - Draw.width(r) / 2, 59, 0xFFA8ACC0);
            }
            key(c, mc.options.jumpKey, "", 0, 72, 70, bg);
            if (mc.options.jumpKey.isPressed() || bg) c.fill(22, 81, 48, 83, mc.options.jumpKey.isPressed() && Config.color() == -1 ? 0xFF000000 : -1);
            return new int[]{70, 94};
        }
        if (m == Module.PACKDISPLAY) {
            // solo el texture pack que pusiste tu (no los de los mods): icono y nombre, sin descripcion
            String id = null, name = null;
            for (var prof : mc.getResourcePackManager().getEnabledProfiles()) {
                String pid = Compat.packId(prof);
                if (pid.startsWith("file/")) { id = pid; name = prof.getDisplayName().getString(); }
            }
            if (id == null) { if (!editing) return new int[]{0, 0}; name = "Mi texture pack"; }
            if (name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) name = name.substring(0, name.length() - 4);
            PackIcon.Icon icon = id == null ? null : PackIcon.get(id);
            int w = 32 + Draw.width(name) + 8, h = 30;
            if (bg) panel(c, m, w, h, 4);
            if (icon != null) Compat.tex(c, icon.id(), 3, 3, 24, 24, 0f, 0f, icon.w(), icon.h(), icon.w(), icon.h());
            else { Draw.round(c, 3, 3, 24, 24, 3, 0xFF2A2E40); Draw.text(c, "?", 12, 11, 0xFFA8ACC0); }
            Draw.text(c, name, 32, 11, col);
            return new int[]{w, h};
        }
        if (m == Module.ARMOR) {
            boolean dur = m.flag("dur");
            int row = 0, w = 18;
            for (int i = 3; i >= 0; i--) {
                ItemStack s = p.getEquippedStack(new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.HEAD}[i]);
                if (s.isEmpty()) continue;
                c.drawItem(s, 0, row * 18);
                if (dur && s.getMaxDamage() > 0) { String d = String.valueOf(s.getMaxDamage() - s.getDamage()); Draw.text(c, d, 20, row * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); }
                else Compat.stackOverlay(c, mc.textRenderer, s, 0, row * 18);
                row++;
            }
            if (row == 0 && editing) { // simulacion para poder colocarlo sin llevar armadura puesta
                Item[] demo = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
                int[] dv = {363, 528, 495, 429};
                for (int i = 0; i < 4; i++) { c.drawItem(new ItemStack(demo[i]), 0, i * 18); if (dur) { String d = String.valueOf(dv[i]); Draw.text(c, d, 20, i * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); } }
                return new int[]{w, 72};
            }
            return new int[]{w, Math.max(1, row) * 18};
        }
        if (m == Module.COOLDOWNS) return cooldowns(c, mc, p, m, editing, bg, col);
        if (m == Module.EFFECTS) return effects(c, p, m, editing, bg, col);
        List<String> lines = new ArrayList<>();
        switch (m) {
            case FPS -> {
                int f = mc.getCurrentFps();
                if (m.flag("perf")) col = f >= 100 ? 0xFF55FF55 : f >= 45 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(f + " FPS");
            }
            case COORDS -> {
                lines.add(m.flag("dec") ? String.format(java.util.Locale.ROOT, "XYZ %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()) : String.format("XYZ %d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
                if (m.flag("nether")) {
                    boolean inNether = mc.world != null && mc.world.getRegistryKey().getValue().getPath().equals("the_nether");
                    lines.add(String.format(inNether ? "Overworld %d %d" : "Nether %d %d", inNether ? p.getBlockX() * 8 : p.getBlockX() / 8, inNether ? p.getBlockZ() * 8 : p.getBlockZ() / 8));
                }
            }
            case YAWPITCH -> {
                float yaw = net.minecraft.util.math.MathHelper.wrapDegrees(p.getYaw());
                lines.add(m.flag("dec") ? String.format(java.util.Locale.ROOT, "Yaw %.1f  Pitch %.1f", yaw, p.getPitch()) : String.format("Yaw %d  Pitch %d", Math.round(yaw), Math.round(p.getPitch())));
            }
            case DIRECTION -> lines.add("Mirando: " + Tr.facing(p.getHorizontalFacing().asString()));
            case PING -> {
                int ms = Ping.ms();
                if (m.flag("quality")) col = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(ms + " ms");
            }
            case CPS -> lines.add(LEFT.size() + " | " + RIGHT.size() + " CPS");
            case SPEED -> {
                lines.add(m.num("unit") >= 0.5 ? String.format(java.util.Locale.ROOT, "%.1f km/h", Stats.speed * 3.6) : String.format("%.2f b/s", Stats.speed));
            }
            case COMBO -> lines.add(Stats.combo + " " + Tr.t("combo"));
            case REACH -> lines.add(String.format("%.2f alcance", Stats.reach));
            case PVPINFO -> {
                lines.add("Combo " + Stats.combo);
                lines.add("CPS " + LEFT.size());
                lines.add(String.format("Alcance %.2f", Stats.reach));
            }
            case SATURATION -> { if (m.flag("text")) lines.add(String.format("Saturacion %.1f", p.getHungerManager().getSaturationLevel())); }
            case ITEMCOUNT -> {
                ItemStack held = p.getMainHandStack();
                int total = 0;
                if (!held.isEmpty()) for (int i = 0; i < p.getInventory().size(); i++) if (p.getInventory().getStack(i).isOf(held.getItem())) total += p.getInventory().getStack(i).getCount();
                lines.add(held.isEmpty() ? (editing ? "64x Diamond" : "0 items") : total + "x " + held.getName().getString());
            }
            case DAYCOUNTER -> lines.add("Dia " + (mc.world == null ? 0 : mc.world.getTimeOfDay() / 24000L));
            case PLAYTIME -> {
                long mins = Stats.joinedAt == 0 ? 0 : (System.currentTimeMillis() - Stats.joinedAt) / 60000;
                lines.add(String.format("%dh %02dm", mins / 60, mins % 60));
            }
            case TPS -> lines.add(Pvp.tpsText());
            case SERVER -> lines.add(mc.getCurrentServerEntry() == null ? "Un jugador" : mc.getCurrentServerEntry().address);
            case CLOCK -> lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern(m.flag("h24") ? "HH:mm" : "hh:mm a")));
            case MEMORY -> {
                Runtime r = Runtime.getRuntime();
                long mb = (r.totalMemory() - r.freeMemory()) / 1048576; lines.add("RAM " + (mb >= 1024 ? String.format(java.util.Locale.ROOT, "%.1f GB", mb / 1024.0) : mb + " MB"));
            }
            case BIOME -> {
                String name = mc.world == null ? "?" : mc.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                lines.add("Bioma: " + name.replace('_', ' '));
            }
            case STOPWATCH -> {
                long ms = Stats.stopwatch();
                lines.add(String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
            }
            case WAYPOINTS -> {
                if (!m.flag("list")) break;
                String dim = mc.world == null ? "" : mc.world.getRegistryKey().getValue().toString();
                int max = (int) m.num("max");
                List<Config.Waypoint> near = new ArrayList<>();
                for (Config.Waypoint w : Config.data.waypoints) if (w.enabled && w.dim.equals(dim)) near.add(w);
                near.sort((a, b) -> Double.compare(dist(p, a), dist(p, b)));
                for (int i = 0; i < Math.min(max, near.size()); i++) lines.add(near.get(i).name + "  " + (int) dist(p, near.get(i)) + "m");
                if (lines.isEmpty() && editing) { lines.add("Casa  120m"); lines.add("Mina  340m"); }
            }
            default -> {}
        }
        if (lines.isEmpty()) return new int[]{0, 0};
        if (Config.data.brackets) lines.replaceAll(x -> "[" + x + "]");
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(s));
        w += 12;
        int h = lines.size() * 11 + 5;
        if (bg) panel(c, m, w, h, 4);
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), 7, 4 + i * 11, col);
        return new int[]{w, h};
    }

    // ---------------------------------------------------------------- pociones (estilo Lunar, en vertical hacia abajo)
    private static final HashMap<String, Identifier> EFFECT_TEX = new HashMap<>();
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private static String roman(int n) { return n >= 1 && n <= 10 ? ROMAN[n] : String.valueOf(n); }

    private static String clock(int ticks, boolean infinite) {
        if (infinite) return "\u221E";
        int s = Math.max(0, ticks / 20);
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    private static int[] effects(DrawContext c, ClientPlayerEntity p, Module m, boolean editing, boolean bg, int col) {
        List<String[]> rows = new ArrayList<>(); // {id, nombre, tiempo, urgente}
        for (StatusEffectInstance e : p.getStatusEffects()) {
            // El efecto de Fullbright es nuestro (infinito y sin icono): no se muestra.
            if (Module.FULLBRIGHT.on() && e.isInfinite() && !e.shouldShowIcon()) continue;
            boolean inf = e.isInfinite();
            rows.add(new String[]{Compat.effectKey(e), Compat.effectName(e) + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : ""), clock(e.getDuration(), inf), !inf && e.getDuration() <= 200 ? "1" : "0"});
        }
        if (rows.isEmpty() && editing) {
            rows.add(new String[]{"minecraft:speed", "Velocidad II", "1:30", "0"});
            rows.add(new String[]{"minecraft:strength", "Fuerza II", "0:45", "0"});
            rows.add(new String[]{"minecraft:regeneration", "Regeneracion", "0:08", "1"});
        }
        if (rows.isEmpty()) return new int[]{0, 0};
        int rowH = 30, w = 0;
        for (String[] r : rows) w = Math.max(w, 34 + Math.max(Draw.width(r[1]), Draw.width(r[2])) + 8);
        boolean blink = (System.currentTimeMillis() / 400) % 2 == 0;
        for (int i = 0; i < rows.size(); i++) {
            String[] r = rows.get(i);
            int y = i * rowH;
            if (bg) { Draw.round(c, 0, y, w, rowH - 3, 5, 0x90101018); c.fill(0, y + 5, 2, y + rowH - 8, Config.color()); }
            Identifier id = EFFECT_TEX.computeIfAbsent(r[0], k -> {
                int i2 = k.indexOf(':');
                return Identifier.tryParse(k.substring(0, i2) + ":textures/mob_effect/" + k.substring(i2 + 1) + ".png");
            });
            if (id != null) Compat.tex(c, id, 5, y + 2, 22, 22, 0, 0, 18, 18, 18, 18);
            Draw.text(c, r[1], 33, y + 4, col);
            boolean urgent = r[3].equals("1");
            Draw.text(c, r[2], 33, y + 15, urgent ? (blink ? 0xFFFF5555 : 0xFFB03030) : 0xFFA8ACC0);
        }
        return new int[]{w, rows.size() * rowH - 3};
    }

    // ---------------------------------------------------------------- cooldowns con temporizador
    /** {inicio ms, progreso inicial, ultimo progreso, duracion total en s (0 = aun no se sabe)} por objeto. */
    private static final HashMap<Item, double[]> CD = new HashMap<>();

    private static double vanillaSeconds(Item it) {
        if (it == Items.ENDER_PEARL || it == Items.CHORUS_FRUIT) return 1.0;
        if (it == Items.SHIELD) return 5.0;
        return 0;
    }

    /** Segundos que faltan, sin importar quien puso el cooldown (vanilla o un plugin del servidor): se mide la velocidad a la que baja el progreso. */
    private static double remaining(Item it, float progress) {
        long now = System.currentTimeMillis();
        double[] r = CD.get(it);
        if (r == null || progress > r[2] + 0.02) { r = new double[]{now, progress, progress, 0}; CD.put(it, r); }
        r[2] = progress;
        if (r[3] == 0 && r[1] - progress >= 0.06) r[3] = (now - r[0]) / 1000.0 / (r[1] - progress);
        double total = r[3] > 0 ? r[3] : vanillaSeconds(it);
        return total > 0 ? progress * total : -1;
    }

    private static int[] cooldowns(DrawContext c, MinecraftClient mc, ClientPlayerEntity p, Module m, boolean editing, boolean bg, int col) {
        List<ItemStack> stacks = new ArrayList<>();
        java.util.HashSet<Item> seen = new java.util.HashSet<>();
        for (Item it : COOLDOWN_ITEMS) if (seen.add(it)) stacks.add(new ItemStack(it));
        // todo el inventario (no solo la barra) y cualquier objeto que tenga cooldown aunque no lo lleves
        for (int i = 0; i < p.getInventory().size(); i++) { ItemStack s = p.getInventory().getStack(i); if (!s.isEmpty() && seen.add(s.getItem())) stacks.add(s); }
        try {
            Object mgr = p.getItemCooldownManager();
            for (Class<?> k = mgr.getClass(); k != null && k != Object.class; k = k.getSuperclass()) for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (!java.util.Map.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                for (Object key : ((java.util.Map<?, ?>) f.get(mgr)).keySet()) if (key instanceof Item it2 && seen.add(it2)) stacks.add(new ItemStack(it2));
            }
        } catch (Throwable ignored) {}
        ItemStack off = p.getOffHandStack();
        if (!off.isEmpty() && seen.add(off.getItem())) stacks.add(off);
        List<Object[]> rows = new ArrayList<>(); // {ItemStack, texto, color}
        for (ItemStack s : stacks) {
            if (!Compat.cooling(p, s.getItem())) { CD.remove(s.getItem()); continue; }
            float pr = Compat.cooldownProgress(p, s);
            double left = remaining(s.getItem(), pr);
            rows.add(new Object[]{s, left >= 0 ? String.format("%.1fs", left) : (int) (pr * 100) + "%", left >= 0 && left < 1 ? 0xFF55FF55 : col});
        }
        if (rows.isEmpty() && editing) {
            rows.add(new Object[]{new ItemStack(Items.ENDER_PEARL), "4.2s", col});
            rows.add(new Object[]{new ItemStack(Items.GOLDEN_APPLE), "0.8s", 0xFF55FF55});
            rows.add(new Object[]{new ItemStack(Items.SHIELD), "3.5s", col});
        }
        if (rows.isEmpty()) return new int[]{0, 0};
        int w = 0, rowH = 22;
        for (Object[] r : rows) w = Math.max(w, 28 + Draw.width((String) r[1]) + 8);
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            int y = i * rowH;
            if (bg) { Draw.round(c, 0, y, w, rowH - 2, 4, 0x90101018); c.fill(0, y + 4, 2, y + rowH - 6, Config.color()); }
            c.drawItem((ItemStack) r[0], 5, y + 1);
            Draw.text(c, (String) r[1], 26, y + 6, (Integer) r[2]);
        }
        return new int[]{w, rows.size() * rowH - 2};
    }

    // ---------------------------------------------------------------- saturacion: una linea dorada por el borde de cada muslo de la comida
    private static final String[] DRUM = {"..##.....", ".#gg#....", "#gggg#...", "#ggggg#..", ".#gggg#..", "..#ggg#..", "...###b##", "......#b#", "......##."};
    private static final boolean[][] EDGE = drumEdge();
    // el borde negro del muslo de Minecraft (carne arriba a la izquierda, hueso abajo a la derecha): ahi va la linea dorada
    private static boolean[][] drumEdge() {
        boolean[][] e = new boolean[9][9];
        for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) e[y][x] = DRUM[y].charAt(x) == '#';
        return e;
    }

    private static void saturationBar(DrawContext c, MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p.isCreative() || p.isSpectator() || p.getVehicle() instanceof net.minecraft.entity.LivingEntity) return;
        float sat = p.getHungerManager().getSaturationLevel();
        if (sat <= 0) return;
        // en la fila de arriba de la comida (y una mas arriba si estan las burbujas de aire)
        int left = c.getScaledWindowWidth() / 2 + 82, y = c.getScaledWindowHeight() - 39; // encima de los muslos de la comida
        for (int i = 0; i < 10; i++) {
            float have = sat - i * 2;
            if (have <= 0) break;
            int col = Draw.alpha(0xFFD21F, have >= 2 ? 0xFF : 0x90); // media saturacion: la linea mas tenue
            int x = left - i * 8;
            for (int ry = 0; ry < 9; ry++) for (int rx = 0; rx < 9; ) {
                if (!EDGE[ry][rx]) { rx++; continue; }
                int e = rx; while (e < 9 && EDGE[ry][e]) e++;
                c.fill(x + rx, y + ry, x + e, y + ry + 1, col);
                rx = e;
            }
        }
    }

    private static double dist(ClientPlayerEntity p, Config.Waypoint w) {
        double dx = p.getX() - w.x, dy = p.getY() - w.y, dz = p.getZ() - w.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void key(DrawContext c, KeyBinding k, String label, int x, int y, int w, boolean bg) {
        boolean down = k.isPressed();
        if (bg || down) Draw.round(c, x, y, w, 20, 4, down ? Config.color() : 0x90101018);
        int tw = MinecraftClient.getInstance().textRenderer.getWidth(label);
        Draw.text(c, label, x + (w - tw) / 2, y + 6, down && Config.color() == -1 ? 0xFF000000 : -1);
    }
}
