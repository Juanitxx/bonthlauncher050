package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Menu de mods (Shift derecho): perfiles, filtros, tarjetas con opciones, ajustes y waypoints. */
public class ModMenuScreen extends BScreen {
    private static final int PW = 540, PH = 300, CX = 116, CW = 416;
    private static final String[] TABS = {"MODS", "COSMETICS", "EMOTES", "SETTINGS", "WAYPOINTS"};
    private static final String[] FILTERS = {"ALL", "NEW", "HUD", "SERVER", "VISUAL", "MECHANIC"};
    private static int tab = 0, filter = 0, scroll = 0;

    private record Entry(Module module, String locked) {}
    public static void openTab(int t) { tab = t; scroll = 0; }

    private final Screen parent;
    private Module editing;
    private String search = "";
    private boolean searchFocus;
    private KeyBinding waiting;
    private float sc = 1f, ox, oy;
    private DoubleConsumer dragSet;
    private double dragMin, dragMax, dragStep;
    private int dragX, dragW;

    public ModMenuScreen() { this(null); }
    public ModMenuScreen(Screen parent) { super("Bonth Client"); this.parent = parent; }

    // ---------- Dibujo ----------
    private void t(DrawContext c, String s, int x, int y, int color) { Draw.textShadow(c, s, x, y, color); }
    private void pbtn(DrawContext c, int mx, int my, int x, int y, int w, int h, String label, int base, Runnable r) { button(c, mx, my, x, y, w, h, label, base, r); }

    private void scissor(DrawContext c, int x1, int y1, int x2, int y2) {
        c.enableScissor((int) (ox + x1 * sc), (int) (oy + y1 * sc), (int) Math.ceil(ox + x2 * sc), (int) Math.ceil(oy + y2 * sc));
    }

