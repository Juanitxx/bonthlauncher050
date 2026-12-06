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
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        trackClicks(mc);
        if (mc.currentScreen instanceof HudEditorScreen) return;
        for (Module m : Module.values()) if (m.hud && m.on()) draw(c, m, false);
        Waypoints.render(c);
        Hitboxes.render(c);
    }

    /** Dibuja un modulo con su tamano y devuelve {ancho, alto} ya escalados. */
    public static int[] draw(DrawContext c, Module m, boolean editing) {
        float sc = (float) m.num("scale");
        Compat.push(c, m.state().x, m.state().y, sc);
        int[] size = content(c, m, editing);
        Compat.pop(c);
        return new int[]{Math.round(size[0] * sc), Math.round(size[1] * sc)};
    }

    private static int textColor(Module m) { return Config.COLORS[Math.floorMod((int) m.num("color"), Config.COLORS.length)]; }

    private static int[] content(DrawContext c, Module m, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        boolean bg = m.flag("bg") && Config.data.background;
        int col = textColor(m);
        if (p == null) return new int[]{80, 16};
        if (m == Module.KEYS) {
            key(c, mc.options.forwardKey, "W", 22, 0, 20, bg);
            key(c, mc.options.leftKey, "A", 0, 22, 20, bg);
            key(c, mc.options.backKey, "S", 22, 22, 20, bg);
            key(c, mc.options.rightKey, "D", 44, 22, 20, bg);
            key(c, mc.options.attackKey, "LMB", 0, 44, 31, bg);
            key(c, mc.options.useKey, "RMB", 33, 44, 31, bg);
            key(c, mc.options.jumpKey, "---", 0, 66, 64, bg);
            return new int[]{64, 86};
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
        if (m == Module.COOLDOWNS) {
            int n = 0;
            for (Item it : COOLDOWN_ITEMS) {
                if (!Compat.cooling(p, it)) continue;
                c.drawItem(new ItemStack(it), n * 18, 0);
                Draw.text(c, "CD", n * 18 + 1, 10, 0xFFFF5555);
                n++;
            }
            if (n == 0 && editing) {
                Item[] demo = {Items.ENDER_PEARL, Items.GOLDEN_APPLE};
                for (int i = 0; i < demo.length; i++) { c.drawItem(new ItemStack(demo[i]), i * 18, 0); Draw.text(c, "CD", i * 18 + 1, 10, 0xFFFF5555); }
                return new int[]{36, 18};
            }
            return new int[]{Math.max(1, n) * 18, 18};
        }
        List<String> lines = new ArrayList<>();
        switch (m) {
            case FPS -> lines.add(mc.getCurrentFps() + " FPS");
            case COORDS -> lines.add(String.format("XYZ %d %d %d", p.getBlockX(), p.getBlockY(), p.getBlockZ()));
            case DIRECTION -> lines.add("Mirando: " + Tr.facing(p.getHorizontalFacing().asString()));
            case PING -> {
                PlayerListEntry e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                lines.add((e == null ? 0 : e.getLatency()) + " ms");
            }
            case CPS -> lines.add(LEFT.size() + " | " + RIGHT.size() + " CPS");
            case SPEED -> {
                lines.add(String.format("%.2f b/s", Stats.speed));
            }
            case COMBO -> lines.add(Stats.combo + " combo");
            case REACH -> lines.add(String.format("%.2f alcance", Stats.reach));
            case PVPINFO -> {
                lines.add("Combo " + Stats.combo);
                lines.add("CPS " + LEFT.size());
                lines.add(String.format("Alcance %.2f", Stats.reach));
            }
            case SATURATION -> lines.add(String.format("Saturacion %.1f", p.getHungerManager().getSaturationLevel()));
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
            case SERVER -> lines.add(mc.getCurrentServerEntry() == null ? "Un jugador" : mc.getCurrentServerEntry().address);
            case CLOCK -> lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern(m.flag("h24") ? "HH:mm" : "hh:mm a")));
            case MEMORY -> {
                Runtime r = Runtime.getRuntime();
                lines.add("RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB");
            }
            case BIOME -> {
                String name = mc.world == null ? "?" : mc.world.getBiome(p.getBlockPos()).getKey().map(k -> k.getValue().getPath()).orElse("?");
                lines.add("Bioma: " + name.replace('_', ' '));
            }
            case STOPWATCH -> {
                long ms = Stats.stopwatch();
                lines.add(String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
            }
            case PACKDISPLAY -> {
                int shown = 0;
                for (var prof : mc.getResourcePackManager().getEnabledProfiles()) {
                    String id = Compat.packId(prof);
                    if (id.equals("vanilla") || id.startsWith("fabric") || id.equals("bonthclient")) continue;
                    if (shown++ < 5) lines.add(prof.getDisplayName().getString());
                }
                if (lines.isEmpty() && editing) { lines.add("Bonth Pack"); lines.add("Faithful 32x"); }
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
            case EFFECTS -> {
                for (StatusEffectInstance e : p.getStatusEffects()) {
                    // El efecto de Fullbright es nuestro (infinito y sin icono): no se muestra.
                    if (Module.FULLBRIGHT.on() && e.isInfinite() && !e.shouldShowIcon()) continue;
                    String time = e.isInfinite() ? "\u221E" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
                    lines.add(Compat.effectName(e) + " " + (e.getAmplifier() + 1) + "  " + time);
                }
                if (lines.isEmpty() && editing) { lines.add("Speed II  1:30"); lines.add("Strength II  0:45"); }
            }
            default -> {}
        }
        if (lines.isEmpty()) return new int[]{0, 0};
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(s));
        w += 12;
        int h = lines.size() * 11 + 5;
        if (bg) {
            Draw.round(c, 0, 0, w, h, 4, 0x90101018);
            c.fill(0, 4, 2, h - 4, Config.color());
        }
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), 7, 4 + i * 11, col);
        return new int[]{w, h};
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
