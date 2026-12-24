package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MathHelper;
import org.lwjgl.input.Mouse;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

/** HUD de Bonth para 1.8.9: los mismos elementos y estilo que en las otras versiones. */
public final class Hud {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<Long>(), RIGHT = new ArrayDeque<Long>();
    private static final EnumMap<Module, int[]> LAST = new EnumMap<Module, int[]>(Module.class);

    private Hud() {}

    /** Clic registrado (desde el evento del raton): cuenta para el CPS. */
    public static void click(int button) {
        long now = System.currentTimeMillis();
        if (button == 0) LEFT.add(now); else if (button == 1) RIGHT.add(now);
    }

    private static void prune() {
        long now = System.currentTimeMillis();
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    public static int cps() { prune(); return LEFT.size(); }

    /** Fondo de un mod del HUD segun sus opciones y las globales de Ajustes (opacidad, esquinas redondas, borde). Con opacidad 0 queda transparente. */
    public static void panel(Module m, int w, int h, int r) {
        int a = (int) Math.round(m.num("bgalpha") * 2.55);
        int rr = Config.data.rounded ? r : 0;
        if (a > 0) { if (rr > 0) Draw.round(0, 0, w, h, rr, (a << 24) | 0x101018); else Draw.fill(0, 0, w, h, (a << 24) | 0x101018); }
        if (Config.data.border) Draw.border(0, 0, w, h, Draw.alpha(Config.color(), 0xC0));
    }

    public static void render(ScaledResolution sr) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.hideGUI) return;
        prune();
        LowHealth.render(mc, sr.getScaledWidth(), sr.getScaledHeight());
        if (mc.currentScreen instanceof HudEditorScreen) return;
        for (Module m : Module.values()) if (m.hud && m.on() && !(m == Module.SATURATION && !m.flag("text"))) draw(m, false, sr);
        if (Module.SATURATION.on()) saturationBar(mc, sr);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public static int[] draw(Module m, boolean editing, ScaledResolution sr) {
        float sc = (float) m.num("scale");
        Config.State st = m.state();
        int[] last = LAST.containsKey(m) ? LAST.get(m) : new int[]{20, 20};
        int x = Math.max(0, Math.min(st.x, sr.getScaledWidth() - Math.max(1, last[0]))), y = Math.max(0, Math.min(st.y, sr.getScaledHeight() - Math.max(1, last[1])));
        if (editing) { st.x = x; st.y = y; }
        if (m == Module.MEDIA) Media.at(x, y, sc, editing); // para poder tocarlo con el chat abierto
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(sc, sc, 1);
        int[] size = content(m, editing);
        GlStateManager.popMatrix();
        int[] out = new int[]{Math.round(size[0] * sc), Math.round(size[1] * sc)};
        if (out[0] > 0 && out[1] > 0) LAST.put(m, out);
        return out;
    }

    private static int textColor(Module m) { return Config.pick(m.num("color")); }

    private static void key(KeyBinding k, String label, int x, int y, int w, boolean bg) {
        boolean down = k.isKeyDown();
        if (down) Draw.round(x, y, w, 22, 4, Draw.alpha(Config.color(), 0xD0));
        else if (bg) Draw.round(x, y, w, 22, 4, 0x8C101012);
        if (!label.isEmpty()) Draw.text(label, x + (w - Draw.width(label)) / 2, y + 7, down ? 0xFF000000 | 0xFFFFFF : 0xFFFFFFFF);
    }

