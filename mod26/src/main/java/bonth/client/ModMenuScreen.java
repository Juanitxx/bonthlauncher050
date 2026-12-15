package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Menu de mods (Shift derecho): perfiles, filtros, tarjetas con opciones, ajustes y waypoints. */
public class ModMenuScreen extends BScreen {
    private static final int PW = 540, PH = 300, CX = 116, CW = 416;
    private static final String[] TABS = {"MODS", "SETTINGS", "WAYPOINTS"};
    private static final String[] FILTERS = {"ALL", "NEW", "HUD", "SERVER", "VISUAL", "MECHANIC"};
    private static int tab = 0, filter = 0, scroll = 0;

    private record Entry(Module module, String locked) {}
    public static void openTab(int t) { tab = Math.min(t, 1); scroll = 0; }

    private final Screen parent;
    private Module editing;
    private String search = "";
    private boolean searchFocus, nickFocus;
    private KeyMapping waiting;
    private float sc = 1f, ox, oy;
    private DoubleConsumer dragSet;
    private double dragMin, dragMax, dragStep;
    private int dragX, dragW;

    public ModMenuScreen() { this(null); }
    public ModMenuScreen(Screen parent) { super("Bonth Client"); this.parent = parent; if (Social.ready() && System.currentTimeMillis() - Social.lastLoad > 15000) Social.refresh(); }
    private int chipX, chipY, chipW, chipH;

    // ---------- Dibujo ----------
    private void t(GuiGraphicsExtractor c, String s, int x, int y, int color) { Draw.textShadow(c, s, x, y, color); }
    private void pbtn(GuiGraphicsExtractor c, int mx, int my, int x, int y, int w, int h, String label, int base, Runnable r) { button(c, mx, my, x, y, w, h, label, base, r); }

