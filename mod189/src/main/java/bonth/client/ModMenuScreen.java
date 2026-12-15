package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Menu de mods (desde Shift derecho): perfiles, filtros, tarjetas con opciones y ajustes. Igual que en las otras versiones. */
public class ModMenuScreen extends BScreen {
    private static final int PW = 540, PH = 300, CX = 116, CW = 416;
    private static final String[] TABS = {"MODS", "SETTINGS"};
    private static final String[] FILTERS = {"ALL", "NEW", "HUD", "SERVER", "VISUAL", "MECHANIC"};
    private static int tab = 0, filter = 0, scroll = 0;

    private final GuiScreen parent;
    private Module editing;
    private String search = "";
    private boolean searchFocus, nickFocus;
    private KeyBinding waiting;
    private Map<Module, Boolean> undo;
    // slider que se esta arrastrando
    private java.util.function.DoubleConsumer dragSet;
    private double dragMin, dragMax, dragStep;
    private int dragX, dragW, optionsHeight, settingsHeight;

    public ModMenuScreen(GuiScreen parent) { this.parent = parent; if (Social.ready() && System.currentTimeMillis() - Social.lastLoad > 15000) Social.refresh(); }
    private int chipX, chipY, chipW, chipH;

    /** Arriba a la derecha: tu cabeza, tu nombre y tus amigos en linea. Abre el panel de amigos y chat. */
    private void profileChip(int mxs, int mys) {
        String me = Looks.myName.isEmpty() ? Accounts.current() : Looks.myName;
        String sub = Social.loaded ? Social.online + Tr.t(" amigos en linea") : Tr.t("Amigos");
        int n = Social.unread();
        chipW = Math.max(Draw.width(me), Draw.width(sub)) + 40 + (n > 0 ? 18 : 0); chipH = 26; chipX = width - chipW - 6; chipY = 6;
        boolean hov = Draw.in(mxs, mys, chipX, chipY, chipW, chipH);
        Draw.round(chipX, chipY, chipW, chipH, 7, hov ? 0xF0262A3C : 0xE6141720);
        if (!Skins.head(me, chipX + 5, chipY + 5, 16)) Draw.fill(chipX + 5, chipY + 5, chipX + 21, chipY + 21, 0xFF2A2E40);
        Draw.textShadow(me, chipX + 27, chipY + 4, -1);
        Draw.text(sub, chipX + 27, chipY + 14, Social.online > 0 ? 0xFF2FD072 : 0xFF8A90A4);
        if (n > 0) { String u = n > 9 ? "9+" : String.valueOf(n); Draw.round(chipX + chipW - 18, chipY + 7, 13, 12, 6, Config.color()); Draw.center(u, chipX + chipW - 11, chipY + 9, -1); }
    }