    private static int[] content(Module m, boolean editing) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP p = mc.thePlayer;
        boolean bg = m.flag("bg") && Config.data.background;
        int col = textColor(m);
        if (p == null) return new int[]{80, 16};
        if (m == Module.MEDIA) return Media.draw(m, editing, bg);
        if (m == Module.POTCOUNTER) {
            // Potion Counter: el icono de la pocion (o de la sopa) y cuantas llevas
            boolean soup = m.num("type") >= 0.5;
            int n = 0; ItemStack icon = null;
            for (ItemStack s : p.inventory.mainInventory) {
                if (s == null) continue;
                boolean ok;
                if (soup) ok = s.getItem() == Items.mushroom_stew;
                else {
                    ok = false;
                    if (s.getItem() instanceof net.minecraft.item.ItemPotion && net.minecraft.item.ItemPotion.isSplash(s.getMetadata())) {
                        java.util.List<PotionEffect> fx = ((net.minecraft.item.ItemPotion) s.getItem()).getEffects(s);
                        if (fx != null) for (PotionEffect e : fx) if (e.getPotionID() == Potion.heal.id) ok = true;
                    }
                }
                if (ok) { n += s.stackSize; if (icon == null) icon = s; }
            }
            if (icon == null) icon = soup ? new ItemStack(Items.mushroom_stew) : new ItemStack(Items.potionitem, 1, 16421);
            String txt = String.valueOf(n);
            int w = 26 + Draw.width(txt) + 6, h = 22;
            if (bg) panel(m, w, h, 4);
            Draw.item(icon, 5, 3, 1f);
            Draw.text(txt, 25, 7, col);
            return new int[]{w, h};
        }
        if (m == Module.KEYS) {
            key(mc.gameSettings.keyBindForward, "W", 24, 0, 22, bg);
            key(mc.gameSettings.keyBindLeft, "A", 0, 24, 22, bg);
            key(mc.gameSettings.keyBindBack, "S", 24, 24, 22, bg);
            key(mc.gameSettings.keyBindRight, "D", 48, 24, 22, bg);
            key(mc.gameSettings.keyBindAttack, "LMB", 0, 48, 34, bg);
            key(mc.gameSettings.keyBindUseItem, "RMB", 36, 48, 34, bg);
            if (m.flag("cps")) {
                String l = String.valueOf(LEFT.size()), r = String.valueOf(RIGHT.size());
                Draw.text(l, 17 - Draw.width(l) / 2, 59, 0xFFA8ACC0);
                Draw.text(r, 53 - Draw.width(r) / 2, 59, 0xFFA8ACC0);
            }
            key(mc.gameSettings.keyBindJump, "", 0, 72, 70, bg);
            Draw.fill(22, 81, 48, 83, mc.gameSettings.keyBindJump.isKeyDown() ? 0xFF000000 : 0xFFFFFFFF);
            return new int[]{70, 94};
        }
        if (m == Module.PACKDISPLAY) {
            // solo el texture pack que usas (el de mas prioridad): icono y nombre, sin descripcion
            List<ResourcePackRepository.Entry> on = mc.getResourcePackRepository().getRepositoryEntries();
            ResourcePackRepository.Entry e = on.isEmpty() ? null : on.get(on.size() - 1);
            if (e == null && !editing) return new int[]{0, 0};
            String name = e == null ? "Mi texture pack" : e.getResourcePackName().replaceAll("(?i)\\.zip$", "");
            int w = 32 + Draw.width(name) + 8, h = 30;
            if (bg) panel(m, w, h, 4);
            if (e != null) {
                try {
                    GlStateManager.enableBlend();
                    GlStateManager.color(1f, 1f, 1f, 1f);
                    e.bindTexturePackIcon(mc.getTextureManager());
                    Gui.drawModalRectWithCustomSizedTexture(3, 3, 0, 0, 24, 24, 24, 24);
                } catch (Throwable ignored) { }
            } else { Draw.round(3, 3, 24, 24, 3, 0xFF2D2D2F); Draw.text("?", 12, 11, 0xFFA8ACC0); }
            Draw.text(name, 32, 11, col);
            return new int[]{w, h};
        }
        if (m == Module.ARMOR) {
            boolean dur = m.flag("dur");
            int row = 0, w = 18;
            for (int i = 3; i >= 0; i--) {
                ItemStack s = p.inventory.armorInventory[i];
                if (s == null) continue;
                Draw.item(s, 0, row * 18, 1f);
                if (dur && s.getMaxDamage() > 0) { String d = String.valueOf(s.getMaxDamage() - s.getItemDamage()); Draw.text(d, 20, row * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); }
                row++;
            }
            if (row == 0 && editing) {
                ItemStack[] demo = {new ItemStack(Items.diamond_helmet), new ItemStack(Items.diamond_chestplate), new ItemStack(Items.diamond_leggings), new ItemStack(Items.diamond_boots)};
                int[] dv = {363, 528, 495, 429};
                for (int i = 0; i < 4; i++) { Draw.item(demo[i], 0, i * 18, 1f); if (dur) { String d = String.valueOf(dv[i]); Draw.text(d, 20, i * 18 + 5, col); w = Math.max(w, 22 + Draw.width(d)); } }
                return new int[]{w, 72};
            }
            return new int[]{w, Math.max(1, row) * 18};
        }
        if (m == Module.EFFECTS) return effects(mc, p, editing, bg, col);
        List<String> lines = new ArrayList<String>();
        switch (m) {
            case FPS: {
                int f = Minecraft.getDebugFPS();
                if (m.flag("perf")) col = f >= 100 ? 0xFF55FF55 : f >= 45 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(f + " FPS");
                break;
            }
            case COORDS: {
                int bx = MathHelper.floor_double(p.posX), by = MathHelper.floor_double(p.posY), bz = MathHelper.floor_double(p.posZ);
                lines.add(m.flag("dec") ? String.format(Locale.ROOT, "XYZ %.1f %.1f %.1f", p.posX, p.posY, p.posZ) : "XYZ " + bx + " " + by + " " + bz);
                if (m.flag("nether")) {
                    boolean inNether = p.dimension == -1;
                    lines.add(inNether ? "Overworld " + bx * 8 + " " + bz * 8 : "Nether " + bx / 8 + " " + bz / 8);
                }
                break;
            }
            case WAYPOINTS: {
                if (!m.flag("list")) break;
                String dim = Waypoints.dimension(mc);
                int max = (int) m.num("max");
                List<Config.Waypoint> near = new ArrayList<Config.Waypoint>();
                for (Config.Waypoint w : Config.data.waypoints) if (w.enabled && w.dim.equals(dim)) near.add(w);
                final EntityPlayerSP pp = p;
                java.util.Collections.sort(near, new java.util.Comparator<Config.Waypoint>() { public int compare(Config.Waypoint a, Config.Waypoint b) { return Double.compare(Waypoints.dist(pp, a), Waypoints.dist(pp, b)); } });
                for (int i = 0; i < Math.min(max, near.size()); i++) lines.add(near.get(i).name + "  " + (int) Waypoints.dist(p, near.get(i)) + "m");
                if (lines.isEmpty() && editing) { lines.add("Casa  120m"); lines.add("Mina  340m"); }
                break;
            }
            case YAWPITCH: {
                float yaw = MathHelper.wrapAngleTo180_float(p.rotationYaw);
                lines.add(m.flag("dec") ? String.format(Locale.ROOT, "Yaw %.1f  Pitch %.1f", yaw, p.rotationPitch) : "Yaw " + Math.round(yaw) + "  Pitch " + Math.round(p.rotationPitch));
                break;
            }
            case DIRECTION: lines.add("Mirando: " + Tr.facing(p.getHorizontalFacing().getName())); break;
            case PING: {
                int ms = Ping.ms();
                if (m.flag("quality")) col = ms < 80 ? 0xFF55FF55 : ms < 150 ? 0xFFFFFF55 : 0xFFFF5555;
                lines.add(ms + " ms");
                break;
            }
            case CPS: lines.add(LEFT.size() + " | " + RIGHT.size() + " CPS"); break;
            case SPEED: lines.add(m.num("unit") >= 0.5 ? String.format(Locale.ROOT, "%.1f km/h", Stats.speed * 3.6) : String.format(Locale.ROOT, "%.2f b/s", Stats.speed)); break;
            case COMBO: lines.add(Stats.combo + " " + Tr.t("combo")); break;
            case REACH: lines.add(String.format(Locale.ROOT, "%.2f alcance", Stats.reach)); break;
            case PVPINFO: lines.add("Combo " + Stats.combo); lines.add("CPS " + LEFT.size()); lines.add(String.format(Locale.ROOT, "Alcance %.2f", Stats.reach)); break;
            case SATURATION: if (m.flag("text")) lines.add(String.format(Locale.ROOT, "Saturacion %.1f", p.getFoodStats().getSaturationLevel())); break;
            case ITEMCOUNT: {
                ItemStack held = p.inventory.getCurrentItem();
                int total = 0;
                if (held != null) for (ItemStack s : p.inventory.mainInventory) if (s != null && s.getItem() == held.getItem() && s.getMetadata() == held.getMetadata()) total += s.stackSize;
                lines.add(held == null ? (editing ? "64x Diamond" : "0 items") : total + "x " + held.getDisplayName());
                break;
            }
            case DAYCOUNTER: lines.add("Dia " + (mc.theWorld == null ? 0 : mc.theWorld.getWorldTime() / 24000L)); break;
            case PLAYTIME: {
                long mins = Stats.joinedAt == 0 ? 0 : (System.currentTimeMillis() - Stats.joinedAt) / 60000;
                lines.add(String.format(Locale.ROOT, "%dh %02dm", mins / 60, mins % 60));
                break;
            }
            case TPS: lines.add(Pvp.tpsText()); break;
            case SERVER: lines.add(mc.getCurrentServerData() == null ? "Un jugador" : mc.getCurrentServerData().serverIP); break;
            case CLOCK: lines.add(new SimpleDateFormat(m.flag("h24") ? "HH:mm" : "hh:mm a").format(new Date())); break;
            case MEMORY: {
                Runtime r = Runtime.getRuntime();
                long mb = (r.totalMemory() - r.freeMemory()) / 1048576;
                lines.add("RAM " + (mb >= 1024 ? String.format(Locale.ROOT, "%.1f GB", mb / 1024.0) : mb + " MB"));
                break;
            }
            case BIOME: lines.add("Bioma: " + (mc.theWorld == null ? "?" : mc.theWorld.getBiomeGenForCoords(p.getPosition()).biomeName)); break;
            case STOPWATCH: {
                long ms = Stats.stopwatch();
                lines.add(String.format(Locale.ROOT, "%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10));
                break;
            }
            default: break;
        }
        if (lines.isEmpty()) return new int[]{0, 0};
        if (Config.data.brackets) for (int i = 0; i < lines.size(); i++) lines.set(i, "[" + lines.get(i) + "]");
        int w = 0;
        for (String s : lines) w = Math.max(w, Draw.width(s));
        w += 12;
        int h = lines.size() * 11 + 5;
        if (bg) panel(m, w, h, 4);
        for (int i = 0; i < lines.size(); i++) Draw.text(lines.get(i), 7, 4 + i * 11, col);
        return new int[]{w, h};
    }

    // ---- pociones (estilo Lunar, en vertical hacia abajo) ----
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
    private static String roman(int n) { return n >= 1 && n <= 10 ? ROMAN[n] : String.valueOf(n); }

    private static String clock(int ticks, boolean infinite) {
        if (infinite) return "**:**";
        int s = Math.max(0, ticks / 20);
        return s >= 3600 ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    private static int[] effects(Minecraft mc, EntityPlayerSP p, boolean editing, boolean bg, int col) {
        List<Object[]> rows = new ArrayList<Object[]>(); // {icono, nombre, tiempo, urgente}
        for (PotionEffect e : p.getActivePotionEffects()) {
            Potion pot = Potion.potionTypes[e.getPotionID()];
            if (pot == null) continue;
            boolean inf = e.getIsPotionDurationMax();
            rows.add(new Object[]{pot.hasStatusIcon() ? pot.getStatusIconIndex() : -1, I18n.format(pot.getName()) + (e.getAmplifier() > 0 ? " " + roman(e.getAmplifier() + 1) : ""), clock(e.getDuration(), inf), !inf && e.getDuration() <= 200});
        }
        if (rows.isEmpty() && editing) {
            rows.add(new Object[]{0, "Velocidad II", "1:30", false});
            rows.add(new Object[]{12, "Fuerza II", "0:45", false});
            rows.add(new Object[]{7, "Regeneracion", "0:08", true});
        }
        if (rows.isEmpty()) return new int[]{0, 0};
        int rowH = 30, w = 0;
        for (Object[] r : rows) w = Math.max(w, 34 + Math.max(Draw.width((String) r[1]), Draw.width((String) r[2])) + 8);
        boolean blink = (System.currentTimeMillis() / 400) % 2 == 0;
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            int y = i * rowH;
            if (bg) { Draw.round(0, y, w, rowH - 3, 5, 0x90101012); Draw.fill(0, y + 5, 2, y + rowH - 8, Config.color()); }
            int idx = (Integer) r[0];
            if (idx >= 0) {
                GlStateManager.color(1f, 1f, 1f, 1f);
                GlStateManager.enableBlend();
                mc.getTextureManager().bindTexture(new net.minecraft.util.ResourceLocation("textures/gui/container/inventory.png"));
                GlStateManager.pushMatrix();
                GlStateManager.translate(5, y + 2, 0);
                GlStateManager.scale(22f / 18f, 22f / 18f, 1f);
                new Gui().drawTexturedModalRect(0, 0, idx % 8 * 18, 198 + idx / 8 * 18, 18, 18);
                GlStateManager.popMatrix();
            }
            Draw.text((String) r[1], 33, y + 4, col);
            boolean urgent = (Boolean) r[3];
            Draw.text((String) r[2], 33, y + 15, urgent ? (blink ? 0xFFFF5555 : 0xFFB03030) : 0xFFA8ACC0);
        }
        return new int[]{w, rows.size() * rowH - 3};
    }

    // saturacion: una linea dorada por el borde de cada muslo de la comida (forma del muslo de 9x9)
    private static final String[] DRUM = {"..##.....", ".#gg#....", "#gggg#...", "#ggggg#..", ".#gggg#..", "..#ggg#..", "...###b##", "......#b#", "......##."};
    private static final boolean[][] EDGE = drumEdge();
    // el borde negro del muslo de Minecraft (carne arriba a la izquierda, hueso abajo a la derecha): ahi va la linea dorada
    private static boolean[][] drumEdge() {
        boolean[][] e = new boolean[9][9];
        for (int y = 0; y < 9; y++) for (int x = 0; x < 9; x++) e[y][x] = DRUM[y].charAt(x) == '#';
        return e;
    }

    private static void saturationBar(Minecraft mc, ScaledResolution sr) {
        if (mc.playerController == null || !mc.playerController.shouldDrawHUD()) return;
        float sat = mc.thePlayer.getFoodStats().getSaturationLevel();
        if (sat <= 0) return;
        int left = sr.getScaledWidth() / 2 + 82, y = sr.getScaledHeight() - 39; // encima de los muslos de la comida
        for (int i = 0; i < 10; i++) {
            float have = sat - i * 2;
            if (have <= 0) break;
            int col = (have >= 2 ? 0xFF000000 : 0x90000000) | 0xFFD21F; // media saturacion: la linea mas tenue
            int x = left - i * 8;
            for (int ry = 0; ry < 9; ry++) for (int rx = 0; rx < 9; ) {
                if (!EDGE[ry][rx]) { rx++; continue; }
                int e = rx; while (e < 9 && EDGE[ry][e]) e++;
                Gui.drawRect(x + rx, y + ry, x + e, y + ry + 1, col);
                rx = e;
            }
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