    @Override
    public void render(DrawContext c, int mxs, int mys, float delta) {
        hits.clear();
        sc = Math.min(1f, Math.min((width - 8) / (float) PW, (height - 8) / (float) PH));
        ox = (width - PW * sc) / 2f; oy = (height - PH * sc) / 2f;
        int mx = (int) ((mxs - ox) / sc), my = (int) ((mys - oy) / sc);
        if (client.world == null) Draw.background(c, width, height); else c.fill(0, 0, width, height, 0x66000000);
        Compat.push(c, ox, oy, sc);

        Draw.round(c, 0, 0, PW, PH, 8, 0xD2101016);
        Draw.logo(c, 10, 7, 20);
        Draw.scaledText(c, "BONTH CLIENT", 36, 12, 1.0f, -1);
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            pbtn(c, mx, my, 140 + i * 68, 8, 64, 18, TABS[i], tab == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2E40, () -> { tab = ti; scroll = 0; editing = null; searchFocus = false; });
        }
        pbtn(c, mx, my, PW - 30, 8, 22, 18, "X", 0xFF4A2630, this::close);
        sidebar(c, mx, my);
        if (tab == 0) { if (editing == null) mods(c, mx, my); else options(c, mx, my); }
        else if (tab == 1) cosmetics(c, mx, my);
        else if (tab == 2) emotesTab(c, mx, my);
        else if (tab == 3) settings(c, mx, my);
        else waypoints(c, mx, my);
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) t(c, message, CX, PH - 11, 0xFFFFD166);
        Compat.pop(c);
    }

    private void sidebar(DrawContext c, int mx, int my) {
        t(c, "PERFILES", 8, 34, 0xFF8A8AA0);
        int y = 46;
        for (String name : new ArrayList<>(Config.data.profiles.keySet())) {
            if (y > 222) break;
            boolean on = name.equals(Config.data.profile);
            boolean hover = Draw.in(mx, my, 8, y, 100, 17);
            Draw.round(c, 8, y, 100, 17, 5, on ? 0xFF3A3F55 : hover ? 0xFF262A3A : 0xFF1B1E2A);
            if (on) c.fill(8, y + 4, 10, y + 13, Config.color());
            t(c, client.textRenderer.trimToWidth(name, 70), 16, y + 5, on ? -1 : 0xFFA8ACC0);
            hits.add(new Hit(8, y, on || name.equals("Default") ? 100 : 82, 17, () -> { Config.switchProfile(name); scroll = 0; }));
            if (!name.equals("Default")) pbtn(c, mx, my, 92, y, 16, 17, "x", 0xFF3A2228, () -> Config.deleteProfile(name));
            y += 20;
        }
        pbtn(c, mx, my, 8, 236, 48, 16, "COPIAR", 0xFF2A2E40, () -> { client.keyboard.setClipboard(Config.export()); say("Perfil copiado al portapapeles"); });
        pbtn(c, mx, my, 60, 236, 48, 16, "PEGAR", 0xFF2A2E40, () -> { String n = Config.importProfile(client.keyboard.getClipboard()); say(n == null ? "El portapapeles no tiene un perfil valido" : "Perfil importado: " + n); });
        pbtn(c, mx, my, 8, 256, 100, 16, "NUEVO PERFIL", 0xFF2A2E40, () -> say("Creado: " + Config.newProfile()));
        pbtn(c, mx, my, 8, 276, 100, 16, "EDITAR HUD", 0xFF3B63C4, () -> client.setScreen(new HudEditorScreen(this)));
    }

    // ---------- Mods ----------
    private List<Entry> entries() {
        List<Entry> out = new ArrayList<>();
        String q = search.toLowerCase();
        for (Module m : Module.values()) {
            if (!m.usable()) continue;
            boolean ok = switch (filter) {
                case 1 -> m.isNew;
                case 2 -> m.category == Module.Category.HUD;
                case 3 -> m.category == Module.Category.SERVER;
                case 4 -> m.category == Module.Category.VISUAL;
                case 5 -> m.category == Module.Category.MECHANIC;
                default -> true;
            };
            if (ok && (q.isEmpty() || m.label.toLowerCase().contains(q))) out.add(new Entry(m, null));
        }
        return out;
    }

    private void mods(DrawContext c, int mx, int my) {
        int x = CX;
        for (int i = 0; i < FILTERS.length; i++) {
            final int fi = i;
            int w = Draw.width(FILTERS[i]) + 12;
            pbtn(c, mx, my, x, 40, w, 16, FILTERS[i], filter == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A3350, () -> { filter = fi; scroll = 0; });
            x += w + 4;
        }
        int sx = x + 4, sw = CX + CW - sx;
        Draw.round(c, sx, 40, sw, 16, 5, searchFocus ? 0xFF1A1D2A : 0xFF0E1018);
        t(c, search.isEmpty() && !searchFocus ? "Buscar..." : search + (searchFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 6, 44, search.isEmpty() ? 0xFF6A6F80 : -1);
        hits.add(new Hit(sx, 40, sw, 16, () -> searchFocus = true));

        List<Entry> list = entries();
        int cw = 133, ch = 64, top = 62, bottom = PH - 8, view = bottom - top, rows = (list.size() + 2) / 3, content = rows * 72;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        scissor(c, CX, top, CX + CW, bottom);
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            int cx = CX + (i % 3) * 141, cy = top + (i / 3) * 72 - scroll;
            if (cy + ch < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, top), cw, ch) && my < bottom;
            Draw.round(c, cx, cy, cw, ch, 7, hover ? 0xFF222637 : 0xFF1A1D2A);
            if (e.module != null) card(c, mx, my, e.module, cx, cy, top, bottom);
            else {
                Draw.item(c, net.minecraft.item.Items.BARRIER, cx + 8, cy + 6, 1.5f);
                t(c, client.textRenderer.trimToWidth(e.locked, 90), cx + 38, cy + 14, 0xFF8A8FA3);
                Draw.round(c, cx + 6, cy + 48, 121, 12, 4, 0xFF5A5F70);
                t(c, "LOCKED", cx + 6 + (121 - Draw.width("LOCKED")) / 2, cy + 50, 0xFFD0D3E0);
            }
        }
        c.disableScissor();
        if (content > view) {
            int bar = Math.max(16, view * view / content), pos = top + (view - bar) * scroll / Math.max(1, content - view);
            c.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
        }
    }

    private void clipHit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
        int y1 = Math.max(y, top), y2 = Math.min(y + h, bottom);
        if (y2 - y1 > 0) hits.add(new Hit(x, y1, w, y2 - y1, r));
    }

    private void card(DrawContext c, int mx, int my, Module m, int cx, int cy, int top, int bottom) {
        Draw.item(c, m.icon, cx + 8, cy + 6, 1.5f);
        t(c, client.textRenderer.trimToWidth(m.label, 90), cx + 38, cy + 9, -1);
        if (m.isNew) t(c, "NEW", cx + 38, cy + 21, Config.color());
        // OPTIONS
        boolean oh = Draw.in(mx, my, cx + 6, cy + 32, 121, 13) && my >= top && my < bottom;
        Draw.round(c, cx + 6, cy + 32, 121, 13, 4, oh ? 0xFF3A4060 : 0xFF2C3148);
        t(c, "OPTIONS", cx + 6 + (121 - Draw.width("OPTIONS")) / 2, cy + 35, 0xFFD0D3E0);
        clipHit(cx + 6, cy + 32, 121, 13, top, bottom, () -> { editing = m; scroll = 0; });
        // Estado
        boolean on = m.on();
        Draw.round(c, cx + 6, cy + 48, 121, 13, 4, on ? 0xFF2BAA5E : 0xFFC0394D);
        String s = on ? "ENABLED" : "DISABLED";
        t(c, s, cx + 6 + (121 - Draw.width(s)) / 2, cy + 51, -1);
        clipHit(cx + 6, cy + 48, 121, 13, top, bottom, () -> m.state().enabled = !m.state().enabled);
        clipHit(cx, cy, cw(), 31, top, bottom, () -> m.state().enabled = !m.state().enabled);
    }
    private int cw() { return 133; }

    // ---------- Opciones de un mod ----------
    private void options(DrawContext c, int mx, int my) {
        Module m = editing;
        Draw.item(c, m.icon, CX, 38, 1.5f);
        t(c, m.label, CX + 30, 40, -1);
        t(c, client.textRenderer.trimToWidth(m.description, 300), CX + 30, 52, 0xFF8A8FA3);
        pbtn(c, mx, my, CX + CW - 56, 40, 56, 16, "< VOLVER", 0xFF2A3350, () -> editing = null);
        int top = 62, bottom = PH - 6;
        int y = top + 8 - scroll;
        scissor(c, CX, top, CX + CW + 4, bottom);
        if (m == Module.CROSSHAIR) y = crosshairPreview(c, mx, my, y, top, bottom);
        if (y >= top - 4 && y <= bottom - 14) toggleRow(c, mx, my, "Activado", y, m.on(), v -> m.state().enabled = v);
        y += 22;
        for (Module.Opt o : m.options) {
            String key = o.key;
            if (y < top - 4 || y > bottom - 14) { y += 22; continue; }
            switch (o.kind) {
                case TOGGLE -> toggleRow(c, mx, my, o.label, y, m.flag(key), v -> m.state().opts.put(key, v ? 1.0 : 0.0));
                case SLIDER -> sliderRow(c, mx, my, o.label, y, m.num(key), o.min, o.max, o.step, v -> m.state().opts.put(key, v));
                case COLOR -> swatchRow(c, mx, my, o.label, y, (int) m.num(key), i -> m.state().opts.put(key, (double) i));
                case CHOICE -> {
                    int idx = (int) m.num(key);
                    t(c, o.label, CX + 8, y + 4, 0xFFD0D3E0);
                    pbtn(c, mx, my, CX + 250, y, 110, 16, o.choices[Math.floorMod(idx, o.choices.length)], 0xFF2C3148, () -> m.state().opts.put(key, (double) ((idx + 1) % o.choices.length)));
                }
            }
            y += 22;
        }
        if (m.hud && y >= top - 4 && y <= bottom - 20) pbtn(c, mx, my, CX + 8, y + 4, 130, 16, "Reiniciar posicion", 0xFF2C3148, () -> { m.state().x = m.x; m.state().y = m.y; say("Posicion reiniciada"); });
        y += 26;
        c.disableScissor();
        optionsHeight = y + scroll - top;
        int view = bottom - top;
        if (optionsHeight > view) {
            scroll = Math.min(scroll, optionsHeight - view);
            int bar = Math.max(16, view * view / optionsHeight), pos = top + (view - bar) * scroll / Math.max(1, optionsHeight - view);
            c.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
        } else scroll = 0;
    }
    private int optionsHeight;

    /** Vista previa en vivo de la mira y ejemplos para elegir con un clic. Devuelve la y donde siguen las opciones. */
    private int crosshairPreview(DrawContext c, int mx, int my, int y, int top, int bottom) {
        int bx = CX + 8, bw = 84, bh = 64;
        if (y + bh >= top && y <= bottom) {
            Draw.round(c, bx, y, bw, bh, 6, 0xFF0E1018);
            for (int gx = 0; gx < bw; gx += 8) for (int gy = 0; gy < bh; gy += 8) if (((gx + gy) / 8) % 2 == 0) c.fill(bx + gx, y + gy, bx + Math.min(gx + 8, bw), y + Math.min(gy + 8, bh), 0xFF161A26);
            Crosshair.draw(c, bx + bw / 2, y + bh / 2, Crosshair.current());
            t(c, "Vista previa", bx + 12, y + bh + 3, 0xFF8A8FA3);
        }
        int px = CX + 102;
        t(c, "EJEMPLOS (clic para usar)", px, y - 2, 0xFF8A8AA0);
        for (int i = 0; i < Crosshair.PRESETS.length; i++) {
            Object[] pr = Crosshair.PRESETS[i];
            int cx = px + (i % 4) * 78, cy = y + 10 + (i / 4) * 40;
            if (cy + 36 < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, cy, 72, 36) && my >= top && my < bottom;
            Draw.round(c, cx, cy, 72, 36, 5, hover ? 0xFF2A2F44 : 0xFF1A1D2A);
            Crosshair.draw(c, cx + 36, cy + 13, Crosshair.of(pr));
            String nm = (String) pr[0];
            t(c, nm, cx + (72 - Draw.width(nm)) / 2, cy + 25, 0xFFC8CCDC);
            clipHit(cx, cy, 72, 36, top, bottom, () -> { Crosshair.apply(pr); Module.CROSSHAIR.state().enabled = true; say("Mira: " + nm); });
        }
        return y + bh + 18;
    }

    private void toggleRow(DrawContext c, int mx, int my, String label, int y, boolean value, java.util.function.Consumer<Boolean> set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        pbtn(c, mx, my, CX + 250, y, 60, 16, value ? "ON" : "OFF", value ? 0xFF2BAA5E : 0xFFC0394D, () -> set.accept(!value));
    }

    private void sliderRow(DrawContext c, int mx, int my, String label, int y, double value, double min, double max, double step, DoubleConsumer set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        int sx = CX + 250, sw = 110;
        double frac = (value - min) / Math.max(1e-9, max - min);
        Draw.round(c, sx, y + 6, sw, 4, 2, 0xFF3A3F55);
        Draw.round(c, sx, y + 6, Math.max(3, (int) (sw * frac)), 4, 2, Config.color());
        Draw.round(c, sx + (int) (sw * frac) - 3, y + 3, 6, 10, 3, 0xFFFFFFFF);
        t(c, step < 1 ? String.format("%.1f", value) : String.valueOf((int) Math.round(value)), sx + sw + 8, y + 4, 0xFFA8ACC0);
        hits.add(new Hit(sx - 4, y, sw + 8, 16, () -> { dragSet = set; dragMin = min; dragMax = max; dragStep = step; dragX = sx; dragW = sw; applyDrag(lastMouse); }));
    }

    private void swatchRow(DrawContext c, int mx, int my, String label, int y, int selected, java.util.function.IntConsumer set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        for (int i = 0; i < Config.COLORS.length; i++) {
            final int idx = i;
            int x = CX + 250 + i * 17;
            Draw.round(c, x, y + 1, 14, 14, 4, Config.COLORS[i]);
            if (i == selected) Draw.border(c, x - 2, y - 1, 18, 18, 0xFFFFFFFF);
            hits.add(new Hit(x, y + 1, 14, 14, () -> set.accept(idx)));
        }
    }

    // ---------- Ajustes ----------
    private void keyRow(DrawContext c, int mx, int my, String label, int y, KeyBinding key) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        String value = waiting == key ? "pulsa una tecla..." : key.getBoundKeyLocalizedText().getString();
        pbtn(c, mx, my, CX + 250, y, 110, 16, client.textRenderer.trimToWidth(value, 104), waiting == key ? Draw.alpha(Config.color(), 0xE0) : 0xFF2C3148, () -> waiting = key);
    }

    private void settings(DrawContext c, int mx, int my) {
        Config d = Config.data;
        int y = 42;
        swatchRow(c, mx, my, "Color principal", y, d.accent, i -> d.accent = i); y += 22;
        toggleRow(c, mx, my, "Fondo en el HUD", y, d.background, v -> d.background = v); y += 22;
        toggleRow(c, mx, my, "Sombra del texto", y, d.shadow, v -> d.shadow = v); y += 22;
        toggleRow(c, mx, my, "Musica del menu", y, d.music, v -> { d.music = v; if (!v) MenuMusic.stop(); }); y += 22;
        sliderRow(c, mx, my, "Volumen de la musica", y, d.musicVolume, 0, 1, 0.05, v -> { d.musicVolume = (float) v; MenuMusic.applyVolume(); }); y += 28;
        t(c, "TECLAS", CX + 8, y, 0xFF8A8AA0); y += 14;
        keyRow(c, mx, my, "Abrir menu", y, Bonth.menuKey); y += 20;
        keyRow(c, mx, my, "Zoom", y, Bonth.zoomKey); y += 20;
        keyRow(c, mx, my, "Free look", y, Bonth.lookKey); y += 20;
        keyRow(c, mx, my, "Cronometro", y, Bonth.stopwatchKey);
    }

    // ---------- Cosmeticos y emotes (de tu cuenta, via Bonth Launcher) ----------
    private int slotSel = 0;

    private void cosmetics(DrawContext c, int mx, int my) {
        Closet.reloadIfChanged();
        if (Closet.SLOTS.isEmpty()) { t(c, "Abre el juego desde Bonth Launcher para ver tus cosmeticos.", CX, 46, 0xFF8A8FA3); return; }
        slotSel = Math.max(0, Math.min(slotSel, Closet.SLOTS.size() - 1));
        int x = CX;
        for (int i = 0; i < Closet.SLOTS.size(); i++) {
            final int si = i;
            String nm = Closet.SLOTS.get(i).name().toUpperCase();
            int w = Draw.width(nm) + 12;
            pbtn(c, mx, my, x, 40, w, 16, nm, slotSel == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A3350, () -> { slotSel = si; scroll = 0; });
            x += w + 4;
        }
        String slot = Closet.SLOTS.get(slotSel).id();
        List<Closet.Item> list = new ArrayList<>();
        for (Closet.Item it : Closet.ITEMS) if (it.slot().equals(slot)) list.add(it);
        int top = 62, bottom = PH - 8, view = bottom - top, content = list.size() * 24;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        scissor(c, CX, top, CX + CW, bottom);
        for (int i = 0; i < list.size(); i++) {
            Closet.Item it = list.get(i);
            int y = top + i * 24 - scroll;
            if (y + 22 < top || y > bottom) continue;
            boolean on = it.id().equals(Closet.EQUIPPED.get(slot));
            Draw.round(c, CX, y, CW, 22, 6, on ? 0xFF22304A : 0xFF1A1D2A);
            t(c, client.textRenderer.trimToWidth(it.name(), 250), CX + 10, y + 7, -1);
            if (y >= top - 4 && y + 20 <= bottom) pbtn(c, mx, my, CX + CW - 84, y + 3, 78, 16, on ? "QUITAR" : "EQUIPAR", on ? 0xFFC0394D : 0xFF2BAA5E, () -> Closet.equip(slot, on ? "" : it.id()));
        }
        c.disableScissor();
        if (list.isEmpty()) t(c, "Nada en esta categoria todavia.", CX, 68, 0xFF8A8FA3);
    }

    private void emotesTab(DrawContext c, int mx, int my) {
        Closet.reloadIfChanged();
        if (Closet.EMOTES.isEmpty()) { t(c, "Abre el juego desde Bonth Launcher para ver tus emotes.", CX, 46, 0xFF8A8FA3); return; }
        t(c, "Rueda de emotes (tecla B): " + Closet.WHEEL.size() + "/8. Al usar un emote la camara pasa a free look.", CX, 44, 0xFFA8ACC0);
        int top = 62, bottom = PH - 8, view = bottom - top, content = Closet.EMOTES.size() * 24;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        scissor(c, CX, top, CX + CW, bottom);
        for (int i = 0; i < Closet.EMOTES.size(); i++) {
            Closet.Emo e = Closet.EMOTES.get(i);
            int y = top + i * 24 - scroll;
            if (y + 22 < top || y > bottom) continue;
            boolean in = Closet.WHEEL.contains(e.id());
            Draw.round(c, CX, y, CW, 22, 6, in ? 0xFF22304A : 0xFF1A1D2A);
            t(c, client.textRenderer.trimToWidth(e.name(), 200), CX + 10, y + 7, -1);
            if (y >= top - 4 && y + 20 <= bottom) {
                pbtn(c, mx, my, CX + CW - 84, y + 3, 78, 16, in ? "QUITAR" : "A LA RUEDA", in ? 0xFFC0394D : 0xFF2BAA5E, () -> Closet.toggleWheel(e.id()));
                Look.Emote le = Looks.mine.emote(e.id());
                if (le != null && client.player != null) pbtn(c, mx, my, CX + CW - 140, y + 3, 52, 16, "PROBAR", 0xFF3B63C4, () -> { Emotes.play(le); close(); });
            }
        }
        c.disableScissor();
    }

    // ---------- Waypoints ----------
    private void waypoints(DrawContext c, int mx, int my) {
        if (client.player != null) pbtn(c, mx, my, CX, 40, 130, 16, "+ ANADIR AQUI", Draw.alpha(Config.color(), 0xE0), () -> {
            String dim = client.world.getRegistryKey().getValue().toString();
            Config.data.waypoints.add(new Config.Waypoint("WP " + (Config.data.waypoints.size() + 1), dim, client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ()));
            say("Waypoint creado");
        });
        else t(c, "Entra a un mundo para anadir waypoints", CX, 44, 0xFF8A8FA3);
        t(c, "Activa el mod Waypoints para verlos en pantalla.", CX + 140, 44, 0xFF6A6F80);
        int top = 62, bottom = PH - 8, view = bottom - top, content = Config.data.waypoints.size() * 22;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        scissor(c, CX, top, CX + CW, bottom);
        for (int i = 0; i < Config.data.waypoints.size(); i++) {
            Config.Waypoint w = Config.data.waypoints.get(i);
            int y = top + i * 22 - scroll;
            if (y + 20 < top || y > bottom) continue;
            Draw.round(c, CX, y, CW, 20, 6, 0xFF1A1D2A);
            t(c, client.textRenderer.trimToWidth(w.name, 70), CX + 8, y + 6, -1);
            t(c, w.x + " " + w.y + " " + w.z, CX + 84, y + 6, 0xFFA8ACC0);
            t(c, w.dim.replace("minecraft:", ""), CX + 190, y + 6, 0xFF6A6F80);
            final int yy = y;
            boolean toggleVisible = yy >= top - 4 && yy + 16 <= bottom;
            if (toggleVisible) {
                pbtn(c, mx, my, CX + CW - 66, y + 2, 34, 16, w.enabled ? "ON" : "OFF", w.enabled ? 0xFF2BAA5E : 0xFFC0394D, () -> w.enabled = !w.enabled);
                pbtn(c, mx, my, CX + CW - 28, y + 2, 20, 16, "x", 0xFF4A2630, () -> Config.data.waypoints.remove(w));
            }
        }
        c.disableScissor();
    }

    // ---------- Entrada ----------
    private double lastMouse;

    private void applyDrag(double px) {
        if (dragSet == null) return;
        double f = Math.max(0, Math.min(1, (px - dragX) / dragW));
        double v = dragMin + f * (dragMax - dragMin);
        v = Math.round(v / dragStep) * dragStep;
        dragSet.accept(Math.max(dragMin, Math.min(dragMax, v)));
    }

    public boolean bClick(double mxs, double mys, int btn) {
        if (btn != 0) return false;
        double px = (mxs - ox) / sc, py = (mys - oy) / sc;
        lastMouse = px;
        searchFocus = false;
        waiting = waiting != null && Draw.in(px, py, CX + 250, 0, 110, PH) ? waiting : null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (Draw.in(px, py, h.x(), h.y(), h.w(), h.h())) { h.action().run(); Config.save(); return true; }
        }
        return true;
    }

    public boolean bDrag(double mxs, double mys, int btn, double dx, double dy) {
        if (dragSet != null) { applyDrag((mxs - ox) / sc); return true; }
        return false;
    }

    public boolean bRelease(double mxs, double mys, int btn) {
        if (dragSet != null) { dragSet = null; Config.save(); return true; }
        return false;
    }

    public boolean bScroll(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, scroll - (int) (vertical * 20));
        return true;
    }

    public boolean bChar(char chr, int mods) {
        if (searchFocus && search.length() < 20 && chr >= 32) { search += chr; scroll = 0; return true; }
        return false;
    }

    public boolean bKey(int keyCode, int scanCode, int modifiers) {
        if (waiting != null) {
            if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
                waiting.setBoundKey(Compat.keyOf(keyCode, scanCode));
                KeyBinding.updateKeysByCode();
                client.options.write();
            }
            waiting = null;
            return true;
        }
        if (searchFocus) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; }
            else if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) searchFocus = false;
            return true;
        }
        if (Compat.matches(Bonth.menuKey, keyCode, scanCode)) { close(); return true; }
        return false;
    }

    @Override public void close() { Config.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