    private void t(String s, int x, int y, int color) { Draw.textShadow(s, x, y, color); }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        hits.clear();
        if (mc.theWorld == null) Draw.background(width, height); else Draw.fill(0, 0, width, height, 0x66000000);
        beginPanel(PW, PH);
        int mx = px(mxs), my = py(mys);
        Draw.round(0, 0, PW, PH, 8, 0xD2101016);
        Draw.logo(10, 7, 20);
        Draw.scaledText("BONTH CLIENT", 36, 12, 1.0f, -1);
        for (int i = 0; i < TABS.length; i++) {
            final int ti = i;
            button(mx, my, 140 + i * 82, 8, 78, 18, TABS[i], tab == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2E40, () -> { tab = ti; scroll = 0; editing = null; searchFocus = false; nickFocus = false; });
        }
        button(mx, my, 394, 8, 108, 18, undo == null ? "X APAGAR TODOS" : "DESHACER", undo == null ? 0xFF7A2230 : 0xFF2A5A8A, this::toggleAll);
        button(mx, my, PW - 30, 8, 22, 18, "X", 0xFF4A2630, () -> mc.displayGuiScreen(parent));
        sidebar(mx, my);
        if (tab == 0) { if (editing == null) mods(mx, my); else options(mx, my); }
        else settings(mx, my);
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) t(message, CX, PH - 11, 0xFFFFD166);
        endPanel();
        profileChip(mxs, mys);
    }

    private void toggleAll() {
        if (undo == null) {
            undo = new HashMap<Module, Boolean>();
            for (Module m : Module.values()) { undo.put(m, m.state().enabled); m.state().enabled = false; }
            say("Todos los mods estan desactivados");
        } else {
            for (Map.Entry<Module, Boolean> e : undo.entrySet()) e.getKey().state().enabled = e.getValue();
            undo = null;
            say("Mods restaurados");
        }
    }

    private void sidebar(int mx, int my) {
        t("PERFILES", 8, 34, 0xFF8A8AA0);
        int y = 46;
        for (final String name : new ArrayList<String>(Config.data.profiles.keySet())) {
            if (y > 222) break;
            boolean on = name.equals(Config.data.profile);
            boolean hover = Draw.in(mx, my, 8, y, 100, 17);
            Draw.round(8, y, 100, 17, 5, on ? 0xFF3A3F55 : hover ? 0xFF262A3A : 0xFF1B1E2A);
            if (on) Draw.fill(8, y + 4, 10, y + 13, Config.color());
            t(Draw.trim(name, 70), 16, y + 5, on ? -1 : 0xFFA8ACC0);
            hits.add(new Hit(8, y, on || name.equals("Default") ? 100 : 82, 17, () -> { Config.switchProfile(name); scroll = 0; }));
            if (!name.equals("Default")) button(mx, my, 92, y, 16, 17, "x", 0xFF3A2228, () -> Config.deleteProfile(name));
            y += 20;
        }
        button(mx, my, 8, 236, 48, 16, "COPIAR", 0xFF2A2E40, () -> { GuiScreen.setClipboardString(Config.export()); say("Perfil copiado al portapapeles"); });
        button(mx, my, 60, 236, 48, 16, "PEGAR", 0xFF2A2E40, () -> { String n = Config.importProfile(GuiScreen.getClipboardString()); say(n == null ? "El portapapeles no tiene un perfil valido" : "Perfil importado: " + n); });
        button(mx, my, 8, 256, 100, 16, "NUEVO PERFIL", 0xFF2A2E40, () -> say("Creado: " + Config.newProfile()));
        button(mx, my, 8, 276, 100, 16, "EDITAR HUD", 0xFF3B63C4, () -> mc.displayGuiScreen(new HudEditorScreen(this)));
    }

    // ---------- Mods ----------
    private static String norm(String x) { return x == null ? "" : java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(); }
    private static boolean matches(Module m, String q) {
        String n = norm(q).trim();
        return norm(Tr.t(m.label)).contains(n) || norm(m.label).contains(n) || norm(Tr.t(m.description)).contains(n) || norm(m.description).contains(n);
    }

    private List<Module> entries() {
        List<Module> out = new ArrayList<Module>();
        for (Module m : Module.values()) {
            boolean ok;
            switch (filter) {
                case 1: ok = m.isNew; break;
                case 2: ok = m.category == Module.Category.HUD; break;
                case 3: ok = m.category == Module.Category.SERVER; break;
                case 4: ok = m.category == Module.Category.VISUAL; break;
                case 5: ok = m.category == Module.Category.MECHANIC; break;
                default: ok = true;
            }
            if (ok && (search.isEmpty() || matches(m, search))) out.add(m);
        }
        return out;
    }

    private void clipHit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
        int y1 = Math.max(y, top), y2 = Math.min(y + h, bottom);
        if (y2 - y1 > 0) hits.add(new Hit(x, y1, w, y2 - y1, r));
    }

    private void mods(int mx, int my) {
        int x = CX;
        for (int i = 0; i < FILTERS.length; i++) {
            final int fi = i;
            int w = Draw.width(FILTERS[i]) + 12;
            button(mx, my, x, 40, w, 16, FILTERS[i], filter == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A3350, () -> { filter = fi; scroll = 0; });
            x += w + 4;
        }
        int sx = x + 4, sw = CX + CW - sx;
        Draw.round(sx, 40, sw, 16, 5, searchFocus ? 0xFF1A1D2A : 0xFF0E1018);
        t(search.isEmpty() && !searchFocus ? "Buscar..." : search + (searchFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 6, 44, search.isEmpty() ? 0xFF6A6F80 : -1);
        hits.add(new Hit(sx, 40, sw, 16, () -> searchFocus = true));

        List<Module> list = entries();
        int cw = 133, ch = 88, top = 62, bottom = PH - 8, view = bottom - top, rows = (list.size() + 2) / 3, content = rows * 96;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        clip(CX, top, CX + CW, bottom);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = CX + (i % 3) * 141, cy = top + (i / 3) * 96 - scroll;
            if (cy + ch < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, top), cw, ch) && my < bottom;
            Draw.round(cx, cy, cw, ch, 7, hover ? 0xFF222637 : 0xFF1A1D2A);
            card(mx, my, m, cx, cy, top, bottom);
        }
        Draw.noScissor();
        if (content > view) {
            int bar = Math.max(16, view * view / content), pos = top + (view - bar) * scroll / Math.max(1, content - view);
            Draw.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
        }
    }

    private void card(int mx, int my, final Module m, int cx, int cy, int top, int bottom) {
        boolean on = m.on();
        Draw.round(cx + 49, cy + 6, 35, 35, 10, 0xFF11141E);
        Draw.item(m.icon, cx + 49 + (35 - 24) / 2, cy + 6 + (35 - 24) / 2, 1.5f);
        String nm = Draw.trim(m.label, 121);
        t(nm, cx + (133 - Draw.width(nm)) / 2, cy + 46, -1);
        if (m.isNew) { Draw.round(cx + 5, cy + 5, 24, 11, 4, Config.color()); t("NEW", cx + 5 + (24 - Draw.width("NEW")) / 2, cy + 7, -1); }
        clipHit(cx, cy, 133, 58, top, bottom, () -> m.state().enabled = !m.state().enabled);
        boolean oh = Draw.in(mx, my, cx + 6, cy + 58, 121, 13) && my >= top && my < bottom;
        Draw.round(cx + 6, cy + 58, 121, 13, 4, oh ? 0xFF3A4060 : 0xFF2C3148);
        t("OPTIONS", cx + 6 + (121 - Draw.width("OPTIONS")) / 2, cy + 61, 0xFFD0D3E0);
        clipHit(cx + 6, cy + 58, 121, 13, top, bottom, () -> { editing = m; scroll = 0; });
        Draw.round(cx + 6, cy + 74, 121, 11, 4, on ? 0xFF2BAA5E : 0xFFC0394D);
        String s = on ? "ENABLED" : "DISABLED";
        t(s, cx + 6 + (121 - Draw.width(s)) / 2, cy + 76, -1);
        clipHit(cx + 6, cy + 74, 121, 11, top, bottom, () -> m.state().enabled = !m.state().enabled);
    }

    // ---------- Opciones de un mod ----------
    private void options(int mx, int my) {
        final Module m = editing;
        Draw.item(m.icon, CX, 38, 1.5f);
        t(m.label, CX + 30, 40, -1);
        t(Draw.trim(m.description, 300), CX + 30, 52, 0xFF8A8FA3);
        button(mx, my, CX + CW - 56, 40, 56, 16, "< VOLVER", 0xFF2A3350, () -> editing = null);
        int top = 62, bottom = PH - 6;
        int y = top + 8 - scroll;
        clip(CX, top, CX + CW + 4, bottom);
        if (m == Module.CROSSHAIR) y = crosshairPreview(mx, my, y, top, bottom);
        if (m == Module.WAYPOINTS) { if (y >= top - 4 && y <= bottom - 14) button(mx, my, CX + 8, y, 140, 16, "ABRIR WAYPOINTS", Draw.alpha(Config.color(), 0xE0), () -> mc.displayGuiScreen(new WaypointScreen(this))); y += 22; }
        if (y >= top - 4 && y <= bottom - 14) toggleRow(mx, my, "Activado", y, m.on(), v -> m.state().enabled = v);
        y += 22;
        for (final Module.Opt o : m.options) {
            final String key = o.key;
            if (y < top - 4 || y > bottom - 14) { y += 22; continue; }
            switch (o.kind) {
                case TOGGLE: toggleRow(mx, my, o.label, y, m.flag(key), v -> m.state().opts.put(key, v ? 1.0 : 0.0)); break;
                case SLIDER: sliderRow(mx, my, o.label, y, m.num(key), o.min, o.max, o.step, v -> m.state().opts.put(key, v)); break;
                case COLOR: swatchRow(mx, my, o.label, y, (int) m.num(key), i -> m.state().opts.put(key, (double) i)); break;
                case KEY: { KeyBinding kb = BonthMod.binding(key); if (kb != null) keyRow(mx, my, o.label, y, kb); break; }
                case CHOICE: {
                    final int idx = (int) m.num(key);
                    t(o.label, CX + 8, y + 4, 0xFFD0D3E0);
                    button(mx, my, CX + 250, y, 110, 16, o.choices[Math.floorMod(idx, o.choices.length)], 0xFF2C3148, () -> m.state().opts.put(key, (double) ((idx + 1) % o.choices.length)));
                    break;
                }
                default: break;
            }
            y += 22;
        }
        if (m == Module.NICKHIDER && y >= top - 4 && y <= bottom - 14) {
            t("Nick falso", CX + 8, y + 4, 0xFFD0D3E0);
            String shown = Config.data.nick + (nickFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
            button(mx, my, CX + 250, y, 110, 16, Draw.trim(shown, 104), nickFocus ? Draw.alpha(Config.color(), 0xE0) : 0xFF2C3148, () -> { nickFocus = true; searchFocus = false; });
            y += 22;
        }
        if (m.hud && y >= top - 4 && y <= bottom - 20) button(mx, my, CX + 8, y + 4, 130, 16, "Reiniciar posicion", 0xFF2C3148, () -> { m.state().x = m.x; m.state().y = m.y; say("Posicion reiniciada"); });
        y += 26;
        Draw.noScissor();
        optionsHeight = y + scroll - top;
        int view = bottom - top;
        if (optionsHeight > view) {
            scroll = Math.min(scroll, optionsHeight - view);
            int bar = Math.max(16, view * view / optionsHeight), pos = top + (view - bar) * scroll / Math.max(1, optionsHeight - view);
            Draw.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
        } else scroll = 0;
    }

    private int crosshairPreview(int mx, int my, int y, int top, int bottom) {
        int bx = CX + 8, bw = 84, bh = 64;
        if (y + bh >= top && y <= bottom) {
            Draw.round(bx, y, bw, bh, 6, 0xFF0E1018);
            for (int gx = 0; gx < bw; gx += 8) for (int gy = 0; gy < bh; gy += 8) if (((gx + gy) / 8) % 2 == 0) Draw.fill(bx + gx, y + gy, bx + Math.min(gx + 8, bw), y + Math.min(gy + 8, bh), 0xFF161A26);
            Crosshair.draw(bx + bw / 2, y + bh / 2, Crosshair.current());
            t("Vista previa", bx + 12, y + bh + 3, 0xFF8A8FA3);
        }
        if (y + bh + 16 >= top && y + bh + 32 <= bottom) button(mx, my, bx, y + bh + 15, bw, 16, "Dibujar mira", Draw.alpha(Config.color(), 0xE0), () -> mc.displayGuiScreen(new CrosshairEditorScreen(this)));
        int px = CX + 102;
        t("EJEMPLOS (clic para usar)", px, y - 2, 0xFF8A8AA0);
        for (int i = 0; i < Crosshair.PRESETS.length; i++) {
            final Object[] pr = Crosshair.PRESETS[i];
            int cx = px + (i % 4) * 78, cy = y + 10 + (i / 4) * 40;
            if (cy + 36 < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, cy, 72, 36) && my >= top && my < bottom;
            Draw.round(cx, cy, 72, 36, 5, hover ? 0xFF2A2F44 : 0xFF1A1D2A);
            Crosshair.draw(cx + 36, cy + 13, Crosshair.of(pr));
            final String nm = (String) pr[0];
            t(nm, cx + (72 - Draw.width(nm)) / 2, cy + 25, 0xFFC8CCDC);
            clipHit(cx, cy, 72, 36, top, bottom, () -> { Crosshair.apply(pr); Module.CROSSHAIR.state().enabled = true; say("Mira: " + nm); });
        }
        int rows = (Crosshair.PRESETS.length + 3) / 4;
        return y + Math.max(bh + 38, 12 + rows * 40 + 10);
    }

    private void toggleRow(int mx, int my, String label, int y, final boolean value, final java.util.function.Consumer<Boolean> set) {
        t(label, CX + 8, y + 4, 0xFFD0D3E0);
        button(mx, my, CX + 250, y, 60, 16, value ? "ON" : "OFF", value ? 0xFF2BAA5E : 0xFFC0394D, () -> set.accept(!value));
    }

    private void sliderRow(int mx, int my, String label, int y, double value, final double min, final double max, final double step, final java.util.function.DoubleConsumer set) {
        t(label, CX + 8, y + 4, 0xFFD0D3E0);
        final int sx = CX + 250, sw = 110;
        double frac = (value - min) / Math.max(1e-9, max - min);
        Draw.round(sx, y + 6, sw, 4, 2, 0xFF3A3F55);
        Draw.round(sx, y + 6, Math.max(3, (int) (sw * frac)), 4, 2, Config.color());
        Draw.round(sx + (int) (sw * frac) - 3, y + 3, 6, 10, 3, 0xFFFFFFFF);
        t(step < 1 ? String.format(java.util.Locale.ROOT, "%.1f", value) : String.valueOf((int) Math.round(value)), sx + sw + 8, y + 4, 0xFFA8ACC0);
        hits.add(new Hit(sx - 4, y, sw + 8, 16, () -> { dragSet = set; dragMin = min; dragMax = max; dragStep = step; dragX = sx; dragW = sw; applyDrag(lastMouse); }));
    }

    private void swatchRow(int mx, int my, String label, int y, int selected, final java.util.function.IntConsumer set) {
        t(label, CX + 8, y + 4, 0xFFD0D3E0);
        for (int i = 0; i < Config.COLORS.length; i++) {
            final int idx = i;
            int x = CX + 250 + i * 17;
            Draw.round(x, y + 1, 14, 14, 4, Config.COLORS[i]);
            if (i == selected) Draw.border(x - 2, y - 1, 18, 18, 0xFFFFFFFF);
            hits.add(new Hit(x, y + 1, 14, 14, () -> set.accept(idx)));
        }
        // ultimo cuadro: color propio con el selector completo (cuadro, tono, HEX)
        int x = CX + 250 + Config.COLORS.length * 17;
        boolean own = selected >= 0x1000000;
        final int cur = Config.pick(selected);
        if (own) Draw.round(x, y + 1, 14, 14, 4, cur);
        else for (int k = 0; k < 7; k++) Draw.fill(x + 2 * k, y + 1, x + 2 * k + 2, y + 15, 0xFF000000 | ColorPickerScreen.hsv(k / 7f, 0.8f, 1));
        Draw.border(x, y + 1, 14, 14, own ? 0xFFFFFFFF : 0x80FFFFFF);
        if (own) Draw.border(x - 2, y - 1, 18, 18, 0xFFFFFFFF);
        final String lb = label;
        hits.add(new Hit(x, y + 1, 14, 14, () -> mc.displayGuiScreen(new ColorPickerScreen(this, lb, cur, rgb -> { set.accept(Config.custom(rgb)); Config.save(); }))));
    }

    private void keyRow(int mx, int my, String label, int y, final KeyBinding key) {
        t(label, CX + 8, y + 4, 0xFFD0D3E0);
        String value = waiting == key ? "pulsa una tecla..." : Keyboard.getKeyName(key.getKeyCode());
        if (value == null || key.getKeyCode() == 0) value = waiting == key ? value : "NONE";
        button(mx, my, CX + 250, y, 110, 16, Draw.trim(value, 104), waiting == key ? Draw.alpha(Config.color(), 0xE0) : 0xFF2C3148, () -> waiting = key);
    }

    // ---------- Ajustes ----------
    private void settings(int mx, int my) {
        final Config d = Config.data;
        final int top = 40, bottom = PH - 6;
        int y = 42 - scroll;
        clip(CX, top, CX + CW + 4, bottom);
        if (y >= top - 4 && y <= bottom - 16) swatchRow(mx, my, "Color principal", y, d.accent, i -> d.accent = i); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Fondo en el HUD", y, d.background, v -> d.background = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Sombra del texto", y, d.shadow, v -> d.shadow = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Musica del menu", y, d.music, v -> { d.music = v; if (!v) MenuMusic.stop(); }); y += 22;
        if (y >= top - 4 && y <= bottom - 16) sliderRow(mx, my, "Volumen de la musica", y, d.musicVolume, 0, 1, 0.05, v -> { d.musicVolume = (float) v; MenuMusic.applyVolume(); }); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Sonido de los emotes", y, d.emoteSound, v -> { d.emoteSound = v; if (!v) EmoteSound.stopAll(); }); y += 22;
        if (y >= top - 4 && y <= bottom - 16) sliderRow(mx, my, "Volumen de los emotes", y, d.emoteVolume, 0, 1, 0.05, v -> d.emoteVolume = (float) v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Notificaciones de mensajes", y, d.msgNotify, v -> d.msgNotify = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Ver mis accesorios", y, d.ownAcc, v -> d.ownAcc = v); y += 22;
        if (y >= top - 4 && y <= bottom - 16) toggleRow(mx, my, "Ver accesorios de otros jugadores", y, d.othersAcc, v -> d.othersAcc = v); y += 22;
        if (y >= top - 4 && y <= bottom - 14) t("TECLAS", CX + 8, y, 0xFF8A8AA0); y += 14;
        if (y >= top - 4 && y <= bottom - 16) keyRow(mx, my, "Abrir este menu", y, BonthMod.menuKey); y += 20;
        if (y >= top - 4 && y <= bottom - 16) keyRow(mx, my, "Rueda de emotes", y, BonthMod.emoteKey); y += 20;
        if (y >= top - 4 && y <= bottom - 16) keyRow(mx, my, "Waypoints (menu)", y, BonthMod.wpMenuKey); y += 20;
        Draw.noScissor();
        settingsHeight = y + scroll - top + 6;
        int view = bottom - top;
        if (settingsHeight > view) {
            scroll = Math.min(scroll, settingsHeight - view);
            int bar = Math.max(16, view * view / settingsHeight), pos = top + (view - bar) * scroll / Math.max(1, settingsHeight - view);
            Draw.fill(CX + CW + 1, pos, CX + CW + 3, pos + bar, 0xFF55596E);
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

    @Override
    protected boolean bClick(int mxs, int mys, int btn) {
        if (btn != 0) return true;
        if (Draw.in(mxs, mys, chipX, chipY, chipW, chipH)) { Config.save(); mc.displayGuiScreen(new SocialScreen(this)); return true; }
        int x = px(mxs), y = py(mys);
        lastMouse = x;
        searchFocus = false; nickFocus = false;
        waiting = waiting != null && Draw.in(x, y, CX + 250, 0, 110, PH) ? waiting : null;
        if (clickHits(x, y)) Config.save();
        return true;
    }

    @Override protected void bDrag(int mxs, int mys, int btn) { if (dragSet != null) applyDrag(px(mxs)); }
    @Override protected void bRelease(int mxs, int mys, int btn) { if (dragSet != null) { dragSet = null; Config.save(); } }
    @Override protected void bScroll(int mx, int my, int dir) { scroll = Math.max(0, scroll - dir * 20); }

    @Override
    protected boolean bKey(char chr, int key) {
        if (waiting != null) {
            if (key != Keyboard.KEY_ESCAPE) { waiting.setKeyCode(key); KeyBinding.resetKeyBindingArrayAndHash(); mc.gameSettings.saveOptions(); }
            waiting = null;
            return true;
        }
        if (nickFocus) {
            if (key == Keyboard.KEY_BACK && !Config.data.nick.isEmpty()) Config.data.nick = Config.data.nick.substring(0, Config.data.nick.length() - 1);
            else if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) { nickFocus = false; Config.save(); }
            else if (Config.data.nick.length() < 16 && chr > 32 && chr != 127) Config.data.nick += chr;
            return true;
        }
        if (searchFocus) {
            if (key == Keyboard.KEY_BACK && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; }
            else if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) searchFocus = false;
            else if (search.length() < 20 && chr >= 32) { search += chr; scroll = 0; }
            return true;
        }
        if (key == BonthMod.menuKey.getKeyCode() || key == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(parent); return true; }
        return false;
    }
}