    private void scissor(GuiGraphicsExtractor c, int x1, int y1, int x2, int y2) {
        Compat.scissor(c, ox, oy, sc, x1, y1, x2, y2);
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mxs, int mys, float delta) {
        flushPending();
        hits.clear();
        sc = Math.min(1f, Math.min((width - 8) / (float) PW, (height - 8) / (float) PH));
        ox = (width - PW * sc) / 2f; oy = (height - PH * sc) / 2f;
        int mx = (int) ((mxs - ox) / sc), my = (int) ((mys - oy) / sc);
        if (client.level == null) Draw.background(c, width, height); else c.fill(0, 0, width, height, 0x66000000);
        Compat.push(c, ox, oy, sc);

        Draw.round(c, 0, 0, PW, PH, 8, 0xD2101016);
        Draw.logo(c, 10, 7, 20);
        Draw.scaledText(c, "BONTH CLIENT", 36, 12, 1.0f, -1);
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            pbtn(c, mx, my, 140 + i * 82, 8, 78, 18, TABS[i], tab == i && ti < 2 ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2E40, () -> {
                if (ti == 2) { Bonth26.open(client, new WaypointScreen(this)); return; }
                tab = ti; scroll = 0; editing = null; searchFocus = false; nickFocus = false;
            });
        }
        pbtn(c, mx, my, 394, 8, 108, 18, undo == null ? "X APAGAR TODOS" : "DESHACER", undo == null ? 0xFF7A2230 : 0xFF2A5A8A, this::toggleAll);
        pbtn(c, mx, my, PW - 30, 8, 22, 18, "X", 0xFF4A2630, this::close);
        sidebar(c, mx, my);
        if (tab == 0) { if (editing == null) mods(c, mx, my); else options(c, mx, my); }
        else settings(c, mx, my);
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) t(c, message, CX, PH - 11, 0xFFFFD166);
        Compat.pop(c);
        profileChip(c, mxs, mys);
    }

    /** Arriba a la derecha: tu cabeza, tu nombre y tus amigos en linea. Abre el panel de amigos y chat. */
    private void profileChip(GuiGraphicsExtractor c, int mxs, int mys) {
        String me = Looks.myName.isEmpty() ? "Perfil" : Looks.myName;
        String sub = Social.loaded ? Social.online + Tr.t(" amigos en linea") : Tr.t("Amigos");
        int n = Social.unread();
        chipW = Math.max(Draw.width(me), Draw.width(sub)) + 40 + (n > 0 ? 18 : 0); chipH = 26; chipX = width - chipW - 6; chipY = 6;
        boolean hov = Draw.in(mxs, mys, chipX, chipY, chipW, chipH);
        Draw.round(c, chipX, chipY, chipW, chipH, 7, hov ? 0xF0262A3C : 0xE6141720);
        if (!Skins.head(c, me, chipX + 5, chipY + 5, 16)) c.fill(chipX + 5, chipY + 5, chipX + 21, chipY + 21, 0xFF2A2E40);
        Draw.textShadow(c, me, chipX + 27, chipY + 4, -1);
        Draw.text(c, sub, chipX + 27, chipY + 14, Social.online > 0 ? 0xFF2FD072 : 0xFF8A90A4);
        if (n > 0) { String u = n > 9 ? "9+" : String.valueOf(n); Draw.round(c, chipX + chipW - 18, chipY + 7, 13, 12, 6, Draw.alpha(Config.color(), 0xFF)); Draw.center(c, u, chipX + chipW - 11, chipY + 9, -1); }
    }

    /** Estado de los mods antes de apagarlos todos (para poder deshacer). */
    private java.util.Map<Module, Boolean> undo;

    private void toggleAll() {
        if (undo == null) {
            undo = new java.util.HashMap<>();
            for (Module m : Module.values()) { undo.put(m, m.state().enabled); m.state().enabled = false; }
            say("Todos los mods estan desactivados");
        } else {
            for (var e : undo.entrySet()) e.getKey().state().enabled = e.getValue();
            undo = null;
            say("Mods restaurados");
        }
    }

    private void sidebar(GuiGraphicsExtractor c, int mx, int my) {
        t(c, "PERFILES", 8, 34, 0xFF8A8AA0);
        int y = 46;
        for (String name : new ArrayList<>(Config.data.profiles.keySet())) {
            if (y > 222) break;
            boolean on = name.equals(Config.data.profile);
            boolean hover = Draw.in(mx, my, 8, y, 100, 17);
            Draw.round(c, 8, y, 100, 17, 5, on ? 0xFF3A3F55 : hover ? 0xFF262A3A : 0xFF1B1E2A);
            if (on) c.fill(8, y + 4, 10, y + 13, Config.color());
            t(c, Draw.trim(Tr.t(name), 70), 16, y + 5, on ? -1 : 0xFFA8ACC0);
            hits.add(new Hit(8, y, on || name.equals("Default") ? 100 : 82, 17, () -> { Config.switchProfile(name); scroll = 0; }));
            if (!name.equals("Default")) pbtn(c, mx, my, 92, y, 16, 17, "x", 0xFF3A2228, () -> Config.deleteProfile(name));
            y += 20;
        }
        pbtn(c, mx, my, 8, 236, 48, 16, "COPIAR", 0xFF2A2E40, () -> { Compat.setClipboard(client, Config.export()); say("Perfil copiado al portapapeles"); });
        pbtn(c, mx, my, 60, 236, 48, 16, "PEGAR", 0xFF2A2E40, () -> { String n = Config.importProfile(Compat.clipboard(client)); say(n == null ? "El portapapeles no tiene un perfil valido" : "Perfil importado: " + n); });
        pbtn(c, mx, my, 8, 256, 100, 16, "NUEVO PERFIL", 0xFF2A2E40, () -> say("Creado: " + Config.newProfile()));
        pbtn(c, mx, my, 8, 276, 100, 16, "EDITAR HUD", 0xFF3B63C4, () -> Bonth26.open(client, new HudEditorScreen(this)));
    }

    // ---------- Mods ----------
    /** Busca en el idioma que se ve en pantalla, en el nombre original y en la descripcion (sin acentos ni mayusculas). */
    private static String norm(String x) { return x == null ? "" : java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(); }
    private static boolean matches(Module m, String q) {
        String n = norm(q).trim();
        return norm(Tr.t(m.label)).contains(n) || norm(m.label).contains(n) || norm(Tr.t(m.description)).contains(n) || norm(m.description).contains(n);
    }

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
            if (ok && (q.isEmpty() || matches(m, q))) out.add(new Entry(m, null));
        }
        return out;
    }

    private void mods(GuiGraphicsExtractor c, int mx, int my) {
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
        int cw = 133, ch = 88, top = 62, bottom = PH - 8, view = bottom - top, rows = (list.size() + 2) / 3, content = rows * 96;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        scissor(c, CX, top, CX + CW, bottom);
        for (int i = 0; i < list.size(); i++) {
            Entry e = list.get(i);
            int cx = CX + (i % 3) * 141, cy = top + (i / 3) * 96 - scroll;
            if (cy + ch < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, top), cw, ch) && my < bottom;
            Draw.round(c, cx, cy, cw, ch, 7, hover ? 0xFF222637 : 0xFF1A1D2A);
            if (e.module != null) card(c, mx, my, e.module, cx, cy, top, bottom);
            else {
                Draw.round(c, cx + 49, cy + 6, 35, 35, 10, 0xFF11141E);
                Draw.item(c, net.minecraft.world.item.Items.BARRIER, cx + 49 + 5, cy + 6 + 5, 1.5f);
                String lk = Draw.trim(Tr.t(e.locked), 121);
                t(c, lk, cx + (133 - Draw.width(lk)) / 2, cy + 46, 0xFF8A8FA3);
                Draw.round(c, cx + 6, cy + 74, 121, 11, 4, 0xFF5A5F70);
                t(c, "LOCKED", cx + 6 + (121 - Draw.width("LOCKED")) / 2, cy + 76, 0xFFD0D3E0);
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

    private void card(GuiGraphicsExtractor c, int mx, int my, Module m, int cx, int cy, int top, int bottom) {
        boolean on = m.on();
        // Simbolo grande y centrado sobre una chapa redonda, con el nombre debajo (estilo Lunar).
        Draw.round(c, cx + 49, cy + 6, 35, 35, 10, 0xFF11141E);
        Draw.item(c, m.icon, cx + 49 + (35 - 24) / 2, cy + 6 + (35 - 24) / 2, 1.5f);
        String nm = Draw.trim(Tr.t(m.label), 121);
        t(c, nm, cx + (133 - Draw.width(nm)) / 2, cy + 46, -1);
        if (m.isNew) { Draw.round(c, cx + 5, cy + 5, 24, 11, 4, Config.color()); t(c, "NEW", cx + 5 + (24 - Draw.width("NEW")) / 2, cy + 7, -1); }
        clipHit(cx, cy, 133, 58, top, bottom, () -> m.state().enabled = !m.state().enabled);
        // OPTIONS + engranaje
        boolean oh = Draw.in(mx, my, cx + 6, cy + 58, 94, 13) && my >= top && my < bottom;
        Draw.round(c, cx + 6, cy + 58, 94, 13, 4, oh ? 0xFF3A4060 : 0xFF2C3148);
        t(c, "OPTIONS", cx + 6 + (94 - Draw.width("OPTIONS")) / 2, cy + 61, 0xFFD0D3E0);
        clipHit(cx + 6, cy + 58, 94, 13, top, bottom, () -> { editing = m; scroll = 0; });
        boolean gh = Draw.in(mx, my, cx + 104, cy + 58, 23, 13) && my >= top && my < bottom;
        Draw.round(c, cx + 104, cy + 58, 23, 13, 4, gh ? 0xFF3A4060 : 0xFF2C3148);
        Icons.gear(c, cx + 104 + (23 - 9) / 2, cy + 58 + 2, 9, 0xFFD0D3E0);
        clipHit(cx + 104, cy + 58, 23, 13, top, bottom, () -> { editing = m; scroll = 0; });
        // Estado
        Draw.round(c, cx + 6, cy + 74, 121, 11, 4, on ? 0xFF2BAA5E : 0xFFC0394D);
        String s = on ? "ENABLED" : "DISABLED";
        t(c, s, cx + 6 + (121 - Draw.width(s)) / 2, cy + 76, -1);
        clipHit(cx + 6, cy + 74, 121, 11, top, bottom, () -> m.state().enabled = !m.state().enabled);
    }
    private int cw() { return 133; }

    // ---------- Opciones de un mod ----------
    private void options(GuiGraphicsExtractor c, int mx, int my) {
        Module m = editing;
        Draw.item(c, m.icon, CX, 38, 1.5f);
        t(c, m.label, CX + 30, 40, -1);
        t(c, Draw.trim(Tr.t(m.description), 300), CX + 30, 52, 0xFF8A8FA3);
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
                case KEY -> { KeyMapping kb = Bonth.binding(key); if (kb != null) keyRow(c, mx, my, o.label, y, kb); }
                case CHOICE -> {
                    int idx = (int) m.num(key);
                    t(c, o.label, CX + 8, y + 4, 0xFFD0D3E0);
                    pbtn(c, mx, my, CX + 250, y, 110, 16, o.choices[Math.floorMod(idx, o.choices.length)], 0xFF2C3148, () -> m.state().opts.put(key, (double) ((idx + 1) % o.choices.length)));
                }
            }
            y += 22;
        }
        if (m == Module.NICKHIDER && y >= top - 4 && y <= bottom - 14) {
            t(c, "Nick falso", CX + 8, y + 4, 0xFFD0D3E0);
            String shown = Config.data.nick + (nickFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
            pbtn(c, mx, my, CX + 250, y, 110, 16, Draw.trim(shown, 104), nickFocus ? Draw.alpha(Config.color(), 0xE0) : 0xFF2C3148, () -> { nickFocus = true; searchFocus = false; });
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
    private int crosshairPreview(GuiGraphicsExtractor c, int mx, int my, int y, int top, int bottom) {
        int bx = CX + 8, bw = 84, bh = 64;
        if (y + bh >= top && y <= bottom) {
            Draw.round(c, bx, y, bw, bh, 6, 0xFF0E1018);
            for (int gx = 0; gx < bw; gx += 8) for (int gy = 0; gy < bh; gy += 8) if (((gx + gy) / 8) % 2 == 0) c.fill(bx + gx, y + gy, bx + Math.min(gx + 8, bw), y + Math.min(gy + 8, bh), 0xFF161A26);
            Crosshair.draw(c, bx + bw / 2, y + bh / 2, Crosshair.current());
            t(c, "Vista previa", bx + 12, y + bh + 3, 0xFF8A8FA3);
        }
        if (y + bh + 16 >= top && y + bh + 32 <= bottom) pbtn(c, mx, my, bx, y + bh + 15, bw, 16, "Dibujar mira", Draw.alpha(Config.color(), 0xE0), () -> Bonth26.open(client, new CrosshairEditorScreen(this)));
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
        int rows = (Crosshair.PRESETS.length + 3) / 4;
        return y + Math.max(bh + 38, 12 + rows * 40 + 10);
    }

    private void toggleRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, boolean value, java.util.function.Consumer<Boolean> set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        pbtn(c, mx, my, CX + 250, y, 60, 16, value ? "ON" : "OFF", value ? 0xFF2BAA5E : 0xFFC0394D, () -> set.accept(!value));
    }

    private void sliderRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, double value, double min, double max, double step, DoubleConsumer set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        int sx = CX + 250, sw = 110;
        double frac = (value - min) / Math.max(1e-9, max - min);
        Draw.round(c, sx, y + 6, sw, 4, 2, 0xFF3A3F55);
        Draw.round(c, sx, y + 6, Math.max(3, (int) (sw * frac)), 4, 2, Config.color());
        Draw.round(c, sx + (int) (sw * frac) - 3, y + 3, 6, 10, 3, 0xFFFFFFFF);
        t(c, step < 1 ? String.format("%.1f", value) : String.valueOf((int) Math.round(value)), sx + sw + 8, y + 4, 0xFFA8ACC0);
        hits.add(new Hit(sx - 4, y, sw + 8, 16, () -> { dragSet = set; dragMin = min; dragMax = max; dragStep = step; dragX = sx; dragW = sw; applyDrag(lastMouse); }));
    }

    private void swatchRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, int selected, java.util.function.IntConsumer set) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        for (int i = 0; i < Config.COLORS.length; i++) {
            final int idx = i;
            int x = CX + 250 + i * 17;
            Draw.round(c, x, y + 1, 14, 14, 4, Config.COLORS[i]);
            if (i == selected) Draw.border(c, x - 2, y - 1, 18, 18, 0xFFFFFFFF);
            hits.add(new Hit(x, y + 1, 14, 14, () -> set.accept(idx)));
        }
        // ultimo cuadro: color propio con el selector completo (cuadro, tono, HEX)
        int x = CX + 250 + Config.COLORS.length * 17;
        boolean own = selected >= 0x1000000;
        int cur = Config.pick(selected);
        if (own) Draw.round(c, x, y + 1, 14, 14, 4, cur);
        else for (int k = 0; k < 7; k++) c.fill(x + 2 * k, y + 1, x + 2 * k + 2, y + 15, 0xFF000000 | ColorPickerScreen.hsv(k / 7f, 0.8f, 1));
        Draw.border(c, x, y + 1, 14, 14, own ? 0xFFFFFFFF : 0x80FFFFFF);
        if (own) Draw.border(c, x - 2, y - 1, 18, 18, 0xFFFFFFFF);
        hits.add(new Hit(x, y + 1, 14, 14, () -> Bonth26.open(client, new ColorPickerScreen(this, label, cur, rgb -> { set.accept(Config.custom(rgb)); Config.save(); }))));
    }

    // ---------- Ajustes ----------
    private void keyRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, KeyMapping key) {
        t(c, label, CX + 8, y + 4, 0xFFD0D3E0);
        String value = waiting == key ? "pulsa una tecla..." : R26.keyName(key, "?");
        pbtn(c, mx, my, CX + 250, y, 110, 16, Draw.trim(value, 104), waiting == key ? Draw.alpha(Config.color(), 0xE0) : 0xFF2C3148, () -> waiting = key);
    }

    private int settingsHeight;
    private void settings(GuiGraphicsExtractor c, int mx, int my) {
        Config d = Config.data;
        final int top = 40, bottom = PH - 6;
        int y = 42 - scroll;
        scissor(c, CX, top, CX + CW + 4, bottom);
        // solo se dibujan (y se pueden pulsar) las filas que se ven: la lista ya no se sale del panel, se desplaza con la rueda
        if (y >= top - 4 && y <= bottom - 16) swatchRow(c, mx, my, "Color principal", y, d.accent, i -> d.accent = i); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Fondo en el HUD", y, d.background, v -> d.background = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Sombra del texto", y, d.shadow, v -> d.shadow = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Musica del menu", y, d.music, v -> { d.music = v; if (!v) MenuMusic.stop(); }); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Ver mis accesorios", y, d.ownAcc, v -> d.ownAcc = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Ver accesorios de otros jugadores", y, d.othersAcc, v -> d.othersAcc = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) sliderRow(c, mx, my, "Volumen de la musica", y, d.musicVolume, 0, 1, 0.05, v -> { d.musicVolume = (float) v; MenuMusic.applyVolume(); }); y += 28;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Notificaciones de mensajes", y, d.msgNotify, v -> d.msgNotify = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(c, mx, my, "Sonido de los emotes", y, d.emoteSound, v -> { d.emoteSound = v; if (!v) EmoteSound.stopAll(); }); y += 22;
        if (y >= top - 4 && y <= bottom - 16) sliderRow(c, mx, my, "Volumen de los emotes", y, d.emoteVolume, 0, 1, 0.05, v -> d.emoteVolume = (float) v); y += 28;
        if (y >= top - 4 && y <= bottom - 14) t(c, "TECLAS", CX + 8, y, 0xFF8A8AA0); y += 14;
        if (y >= top - 4 && y <= bottom - 16) keyRow(c, mx, my, "Abrir este menu", y, Bonth.menuKey); y += 20;
        if (y >= top - 4 && y <= bottom - 16) keyRow(c, mx, my, "Rueda de emotes", y, Bonth.emoteKey); y += 20;
        c.disableScissor();
        settingsHeight = y + scroll - top + 6;
        int view = bottom - top;
        if (settingsHeight > view) {
            scroll = Math.min(scroll, settingsHeight - view);
            int bar = Math.max(16, view * view / settingsHeight), pos = top + (view - bar) * scroll / Math.max(1, settingsHeight - view);
            c.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
        } else scroll = 0;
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
        if (Draw.in(mxs, mys, chipX, chipY, chipW, chipH)) { Config.save(); Bonth26.open(client, new SocialScreen(this)); return true; }
        double px = (mxs - ox) / sc, py = (mys - oy) / sc;
        lastMouse = px;
        searchFocus = false; nickFocus = false;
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

    // En 26.3 (SDL) la ventana no siempre manda letras escritas a una pantalla sin caja de texto de Minecraft: si llega la tecla
    // pero no la letra, se escribe a partir de la tecla (si la letra si llega, se usa esa y no se duplica).
    private char pendingChar; private long pendingAt;
    private static char keyChar(int k, int mods) {
        boolean shift = (mods & 1) != 0;
        if (k >= InputConstants.KEY_A && k <= InputConstants.KEY_Z) { char c = (char) ('a' + (k - InputConstants.KEY_A)); return shift ? Character.toUpperCase(c) : c; }
        if (k >= InputConstants.KEY_0 && k <= InputConstants.KEY_9) return (char) ('0' + (k - InputConstants.KEY_0));
        if (k == InputConstants.KEY_SPACE) return ' ';
        if (k == InputConstants.KEY_MINUS) return shift ? '_' : '-';
        return 0;
    }
    private void flushPending() {
        if (pendingChar != 0 && System.currentTimeMillis() - pendingAt > 80) { char c = pendingChar; pendingChar = 0; typeChar(c); }
    }
    private boolean typeChar(char chr) {
        if (nickFocus) { if (Config.data.nick.length() < 16 && chr > 32 && chr != 127) Config.data.nick += chr; return true; }
        if (searchFocus && search.length() < 20 && chr >= 32) { search += chr; scroll = 0; return true; }
        return false;
    }

    public boolean bChar(char chr, int mods) {
        pendingChar = 0;
        if (nickFocus) { if (Config.data.nick.length() < 16 && chr > 32 && chr != 127) Config.data.nick += chr; return true; }
        if (searchFocus && search.length() < 20 && chr >= 32) { search += chr; scroll = 0; return true; }
        return false;
    }

    public boolean bKey(int keyCode, int scanCode, int modifiers) {
        if (waiting != null) {
            if (keyCode != InputConstants.KEY_ESCAPE) {
                Compat.rebind(client, waiting, keyCode, scanCode);
            }
            waiting = null;
            return true;
        }
        if (nickFocus) {
            if (keyCode == InputConstants.KEY_BACKSPACE && !Config.data.nick.isEmpty()) Config.data.nick = Config.data.nick.substring(0, Config.data.nick.length() - 1);
            else if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_RETURN) { nickFocus = false; Config.save(); }
            return true;
        }
        if ((searchFocus || nickFocus) && keyChar(keyCode, modifiers) != 0) { flushPending(); pendingChar = keyChar(keyCode, modifiers); pendingAt = System.currentTimeMillis(); return true; }
        if (searchFocus) {
            if (keyCode == InputConstants.KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; }
            else if (keyCode == InputConstants.KEY_ESCAPE || keyCode == InputConstants.KEY_RETURN) searchFocus = false;
            return true;
        }
        if (Compat.matches(Bonth.menuKey, keyCode, scanCode)) { close(); return true; }
        return false;
    }

    @Override public void close() { Config.save(); Bonth26.open(client, parent); }
    @Override public boolean shouldPause() { return false; }
}
