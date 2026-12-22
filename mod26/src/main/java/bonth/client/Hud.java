package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** HUD de Bonth para 26.x: igual que el de 1.21.11 (cada modulo con su tamano, fondo y posicion). */
public class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static final Item[] COOLDOWN_ITEMS = Compat.cooldownItems(new Item[]{Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.SHIELD});

    private static boolean down(Minecraft mc, String option) { return R26.down(R26.field(mc.options, option)); }

    private static void trackClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = down(mc, "keyAttack"), r = down(mc, "keyUse");
        if (l && !wasLeft) LEFT.add(now);
        if (r && !wasRight) RIGHT.add(now);
        wasLeft = l; wasRight = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    private static boolean hidden(Minecraft mc) {
        Object h = R26.call(mc.options, "hideGui");
        if (h == null) h = R26.field(mc.options, "hideGui");
        if (h == null) h = R26.boolNamed(mc.options, "hidegui", "hidehud"); // 26.4: otro nombre
        if (h == null) h = R26.boolNamed(mc.gui, "hidegui", "hidden", "hidehud");
        return Boolean.TRUE.equals(h);
    }

    /** Fondo de un mod del HUD segun sus opciones y las globales de Ajustes (opacidad, esquinas redondas, borde). Con opacidad 0 queda transparente. */
    public static void panel(GuiGraphicsExtractor c, Module m, int w, int h, int r) {
        int a = (int) Math.round(m.num("bgalpha") * 2.55);
        int rr = Config.data.rounded ? r : 0;
        if (a > 0) { if (rr > 0) Draw.round(c, 0, 0, w, h, rr, (a << 24) | 0x101018); else c.fill(0, 0, w, h, (a << 24) | 0x101018); }
        if (Config.data.border) Draw.border(c, 0, 0, w, h, Draw.alpha(Config.color(), 0xC0));
    }

    public static void render(GuiGraphicsExtractor c) {
        BoatEmote.frameYaw(); // el bote mira hacia donde miras, tambien entre ticks
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try { MotionBlur.frame(mc); } catch (Throwable t) { }
        FrameLimit.frame(mc);
        if (hidden(mc)) return;
        trackClicks(mc);
        LowHealth.render(c, mc, c.guiWidth(), c.guiHeight());
        if (Bonth26.screen(mc) instanceof HudEditorScreen) return;
        for (Module m : Module.values()) if (m.hud && m.on() && !(m == Module.SATURATION && !m.flag("text"))) draw(c, m, false);
        if (Module.SATURATION.on()) saturationBar(c, mc);
        Waypoints.render(c);
        HitRange.render(c);
        Hitbox26.set(mc, Module.HITBOX.on());
        try { Pvp.render(c); } catch (Throwable t) { }
        Capturas26.render(c, mc);
        Notify.render(c, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    /** Dibuja un modulo con su tamano y devuelve {ancho, alto} ya escalados. */
    private static final java.util.EnumMap<Module, int[]> LAST = new java.util.EnumMap<>(Module.class);

    public static int[] draw(GuiGraphicsExtractor c, Module m, boolean editing) {
        float sc = (float) m.num("scale");
        // Que nunca quede fuera de la pantalla (con escala de GUI grande o ventana chica las posiciones guardadas pueden quedar afuera)
        Config.State st = m.state();
        int[] last = LAST.getOrDefault(m, new int[]{20, 20});
        int x = Math.max(0, Math.min(st.x, c.guiWidth() - Math.max(1, last[0]))), y = Math.max(0, Math.min(st.y, c.guiHeight() - Math.max(1, last[1])));
        if (editing) { st.x = x; st.y = y; }
        if (m == Module.MEDIA) Media.at(x, y, sc, editing); // para poder tocarlo con el chat abierto
        Compat.push(c, x, y, sc);
        int[] size = content(c, m, editing);
        Compat.pop(c);
        int[] out = new int[]{Math.round(size[0] * sc), Math.round(size[1] * sc)};
        if (out[0] > 0 && out[1] > 0) LAST.put(m, out);
        return out;
    }

    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm"), H12 = DateTimeFormatter.ofPattern("hh:mm a");
    private static final java.util.EnumMap<Module, Object[]> LINE_CACHE = new java.util.EnumMap<>(Module.class);

    private static int textColor(Module m) { return Config.pick(m.num("color")); }

    private static int[] content(GuiGraphicsExtractor c, Module m, boolean editing) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        boolean bg = m.flag("bg") && Config.data.background;
        int col = textColor(m);
        if (p == null) return new int[]{80, 16};
        if (m == Module.MEDIA) return Media.draw(c, m, editing, bg);
        if (m == Module.POTCOUNTER) {
            // Potion Counter: el icono de la pocion (o de la sopa) y cuantas llevas
            boolean soup = m.num("type") >= 0.5;
            String heal = V264.str(net.minecraft.network.chat.Component.translatable("item.minecraft.splash_potion.effect.healing"));
            int n = 0; ItemStack icon = null;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.isEmpty()) continue;
                boolean ok = soup ? s.is(net.minecraft.world.item.Items.MUSHROOM_STEW) : s.is(net.minecraft.world.item.Items.SPLASH_POTION) && V264.str(s.getHoverName()).equals(heal);
                if (ok) { n += s.getCount(); if (icon == null) icon = s; }
            }
            if (icon == null) icon = Draw.stack(soup ? net.minecraft.world.item.Items.MUSHROOM_STEW : net.minecraft.world.item.Items.SPLASH_POTION);
            String txt = String.valueOf(n);
            int w = 26 + Draw.width(txt) + 6, h = 22;
            if (bg) panel(c, m, w, h, 4);
            Compat.item(c, icon, 5, 3);
            Draw.text(c, txt, 25, 7, col);
            return new int[]{w, h};
        }
        if (m == Module.KEYS) {
            // Teclado compacto: WASD en cruz, clics con su CPS y barra de salto. Casillas de 22 px con 2 px de separacion.
            key(c, down(mc, "keyUp"), "W", 24, 0, 22, bg);
            key(c, down(mc, "keyLeft"), "A", 0, 24, 22, bg);
            key(c, down(mc, "keyDown"), "S", 24, 24, 22, bg);
            key(c, down(mc, "keyRight"), "D", 48, 24, 22, bg);
            key(c, down(mc, "keyAttack"), "LMB", 0, 48, 34, bg);
            key(c, down(mc, "keyUse"), "RMB", 36, 48, 34, bg);
            if (m.flag("cps")) {
                String l = String.valueOf(LEFT.size()), r = String.valueOf(RIGHT.size());
                Draw.text(c, l, 17 - Draw.width(l) / 2, 59, 0xFFA8ACC0);
                Draw.text(c, r, 53 - Draw.width(r) / 2, 59, 0xFFA8ACC0);
            }
            boolean jump = down(mc, "keyJump");
            key(c, jump, "", 0, 72, 70, bg);
            if (jump || bg) c.fill(22, 81, 48, 83, jump && Config.color() == -1 ? 0xFF000000 : -1);
            return new int[]{70, 94};
        }
        if (m == Module.PACKDISPLAY) {
            // solo el texture pack que pusiste tu (no los de los mods): icono y nombre, sin descripcion
            String id = null, name = null;
            for (Object prof : Compat.enabledPacks(mc)) {
                String pid = Compat.packId(prof);
                if (pid.startsWith("file/")) { id = pid; name = Compat.packTitle(prof); }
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
            EquipmentSlot[] order = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            for (int i = 3; i >= 0; i--) {
                ItemStack s = p.getItemBySlot(order[i]);
                if (s.isEmpty()) continue;
                Compat.item(c, s, 0, row * 18);
                if (dur && s.getMaxDamage() > 0) { String d = String.valueOf(s.getMaxDamage() - s.getDamageValue()); Draw.text(c, d, 20, row * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); }
                else Compat.stackOverlay(c, mc.font, s, 0, row * 18);
                row++;
            }
            if (row == 0 && editing) { // simulacion para poder colocarlo sin llevar armadura puesta
                Item[] demo = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
                int[] dv = {363, 528, 495, 429};
                for (int i = 0; i < 4; i++) { Compat.item(c, Draw.stack(demo[i]), 0, i * 18); if (dur) { String d = String.valueOf(dv[i]); Draw.text(c, d, 20, i * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); } }
                return new int[]{w, 72};
            }
            return new int[]{w, Math.max(1, row) * 18};
        }
        if (m == Module.COOLDOWNS) return cooldowns(c, mc, p, m, editing, bg, col);
        if (m == Module.EFFECTS) return effects(c, p, m, editing, bg, col);
        // El texto de los modulos se recalcula 10 veces por segundo, no en cada cuadro (menos String.format y basura para el recolector = menos bajones).
        long now = System.currentTimeMillis();
        Object[] cached = editing ? null : LINE_CACHE.get(m);
        List<String> lines;
        if (cached != null && now - (Long) cached[0] < 100) { @SuppressWarnings("unchecked") List<String> l = (List<String>) cached[1]; lines = l; col = (Integer) cached[2]; }
        else {
        lines = new ArrayList<>();
        switch (m) {
            case FPS -> {
                int f = mc.getFps();
                if (m.flag("perf")) col = f >= 100 ? 0xFF55FF55 : f >= 45 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(f + " FPS");
            }
            case COORDS -> {
                lines.add(m.flag("dec") ? String.format(java.util.Locale.ROOT, "XYZ %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()) : String.format("XYZ %d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
                if (m.flag("nether")) {
                    boolean inNether = mc.level != null && Compat.dimId(mc.level).endsWith("the_nether");
                    lines.add(String.format(inNether ? "Overworld %d %d" : "Nether %d %d", inNether ? p.getBlockX() * 8 : p.getBlockX() / 8, inNether ? p.getBlockZ() * 8 : p.getBlockZ() / 8));
                }
            }
            case YAWPITCH -> {
                float yaw = net.minecraft.util.Mth.wrapDegrees(p.getYRot());
                lines.add(m.flag("dec") ? String.format(java.util.Locale.ROOT, "Yaw %.1f  Pitch %.1f", yaw, p.getXRot()) : String.format("Yaw %d  Pitch %d", Math.round(yaw), Math.round(p.getXRot())));
            }
            case DIRECTION -> lines.add("Mirando: " + Tr.facing(p.getDirection().getSerializedName()));
            case PING -> {
                int ms = Ping.ms();
                if (m.flag("quality")) col = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(ms + " ms");
            }
            case CPS -> lines.add(LEFT.size() + " | " + RIGHT.size() + " CPS");
            case SPEED -> lines.add(m.num("unit") >= 0.5 ? String.format(java.util.Locale.ROOT, "%.1f km/h", Stats.speed * 3.6) : String.format("%.2f b/s", Stats.speed));
            case COMBO -> lines.add(Stats.combo + " " + Tr.t("combo"));
            case REACH -> lines.add(String.format("%.2f alcance", Stats.reach));
            case PVPINFO -> {
                lines.add("Combo " + Stats.combo);
                lines.add("CPS " + LEFT.size());
                lines.add(String.format("Alcance %.2f", Stats.reach));
            }
            case SATURATION -> { if (m.flag("text")) lines.add(String.format("Saturacion %.1f", Compat.saturation(p))); }
            case ITEMCOUNT -> {
                ItemStack held = p.getMainHandItem();
                int total = 0;
                if (!held.isEmpty()) for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(held.getItem())) total += p.getInventory().getItem(i).getCount();
                lines.add(held.isEmpty() ? (editing ? "64x Diamond" : "0 items") : total + "x " + V264.str(held.getHoverName()));
            }
            case DAYCOUNTER -> lines.add("Dia " + (mc.level == null ? 0 : Compat.dayTime(mc) / 24000L));
            case PLAYTIME -> {
                long mins = Stats.joinedAt == 0 ? 0 : (System.currentTimeMillis() - Stats.joinedAt) / 60000;
                lines.add(String.format("%dh %02dm", mins / 60, mins % 60));
            }
            case TPS -> lines.add(Pvp.tpsText());
            case SERVER -> {
                Object ip = R26.field(mc.getCurrentServer(), "ip");
                lines.add(ip == null ? "Un jugador" : ip.toString());
            }
            case CLOCK -> lines.add(LocalTime.now().format(m.flag("h24") ? H24 : H12));
            case MEMORY -> {
                Runtime r = Runtime.getRuntime();
                long mb = (r.totalMemory() - r.freeMemory()) / 1048576; lines.add("RAM " + (mb >= 1024 ? String.format(java.util.Locale.ROOT, "%.1f GB", mb / 1024.0) : mb + " MB"));
            }
            case BIOME -> {
                String name = "?";
                try {
                    Object holder = mc.level.getBiome(p.blockPosition());
                    Object key = R26.call(R26.call(holder, "unwrapKey"), "orElse", (Object) null);
                    Object id = R26.call(key, "identifier");
                    if (id == null) id = R26.call(key, "location");
                    if (id != null) { String s = id.toString(); name = s.substring(s.indexOf(':') + 1); }
                } catch (Throwable t) { }
                lines.add("Bioma: " + name.replace('_', ' '));
            }
            case STOPWATCH -> {
                long ms = Stats.stopwatch();
                lines.add(String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
            }
            case WAYPOINTS -> {
                if (!m.flag("list")) break;
                String dim = mc.level == null ? "" : Compat.dimId(mc.level);
                int max = (int) m.num("max");
                List<Config.Waypoint> near = new ArrayList<>();
                for (Config.Waypoint w : Config.data.waypoints) if (w.enabled && w.dim.equals(dim)) near.add(w);
                near.sort((a, b) -> Double.compare(dist(p, a), dist(p, b)));
                for (int i = 0; i < Math.min(max, near.size()); i++) lines.add(near.get(i).name + "  " + (int) dist(p, near.get(i)) + "m");
                if (lines.isEmpty() && editing) { lines.add("Casa  120m"); lines.add("Mina  340m"); }
            }
            default -> { }
        }
        if (!editing) LINE_CACHE.put(m, new Object[]{now, lines, col});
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
        if (infinite) return "∞";
        int s = Math.max(0, ticks / 20);
        return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
    }

    private static int[] effects(GuiGraphicsExtractor c, LocalPlayer p, Module m, boolean editing, boolean bg, int col) {
        List<String[]> rows = new ArrayList<>(); // {id, nombre, tiempo, urgente}
        for (MobEffectInstance e : p.getActiveEffects()) {
            boolean inf = e.isInfiniteDuration();
            // El efecto de Fullbright es nuestro (infinito y sin icono): no se muestra.
            if (Module.FULLBRIGHT.on() && inf && !Compat.effectIcon(e)) continue;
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

    private static int[] cooldowns(GuiGraphicsExtractor c, Minecraft mc, LocalPlayer p, Module m, boolean editing, boolean bg, int col) {
        List<ItemStack> stacks = new ArrayList<>();
        java.util.HashSet<Item> seen = new java.util.HashSet<>();
        for (Item it : COOLDOWN_ITEMS) if (seen.add(it)) stacks.add(Draw.stack(it));
        // todo el inventario (no solo la barra) y cualquier objeto que tenga cooldown aunque no lo lleves
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (!s.isEmpty() && seen.add(s.getItem())) stacks.add(s); }
        try {
            Object mgr = p.getCooldowns();
            for (Class<?> k = mgr.getClass(); k != null && k != Object.class; k = k.getSuperclass()) for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (!java.util.Map.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                for (Object key : ((java.util.Map<?, ?>) f.get(mgr)).keySet()) if (key instanceof Item it2 && seen.add(it2)) stacks.add(Draw.stack(it2));
            }
        } catch (Throwable ignored) {}
        ItemStack off = p.getOffhandItem();
        if (!off.isEmpty() && seen.add(off.getItem())) stacks.add(off);
        List<Object[]> rows = new ArrayList<>(); // {ItemStack, texto, color}
        for (ItemStack s : stacks) {
            if (!Compat.cooling(p, s.getItem())) { CD.remove(s.getItem()); continue; }
            float pr = Compat.cooldownProgress(p, s);
            double left = remaining(s.getItem(), pr);
            rows.add(new Object[]{s, left >= 0 ? String.format("%.1fs", left) : (int) (pr * 100) + "%", left >= 0 && left < 1 ? 0xFF55FF55 : col});
        }
        if (rows.isEmpty() && editing) {
            rows.add(new Object[]{Draw.stack(Items.ENDER_PEARL), "4.2s", col});
            rows.add(new Object[]{Draw.stack(Items.GOLDEN_APPLE), "0.8s", 0xFF55FF55});
            rows.add(new Object[]{Draw.stack(Items.SHIELD), "3.5s", col});
        }
        if (rows.isEmpty()) return new int[]{0, 0};
        int w = 0, rowH = 22;
        for (Object[] r : rows) w = Math.max(w, 28 + Draw.width((String) r[1]) + 8);
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            int y = i * rowH;
            if (bg) { Draw.round(c, 0, y, w, rowH - 2, 4, 0x90101018); c.fill(0, y + 4, 2, y + rowH - 6, Config.color()); }
            Compat.item(c, (ItemStack) r[0], 5, y + 1);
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

    private static void saturationBar(GuiGraphicsExtractor c, Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p.isCreative() || p.isSpectator() || p.getVehicle() instanceof net.minecraft.world.entity.LivingEntity) return;
        float sat = Compat.saturation(p);
        if (sat <= 0) return;
        // en la fila de arriba de la comida (y una mas arriba si estan las burbujas de aire)
        int left = c.guiWidth() / 2 + 82, y = c.guiHeight() - 39; // encima de los muslos de la comida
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

    private static double dist(LocalPlayer p, Config.Waypoint w) {
        double dx = p.getX() - w.x, dy = p.getY() - w.y, dz = p.getZ() - w.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static void key(GuiGraphicsExtractor c, boolean down, String label, int x, int y, int w, boolean bg) {
        if (bg || down) Draw.round(c, x, y, w, 20, 4, down ? Config.color() : 0x90101018);
        int tw = Minecraft.getInstance().font.width(label);
        Draw.text(c, label, x + (w - tw) / 2, y + 6, down && Config.color() == -1 ? 0xFF000000 : -1);
    }
}
