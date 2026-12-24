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
    private int PW = 540, PH = 300, CX = 140, CW = 416;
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

    /** Tamano del panel: usa casi toda la pantalla (mas espacioso) y solo se encoge si la pantalla es chica. */
    private void layout() {
        PW = Math.max(520, Math.min(800, width - 16));
        PH = Math.max(300, Math.min(480, height - 16));
        CX = 138; CW = PW - CX - 14;
        sc = Math.min(1f, Math.min((width - 8) / (float) PW, (height - 8) / (float) PH));
        ox = Math.round((width - PW * sc) / 2f); oy = Math.round((height - PH * sc) / 2f);
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mxs, int mys, float delta) {
        flushPending();
        hits.clear();
        layout();
        int mx = (int) ((mxs - ox) / sc), my = (int) ((mys - oy) / sc);
        if (client.level == null) Draw.background(c, width, height); else c.fill(0, 0, width, height, 0x66000000);
        Compat.push(c, ox, oy, sc);

        Draw.round(c, -1, -1, PW + 2, PH + 2, 11, 0xFF24242A);
        Draw.round(c, 0, 0, PW, PH, 10, Config.data.uiTransparent ? 0xEC0B0B0D : 0xFF0B0B0D);
        header(c, mx, my);
        c.fill(0, HEAD, PW, HEAD + 1, 0xFF1D1D22);
        c.fill(CX - 14, HEAD + 1, CX - 13, PH - 1, 0xFF1D1D22);
        sidebar(c, mx, my);
        if (tab == 0) {
            if (editing == null) grid(c, mx, my, CX, CW);
            else if (split()) { grid(c, mx, my, CX, PW - CX - DW - 14); c.fill(PW - DW - 1, HEAD + 1, PW - DW, PH - 1, 0xFF1D1D22); detail(c, mx, my); }
            else options(c, mx, my);
        } else settings(c, mx, my);
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) {
            int w = Draw.width(message) + 16;
            Draw.round(c, (PW - w) / 2, PH - 26, w, 18, 6, 0xF0232325);
            t(c, message, (PW - w) / 2 + 8, PH - 21, 0xFFFFD166);
        }
        Compat.pop(c);
        profileChip(c, mxs, mys);
    }

    /** Arriba a la derecha: tu cabeza, tu nombre y tus amigos en linea. Abre el panel de amigos y chat. */
    private void profileChip(GuiGraphicsExtractor c, int mxs, int mys) {
        String me = Looks.myName.isEmpty() ? "Perfil" : Looks.myName;
        String sub = Social.loaded ? Social.online + Tr.t(" amigos en linea") : Tr.t("Amigos");
        int n = Social.unread();
        chipW = Math.max(Draw.width(me), Draw.width(sub)) + 40 + (n > 0 ? 18 : 0); chipH = 26; chipX = width - chipW - 6; chipY = 6;
        if (oy < chipY + chipH + 4 && ox + PW * sc > chipX - 4) { chipW = 0; return; } // si el panel llega arriba, el boton de amigos esta en el panel
        boolean hov = Draw.in(mxs, mys, chipX, chipY, chipW, chipH);
        Draw.round(c, chipX, chipY, chipW, chipH, 7, hov ? 0xF029292B : 0xE6161618);
        if (!Skins.head(c, me, chipX + 5, chipY + 5, 16)) c.fill(chipX + 5, chipY + 5, chipX + 21, chipY + 21, 0xFF2D2D2F);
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
            for (java.util.Map.Entry<Module, Boolean> e : undo.entrySet()) e.getKey().state().enabled = e.getValue();
            undo = null;
            say("Mods restaurados");
        }
    }


    // ---------- Diseño nuevo (negro y rojo, como el launcher) ----------
    private static final int HEAD = 46, DW = 256;
    private static int gridScroll = 0;
    private static String tc(String s) { return s == null || s.length() < 2 ? s : s.charAt(0) + s.substring(1).toLowerCase(java.util.Locale.ROOT); }
    /** Opciones a la derecha de la cuadricula (como el diseño) si hay espacio; si no, ocupan todo como antes. */
    private boolean split() { return editing != null && PW >= 680 && editing != Module.CROSSHAIR && editing != Module.TIMECHANGER; }

    /** Boton con borde (normal) o rojo lleno (activo). */
    private void tbtn(GuiGraphicsExtractor c, int mx, int my, int x, int y, int w, int h, String label, boolean active, Runnable r) {
        boolean hov = Draw.in(mx, my, x, y, w, h);
        if (active) Draw.round(c, x, y, w, h, 7, hov ? BScreen.lighten(Config.color() | 0xFF000000) : (Config.color() | 0xFF000000));
        else { Draw.round(c, x, y, w, h, 7, 0xFF2A2A30); Draw.round(c, x + 1, y + 1, w - 2, h - 2, 6, hov ? 0xFF1C1C21 : 0xFF141417); }
        String s = Tr.t(label);
        Draw.textShadow(c, s, x + (w - Draw.width(s)) / 2, y + (h - 8) / 2, active ? -1 : 0xFFE4E4EA);
        hits.add(new Hit(x, y, w, h, r));
    }
    /** Interruptor rojo/gris como en el diseño. */
    private void sw(GuiGraphicsExtractor c, int x, int y, boolean on) {
        Draw.round(c, x, y, 24, 13, 6, on ? (Config.color() | 0xFF000000) : 0xFF3A3A42);
        Draw.round(c, on ? x + 13 : x + 2, y + 2, 9, 9, 4, on ? 0xFFFFFFFF : 0xFFB4B4BE);
    }
    private static String[] wrap2(String s, int w) {
        String[] words = s.split(" ");
        StringBuilder a = new StringBuilder(); int i = 0;
        for (; i < words.length; i++) { String nx = a.length() == 0 ? words[i] : a + " " + words[i]; if (Draw.width(nx) > w && a.length() > 0) break; a.setLength(0); a.append(nx); }
        StringBuilder b = new StringBuilder();
        for (; i < words.length; i++) b.append(b.length() == 0 ? "" : " ").append(words[i]);
        return new String[]{a.toString(), Draw.trim(b.toString(), w)};
    }

    private void header(GuiGraphicsExtractor c, int mx, int my) {
        String[] H = {"MODS", "HUD", "COSMETICOS", "EMOTES", "SETTINGS", "WAYPOINTS"};
        Draw.logo(c, 12, 12, 22);
        boolean wide = PW >= 720;
        if (wide) Draw.scaledText(c, "BONTH CLIENT", 40, 19, 1.0f, -1);
        int x = wide ? 40 + Draw.width("BONTH CLIENT") + 14 : 42;
        for (int i = 0; i < H.length; i++) {
            final int hi = i;
            int w = Draw.width(Tr.t(H[i])) + 22;
            if (i == 5 && x + w > PW - 250) break; // pantalla chica: sin waypoints aqui
            tbtn(c, mx, my, x, 10, w, 26, H[i], (i == 0 && tab == 0) || (i == 4 && tab == 1), () -> {
                if (hi == 1) { Bonth26.open(client, new HudEditorScreen(this)); return; }
                if (hi == 2) { Config.save(); Bonth26.open(client, new CosmeticsScreen(this)); return; }
                if (hi == 3) { Config.save(); Bonth26.open(client, new EmoteSlotsScreen(this)); return; }
                if (hi == 5) { Bonth26.open(client, new WaypointScreen(this)); return; }
                tab = hi == 4 ? 1 : 0; scroll = 0; gridScroll = 0; editing = null; searchFocus = false; nickFocus = false;
            });
            x += w + 6;
        }
        // derecha: cerrar, buscador y apagar todos
        int cx = PW - 38;
        boolean ch = Draw.in(mx, my, cx, 10, 26, 26);
        Draw.round(c, cx, 10, 26, 26, 7, ch ? 0xFF4A1418 : 0xFF2A0E11);
        Draw.textShadow(c, "x", cx + 10, 18, 0xFFFF5A61);
        hits.add(new Hit(cx, 10, 26, 26, this::close));
        String off = undo == null ? Tr.t("X APAGAR TODOS") : Tr.t("DESHACER");
        int ow = Draw.width(off) + 18;
        int sw = Math.min(180, cx - 8 - x - 8 - ow - 8);
        boolean showOff = sw >= 90;
        if (!showOff) sw = Math.max(60, cx - 8 - x);
        int sx = cx - 8 - sw;
        Draw.round(c, sx, 10, sw, 26, 7, searchFocus ? Draw.alpha(Config.color(), 0xC0) : 0xFF2A2A30);
        Draw.round(c, sx + 1, 11, sw - 2, 24, 6, 0xFF111114);
        String q = search.isEmpty() && !searchFocus ? Tr.t("Buscar...") : search + (searchFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Draw.text(c, Draw.trim(q, sw - 18), sx + 9, 19, search.isEmpty() ? 0xFF6E6E78 : -1);
        hits.add(new Hit(sx, 10, sw, 26, () -> { searchFocus = true; if (tab != 0) { tab = 0; scroll = 0; } }));
        if (showOff) tbtn(c, mx, my, sx - 8 - ow, 10, ow, 26, off, false, this::toggleAll);
    }

    private void sidebar(GuiGraphicsExtractor c, int mx, int my) {
        int w = CX - 34, y = HEAD + 12;
        String[] items = tab == 0 ? FILTERS : SUBS;
        for (int i = 0; i < items.length; i++) {
            final int ii = i;
            boolean on = tab == 0 ? filter == i : sub == i, hov = Draw.in(mx, my, 10, y, w, 22);
            if (on) Draw.round(c, 10, y, w, 22, 6, 0xFF1F0D0F); else if (hov) Draw.round(c, 10, y, w, 22, 6, 0xFF17171B);
            Draw.textShadow(c, tc(Tr.t(items[i])), 20, y + 7, on ? 0xFFFF4D55 : hov ? -1 : 0xFFB4B4BE);
            hits.add(new Hit(10, y, w, 22, () -> { if (tab == 0) { filter = ii; gridScroll = 0; } else { sub = ii; scroll = 0; } }));
            y += 25;
        }
        y += 10;
        Draw.text(c, tc(Tr.t("PERFILES")).toUpperCase(java.util.Locale.ROOT), 12, y, 0xFF6E6E78);
        y += 14;
        for (String name : new ArrayList<>(Config.data.profiles.keySet())) {
            if (y > PH - 104) break;
            boolean on = name.equals(Config.data.profile), hov = Draw.in(mx, my, 10, y, w, 20);
            if (on) Draw.round(c, 10, y, w, 20, 6, 0xFF1A1A1F); else if (hov) Draw.round(c, 10, y, w, 20, 6, 0xFF151519);
            if (on) Draw.round(c, 10, y + 5, 2, 10, 1, Config.color() | 0xFF000000);
            Draw.textShadow(c, Draw.trim(Tr.t(name), w - 30), 18, y + 6, on ? -1 : 0xFFA8A8B2);
            hits.add(new Hit(10, y, on || name.equals("Default") ? w : w - 18, 20, () -> { Config.switchProfile(name); gridScroll = 0; }));
            if (!name.equals("Default")) { boolean xh = Draw.in(mx, my, 10 + w - 16, y + 3, 14, 14); Draw.textShadow(c, "x", 10 + w - 12, y + 6, xh ? 0xFFFF5A61 : 0xFF6E6E78); hits.add(new Hit(10 + w - 16, y + 3, 14, 14, () -> Config.deleteProfile(name))); }
            y += 22;
        }
        int hw = (w - 4) / 2;
        tbtn(c, mx, my, 10, PH - 96, w, 20, "NUEVO PERFIL", false, () -> say("Creado: " + Config.newProfile()));
        tbtn(c, mx, my, 10, PH - 72, hw, 20, "COPIAR", false, () -> { Compat.setClipboard(client, Config.export()); say("Perfil copiado al portapapeles"); });
        tbtn(c, mx, my, 14 + hw, PH - 72, hw, 20, "PEGAR", false, () -> { String n = Config.importProfile(Compat.clipboard(client)); say(n == null ? "El portapapeles no tiene un perfil valido" : "Perfil importado: " + n); });
        int un = Social.unread();
        String fr = un > 0 ? Tr.t("AMIGOS") + " (" + un + ")" : Social.loaded && Social.online > 0 ? Tr.t("AMIGOS") + " \u00b7 " + Social.online : Tr.t("AMIGOS");
        tbtn(c, mx, my, 10, PH - 44, w, 26, fr, un > 0, () -> { Config.save(); Bonth26.open(client, new SocialScreen(this)); });
    }

    private void grid(GuiGraphicsExtractor c, int mx, int my, int gx, int gw) {
        List<Module> list = new ArrayList<>(); for (Entry e : entries()) if (e.module() != null) list.add(e.module());
        int cols = Math.max(1, (gw + 10) / 148), cw = (gw - (cols - 1) * 10) / cols, ch = 74, pitch = ch + 10;
        int top = HEAD + 12, bottom = PH - 12, view = bottom - top, rows = (list.size() + cols - 1) / cols, content = rows * pitch;
        gridScroll = Math.max(0, Math.min(gridScroll, Math.max(0, content - view)));
        scissor(c, gx, top, gx + gw + 4, bottom);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = gx + (i % cols) * (cw + 10), cy = top + (i / cols) * pitch - gridScroll;
            if (cy + ch < top || cy > bottom) continue;
            tile(c, mx, my, m, cx, cy, cw, ch, top, bottom);
        }
        c.disableScissor();
        if (list.isEmpty()) Draw.textShadow(c, "No hay mods con ese nombre", gx + 4, top + 8, 0xFF8A8A94);
        if (content > view) {
            int bar = Math.max(16, view * view / content), pos = top + (view - bar) * gridScroll / Math.max(1, content - view);
            Draw.round(c, gx + gw + 4, pos, 3, bar, 1, 0xFF3A3A42);
        }
    }

    private void tile(GuiGraphicsExtractor c, int mx, int my, Module m, int cx, int cy, int cw, int ch, int top, int bottom) {
        boolean on = m.on(), sel = m == editing, hov = Draw.in(mx, my, cx, Math.max(cy, top), cw, ch) && my < bottom && my >= top;
        Draw.round(c, cx, cy, cw, ch, 8, sel ? Draw.alpha(Config.color(), 0xB0) : hov ? 0xFF34343C : 0xFF24242A);
        Draw.round(c, cx + 1, cy + 1, cw - 2, ch - 2, 7, sel ? 0xFF1C0C0F : on ? 0xFF151517 : 0xFF121214);
        Draw.round(c, cx + 9, cy + 9, 30, 30, 8, on ? 0xFF1F0D0F : 0xFF1B1B20);
        Draw.item(c, m.icon, cx + 12, cy + 12, 1.5f);
        Draw.textShadow(c, Draw.trim(Tr.t(m.label), cw - 86), cx + 46, cy + 11, -1);
        if (m.isNew) { Draw.round(c, cx + 46, cy + 23, 24, 11, 4, Config.color() | 0xFF000000); Draw.text(c, "NEW", cx + 46 + (24 - Draw.width("NEW")) / 2, cy + 25, -1); }
        else Draw.text(c, on ? Tr.t("ENABLED") : Tr.t("DISABLED"), cx + 46, cy + 24, on ? 0xFFFF4D55 : 0xFF6E6E78);
        sw(c, cx + cw - 34, cy + 10, on);
        String[] d = wrap2(Tr.t(m.description), cw - 20);
        Draw.text(c, d[0], cx + 10, cy + 46, 0xFF8E8E98);
        if (!d[1].isEmpty()) Draw.text(c, d[1], cx + 10, cy + 57, 0xFF8E8E98);
        clipHit(cx + cw - 40, cy + 2, 38, 22, top, bottom, () -> m.state().enabled = !m.state().enabled);
        clipHit(cx, cy, cw - 42, ch, top, bottom, () -> { editing = editing == m ? null : m; scroll = 0; });
        clipHit(cx + cw - 42, cy + 24, 42, ch - 24, top, bottom, () -> { editing = editing == m ? null : m; scroll = 0; });
    }

    /** Opciones del mod elegido en la columna derecha (reutiliza las filas de siempre, con el ancho de la columna). */
    private void detail(GuiGraphicsExtractor c, int mx, int my) {
        int ocx = CX, ocw = CW;
        CX = PW - DW + 10; CW = DW - 24;
        try { options(c, mx, my); } finally { CX = ocx; CW = ocw; }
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
            boolean ok;
            switch (filter) {
                case 1: ok = m.isNew; break;
                case 2: ok = m.category == Module.Category.HUD; break;
                case 3: ok = m.category == Module.Category.SERVER; break;
                case 4: ok = m.category == Module.Category.VISUAL; break;
                case 5: ok = m.category == Module.Category.MECHANIC; break;
                default: ok = true;
            }
            if (ok && (q.isEmpty() || matches(m, q))) out.add(new Entry(m, null));
        }
        return out;
    }

    private void clipHit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
        int y1 = Math.max(y, top), y2 = Math.min(y + h, bottom);
        if (y2 - y1 > 0) hits.add(new Hit(x, y1, w, y2 - y1, r));
    }

    // ---------- Filas de opciones (estilo Lunar: nombre a la izquierda, control a la derecha, mucho aire) ----------
    private static final int ROW = 26;
    private int rTop, rBottom;
    private boolean vis(int y) { return y >= rTop - 4 && y <= rBottom - 20; }
    private int right() { return CX + CW - 10; }
    private int section(GuiGraphicsExtractor c, String name, int y) {
        if (y >= rTop - 4 && y <= rBottom - 10) { t(c, name, CX + 8, y + 8, 0xFF7C8299); c.fill(CX + 12 + Draw.width(name), y + 12, CX + CW - 10, y + 13, 0x14FFFFFF); }
        return y + 24;
    }
    private void rowBase(GuiGraphicsExtractor c, int mx, int my, String label, int y) {
        boolean hov = Draw.in(mx, my, CX, y, CW, ROW - 2) && my >= rTop && my < rBottom;
        if (hov) Draw.round(c, CX + 2, y, CW - 4, ROW - 2, 6, 0x12FFFFFF);
        t(c, Draw.trim(Tr.t(label), CW > 400 ? CW - 230 : CW / 2 - 18), CX + 14, y + 8, 0xFFDDE0EA);
    }

    // ---------- Opciones de un mod ----------
    private void options(GuiGraphicsExtractor c, int mx, int my) {
        Module m = editing;
        Draw.round(c, CX, 54, 30, 30, 9, 0xFF111113);
        Draw.item(c, m.icon, CX + 3, 57, 1.5f);
        Draw.scaledText(c, Draw.trim(Tr.t(m.label), CW - 70), CX + 40, 57, 1.0f, -1);
        t(c, Draw.trim(Tr.t(m.description), CW - 46), CX + 40, 71, 0xFF8A8FA3);
        if (CW < 320) tbtn(c, mx, my, CX + CW - 22, 54, 22, 20, "x", false, () -> editing = null); else tbtn(c, mx, my, CX + CW - 80, 58, 80, 20, "< VOLVER", false, () -> editing = null);
        rTop = 92; rBottom = PH - 12;
        int y = rTop - scroll;
        scissor(c, CX, rTop, CX + CW + 4, rBottom);
        if (m == Module.CROSSHAIR) y = crosshairPreview(c, mx, my, y + 6, rTop, rBottom);
        y = section(c, "GENERAL", y);
        if (vis(y)) toggleRow(c, mx, my, "Activado", y, m.on(), v -> m.state().enabled = v);
        y += ROW;
        for (int pass = 0; pass < 3; pass++) {
            boolean header = false;
            for (Module.Opt o : m.options) {
                int g = o.kind == Module.Kind.COLOR ? 1 : o.kind == Module.Kind.KEY ? 2 : 0;
                if (g != pass) continue;
                if (!header && pass > 0) { y = section(c, pass == 1 ? "COLOR" : "CONTROLES", y); header = true; }
                boolean timeOpt = m == Module.TIMECHANGER && o.key.equals("time");
                if (vis(y)) { if (timeOpt) timeRow(c, mx, my, m, y); else optionRow(c, mx, my, m, o, y); }
                y += ROW + (timeOpt ? TIME_EXTRA : 0);
            }
            if (pass == 0 && m == Module.NICKHIDER) {
                if (vis(y)) {
                    rowBase(c, mx, my, "Nick falso", y);
                    String shown = Config.data.nick + (nickFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
                    pbtn(c, mx, my, right() - Math.min(140, CW / 2 - 4), y + 3, Math.min(140, CW / 2 - 4), 18, Draw.trim(shown, 130), nickFocus ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2A2C, () -> { nickFocus = true; searchFocus = false; });
                }
                y += ROW;
            }
        }
        if (m.hud) {
            y += 6;
            if (vis(y)) pbtn(c, mx, my, CX + 10, y, 150, 20, "Reiniciar posicion", 0xFF2A2A2C, () -> { m.state().x = m.x; m.state().y = m.y; say("Posicion reiniciada"); });
            y += 30;
        }
        c.disableScissor();
        optionsHeight = y + scroll - rTop + 8;
        scrollBar(c, optionsHeight);
    }
    private int optionsHeight;

    private void scrollBar(GuiGraphicsExtractor c, int content) {
        int view = rBottom - rTop;
        if (content > view) {
            scroll = Math.min(scroll, content - view);
            int bar = Math.max(16, view * view / content), pos = rTop + (view - bar) * scroll / Math.max(1, content - view);
            Draw.round(c, CX + CW + 4, pos, 3, bar, 1, 0xFF565658);
        } else scroll = 0;
    }

    private void optionRow(GuiGraphicsExtractor c, int mx, int my, Module m, Module.Opt o, int y) {
        String key = o.key;
        switch (o.kind) {
            case TOGGLE: toggleRow(c, mx, my, o.label, y, m.flag(key), v -> m.state().opts.put(key, v ? 1.0 : 0.0)); break;
            case SLIDER: sliderRow(c, mx, my, o.label, y, m.num(key), o.min, o.max, o.step, v -> m.state().opts.put(key, v)); break;
            case COLOR: colorRow(c, mx, my, o.label, y, m.num(key), v -> m.state().opts.put(key, (double) v)); break;
            case KEY: { KeyMapping kb = Bonth.binding(key); if (kb != null) keyRow(c, mx, my, o.label, y, kb); break; }
            case BUTTON: {
                rowBase(c, mx, my, o.label, y);
                pbtn(c, mx, my, right() - 130, y + 3, 130, 18, o.choices != null && o.choices.length > 0 ? o.choices[0] : "OK", Draw.alpha(Config.color(), 0xD0), () -> { Pvp.action(m, key); say(Tr.t("Hecho") + ": " + Tr.t(o.label)); });
                break;
            }
            case CHOICE: {
                int idx = (int) m.num(key);
                rowBase(c, mx, my, o.label, y);
                int bw = Math.min(150, CW / 2 - 4), bx = right() - bw;
                String v = o.choices[Math.floorMod(idx, o.choices.length)];
                Draw.round(c, bx, y + 3, bw, 18, 6, 0xFF202022);
                pbtn(c, mx, my, bx, y + 3, 20, 18, "<", 0xFF2A2A2C, () -> m.state().opts.put(key, (double) Math.floorMod(idx - 1, o.choices.length)));
                pbtn(c, mx, my, bx + bw - 20, y + 3, 20, 18, ">", 0xFF2A2A2C, () -> m.state().opts.put(key, (double) ((idx + 1) % o.choices.length)));
                String vv = Draw.trim(Tr.t(v), bw - 46);
                t(c, vv, bx + (bw - Draw.width(vv)) / 2, y + 8, -1);
                break;
            }
            default: break;
        }
    }

    /** Vista previa en vivo de la mira y ejemplos para elegir con un clic. Devuelve la y donde siguen las opciones. */
    private int crosshairPreview(GuiGraphicsExtractor c, int mx, int my, int y, int top, int bottom) {
        int bx = CX + 8, bw = 96, bh = 72;
        if (y + bh >= top && y <= bottom) {
            Draw.round(c, bx, y, bw, bh, 8, 0xFF0D0D0F);
            for (int gx = 0; gx < bw; gx += 8) for (int gy = 0; gy < bh; gy += 8) if (((gx + gy) / 8) % 2 == 0) c.fill(bx + gx, y + gy, bx + Math.min(gx + 8, bw), y + Math.min(gy + 8, bh), 0xFF18181A);
            Crosshair.draw(c, bx + bw / 2, y + bh / 2, Crosshair.current());
            t(c, "Vista previa", bx + (bw - Draw.width("Vista previa")) / 2, y + bh + 4, 0xFF8A8FA3);
        }
        if (y + bh + 18 >= top && y + bh + 36 <= bottom) pbtn(c, mx, my, bx, y + bh + 16, bw, 18, "Dibujar mira", Draw.alpha(Config.color(), 0xE0), () -> Bonth26.open(client, new CrosshairEditorScreen(this)));
        int px = CX + 120, cols = Math.max(4, (CW - 120) / 86);
        t(c, "EJEMPLOS (clic para usar)", px, y - 2, 0xFF7C8299);
        for (int i = 0; i < Crosshair.PRESETS.length; i++) {
            Object[] pr = Crosshair.PRESETS[i];
            int cx = px + (i % cols) * 86, cy = y + 12 + (i / cols) * 46;
            if (cy + 40 < top || cy > bottom) continue;
            boolean hover = Draw.in(mx, my, cx, cy, 80, 40) && my >= top && my < bottom;
            Draw.round(c, cx, cy, 80, 40, 7, hover ? 0xFF2A2A2C : 0xFF1A1A1C);
            Crosshair.draw(c, cx + 40, cy + 15, Crosshair.of(pr));
            String nm = (String) pr[0];
            t(c, nm, cx + (80 - Draw.width(nm)) / 2, cy + 28, 0xFFC8CCDC);
            clipHit(cx, cy, 80, 40, top, bottom, () -> { Crosshair.apply(pr); Module.CROSSHAIR.state().enabled = true; say("Mira: " + nm); });
        }
        int rows = (Crosshair.PRESETS.length + cols - 1) / cols;
        return y + Math.max(bh + 44, 14 + rows * 46 + 8);
    }

    private void toggleRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, boolean value, java.util.function.Consumer<Boolean> set) {
        rowBase(c, mx, my, label, y);
        int x = right() - 24;
        sw(c, x, y + 5, value);
        hits.add(new Hit(x - 6, y + 2, 36, 20, () -> set.accept(!value)));
    }

    private void sliderRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, double value, double min, double max, double step, DoubleConsumer set) {
        rowBase(c, mx, my, label, y);
        int sw = CW > 400 ? 170 : CW / 2 - 52, sx = right() - sw - 44;
        double frac = Math.max(0, Math.min(1, (value - min) / Math.max(1e-9, max - min)));
        Draw.round(c, sx, y + 10, sw, 4, 2, 0xFF38383A);
        Draw.round(c, sx, y + 10, Math.max(4, (int) (sw * frac)), 4, 2, Config.color());
        Draw.round(c, sx + (int) (sw * frac) - 5, y + 7, 10, 10, 5, 0xFFFFFFFF);
        String v = step < 1 ? String.format(java.util.Locale.ROOT, step < 0.1 ? "%.2f" : "%.1f", value) : String.valueOf((int) Math.round(value));
        Draw.round(c, right() - 38, y + 4, 38, 16, 5, 0xFF202022);
        t(c, v, right() - 19 - Draw.width(v) / 2, y + 8, 0xFFDDE0EA);
        hits.add(new Hit(sx - 6, y + 2, sw + 12, 20, () -> { dragSet = set; dragMin = min; dragMax = max; dragStep = step; dragX = sx; dragW = sw; applyDrag(lastMouse); }));
    }

    /** Color como en Lunar: un circulo con el color y su codigo; al pulsar se abre el selector completo (cuadro, tono, HEX y colores rapidos). */
    private void colorRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, double stored, java.util.function.IntConsumer set) {
        rowBase(c, mx, my, label, y);
        int cur = Config.pick(stored);
        String hex = String.format("#%06X", cur & 0xFFFFFF);
        int x = right() - 96;
        boolean hov = Draw.in(mx, my, x - 4, y + 2, 100, 20);
        Draw.round(c, x - 4, y + 2, 100, 20, 6, hov ? 0xFF2A2A2C : 0xFF202022);
        Draw.round(c, x + 1, y + 5, 14, 14, 7, 0xFFFFFFFF);
        Draw.round(c, x + 2, y + 6, 12, 12, 6, 0xFF000000 | cur);
        t(c, hex, x + 22, y + 8, 0xFFB8BCCB);
        hits.add(new Hit(x - 4, y + 2, 100, 20, () -> Bonth26.open(client, new ColorPickerScreen(this, label, cur, rgb -> { set.accept(Config.custom(rgb)); Config.save(); }))));
    }

    private void keyRow(GuiGraphicsExtractor c, int mx, int my, String label, int y, KeyMapping key) {
        rowBase(c, mx, my, label, y);
        String value = waiting == key ? "pulsa una tecla..." : R26.keyName(key, "?");
        pbtn(c, mx, my, right() - Math.min(140, CW / 2 - 4), y + 3, Math.min(140, CW / 2 - 4), 18, Draw.trim(value, 130), waiting == key ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2A2C, () -> waiting = key);
    }

    // ---------- Time Changer: barra de la hora con iconos (amanecer, mediodia, atardecer, medianoche) ----------
    private static final int TIME_EXTRA = 16;
    private void timeRow(GuiGraphicsExtractor c, int mx, int my, Module m, int y) {
        boolean hov = Draw.in(mx, my, CX, y, CW, ROW - 2 + TIME_EXTRA) && my >= rTop && my < rBottom;
        if (hov) Draw.round(c, CX + 2, y, CW - 4, ROW - 2 + TIME_EXTRA, 6, 0x12FFFFFF);
        t(c, Draw.trim(Tr.t("Hora del dia"), CW - 300), CX + 14, y + 8 + TIME_EXTRA / 2, 0xFFDDE0EA);
        int sw = 220, sx = right() - sw - 56, ty = y + 24;
        double v = m.num("time"), frac = Math.max(0, Math.min(1, v / 24000.0));
        // iconos encima de la barra, cada uno en su hora
        int iy = y + 7;
        dawn(c, sx, iy, 0xFFFFA24A);
        sun(c, sx + sw / 4, iy);
        dawn(c, sx + sw / 2, iy, 0xFFFF6A3D);
        moon(c, sx + sw * 3 / 4, iy);
        dawn(c, sx + sw, iy, 0xFFFFA24A);
        for (int i = 0; i <= 4; i++) c.fill(sx + sw * i / 4, ty - 4, sx + sw * i / 4 + 1, ty - 1, 0x60FFFFFF);
        Draw.round(c, sx, ty, sw, 4, 2, 0xFF38383A);
        Draw.round(c, sx, ty, Math.max(4, (int) (sw * frac)), 4, 2, Config.color());
        Draw.round(c, sx + (int) (sw * frac) - 5, ty - 3, 10, 10, 5, 0xFFFFFFFF);
        int mins = (int) Math.round((v / 1000.0 + 6) * 60) % 1440;
        String txt = String.format(java.util.Locale.ROOT, "%02d:%02d", mins / 60, mins % 60);
        Draw.round(c, right() - 46, ty - 6, 46, 16, 5, 0xFF202022);
        t(c, txt, right() - 23 - Draw.width(txt) / 2, ty - 2, 0xFFDDE0EA);
        hits.add(new Hit(sx - 6, ty - 8, sw + 12, 20, () -> { dragSet = val -> m.state().opts.put("time", val); dragMin = 0; dragMax = 24000; dragStep = 250; dragX = sx; dragW = sw; applyDrag(lastMouse); }));
    }
    private void disc(GuiGraphicsExtractor c, int cx, int cy, int r, int col) {
        for (int dy = -r; dy <= r; dy++) { int w = (int) Math.round(Math.sqrt(r * r - dy * dy)); c.fill(cx - w, cy + dy, cx + w + 1, cy + dy + 1, col); }
    }
    private void sun(GuiGraphicsExtractor c, int cx, int cy) {
        int col = 0xFFFFD84A;
        disc(c, cx, cy, 3, col);
        c.fill(cx, cy - 6, cx + 1, cy - 4, col); c.fill(cx, cy + 5, cx + 1, cy + 7, col);
        c.fill(cx - 6, cy, cx - 4, cy + 1, col); c.fill(cx + 5, cy, cx + 7, cy + 1, col);
        c.fill(cx - 4, cy - 4, cx - 3, cy - 3, col); c.fill(cx + 4, cy - 4, cx + 5, cy - 3, col);
        c.fill(cx - 4, cy + 4, cx - 3, cy + 5, col); c.fill(cx + 4, cy + 4, cx + 5, cy + 5, col);
    }
    private void moon(GuiGraphicsExtractor c, int cx, int cy) {
        int r = 4, ox = cx + 2, oy = cy - 2;
        for (int dy = -r; dy <= r; dy++) {
            int w = (int) Math.round(Math.sqrt(r * r - dy * dy)), x0 = cx - w, x1 = cx + w + 1;
            int ddy = cy + dy - oy;
            if (Math.abs(ddy) <= r) { int w2 = (int) Math.round(Math.sqrt(r * r - ddy * ddy)); x1 = Math.min(x1, ox - w2); }
            if (x1 > x0) c.fill(x0, cy + dy, x1, cy + dy + 1, 0xFFE8ECFF);
        }
    }
    private void dawn(GuiGraphicsExtractor c, int cx, int cy, int col) {
        int r = 4;
        for (int dy = -r; dy <= 0; dy++) { int w = (int) Math.round(Math.sqrt(r * r - dy * dy)); c.fill(cx - w, cy + 1 + dy, cx + w + 1, cy + 2 + dy, col); }
        c.fill(cx - 7, cy + 2, cx + 8, cy + 3, 0xFFB8BCCB);
        c.fill(cx, cy - 7, cx + 1, cy - 5, col); c.fill(cx - 6, cy - 3, cx - 4, cy - 2, col); c.fill(cx + 5, cy - 3, cx + 7, cy - 2, col);
    }

    // ---------- Ajustes (como Lunar: General, Rendimiento y Controles) ----------
    private int settingsHeight;
    private static int sub = 0;
    private static final String[] SUBS = {"GENERAL", "RENDIMIENTO", "CONTROLES"};

    /** Fila de un ajuste global del HUD con un boton para copiarlo a todos los mods del HUD. */
    private void applyAll(GuiGraphicsExtractor c, int mx, int my, int y, String key, double value, int ctrlLeft) {
        pbtn(c, mx, my, ctrlLeft - 128, y + 3, 120, 18, "APLICAR A TODOS", 0xFF2A2A2C, () -> {
            for (Module m : Module.values()) if (m.hud) m.state().opts.put(key, value);
            say("Aplicado a todos los mods del HUD");
        });
    }

    private void settings(GuiGraphicsExtractor c, int mx, int my) {
        Config d = Config.data;
        rTop = HEAD + 12; rBottom = PH - 12;
        int y = rTop - scroll;
        scissor(c, CX, rTop, CX + CW + 4, rBottom);
        if (sub == 0) {
            y = section(c, "APARIENCIA", y);
            if (vis(y)) colorRow(c, mx, my, "Color principal", y, d.accent, i -> d.accent = i); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Menus transparentes", y, d.uiTransparent, v -> d.uiTransparent = v); y += ROW;
            if (vis(y)) sliderRow(c, mx, my, "Velocidad de la rueda del raton", y, d.scrollSpeed, 25, 300, 5, v -> d.scrollSpeed = (int) v); y += ROW;
            y = section(c, "HUD (TODOS LOS MODS)", y);
            if (vis(y)) { toggleRow(c, mx, my, "Mostrar fondo", y, d.background, v -> d.background = v); applyAll(c, mx, my, y, "bg", d.background ? 1 : 0, right() - 46); } y += ROW;
            if (vis(y)) sliderRow(c, mx, my, "Opacidad del fondo % (0 = transparente)", y, d.hudAlpha, 0, 100, 5, v -> d.hudAlpha = (int) v); y += ROW;
            if (vis(y)) { rowBase(c, mx, my, "Usar esa opacidad en todos", y); applyAll(c, mx, my, y, "bgalpha", d.hudAlpha, right() + 8); } y += ROW;
            if (vis(y)) { colorRow(c, mx, my, "Color del texto", y, d.hudColor, i -> d.hudColor = i); applyAll(c, mx, my, y, "color", d.hudColor, right() - 104); } y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Corchetes  [FPS 60]", y, d.brackets, v -> d.brackets = v); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Borde", y, d.border, v -> d.border = v); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Esquinas redondas", y, d.rounded, v -> d.rounded = v); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Sombra del texto", y, d.shadow, v -> d.shadow = v); y += ROW;
            y = section(c, "EMOTES", y);
            if (vis(y)) toggleRow(c, mx, my, "Sonido de los emotes", y, d.emoteSound, v -> { d.emoteSound = v; if (!v) EmoteSound.stopAll(); }); y += ROW;
            if (vis(y)) sliderRow(c, mx, my, "Volumen de los emotes", y, d.emoteVolume, 0, 1, 0.05, v -> d.emoteVolume = (float) v); y += ROW;
            y = section(c, "SONIDO", y);
            if (vis(y)) toggleRow(c, mx, my, "Musica del menu", y, d.music, v -> { d.music = v; if (!v) MenuMusic.stop(); }); y += ROW;
            if (vis(y)) sliderRow(c, mx, my, "Volumen de la musica", y, d.musicVolume, 0, 1, 0.05, v -> { d.musicVolume = (float) v; MenuMusic.applyVolume(); }); y += ROW;
            y = section(c, "SOCIAL", y);
            if (vis(y)) toggleRow(c, mx, my, "Ver mis accesorios", y, d.ownAcc, v -> d.ownAcc = v); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Ver accesorios de otros jugadores", y, d.othersAcc, v -> d.othersAcc = v); y += ROW;
            if (vis(y)) toggleRow(c, mx, my, "Notificaciones de mensajes", y, d.msgNotify, v -> d.msgNotify = v); y += ROW;
        } else if (sub == 1) {
            y = section(c, "RENDIMIENTO", y);
            if (vis(y)) toggleRow(c, mx, my, "Limitar FPS con el juego en segundo plano", y, d.limitUnfocused, v -> d.limitUnfocused = v); y += ROW;
            if (vis(y)) sliderRow(c, mx, my, "FPS maximos en segundo plano", y, d.unfocusedFps, 5, 120, 5, v -> d.unfocusedFps = (int) v); y += ROW;
        } else {
            y = section(c, "BONTH", y);
            if (vis(y)) keyRow(c, mx, my, "Abrir este menu", y, Bonth.menuKey); y += ROW;
            if (vis(y)) keyRow(c, mx, my, "Rueda de emotes", y, Bonth.emoteKey); y += ROW;
            for (Module m : Module.values()) {
                if (!m.usable()) continue;
                boolean header = false;
                for (Module.Opt o : m.options) {
                    if (o.kind != Module.Kind.KEY) continue;
                    KeyMapping kb = Bonth.binding(o.key);
                    if (kb == null) continue;
                    if (!header) { y = section(c, Tr.t(m.label).toUpperCase(java.util.Locale.ROOT), y); header = true; }
                    if (vis(y)) keyRow(c, mx, my, o.label, y, kb);
                    y += ROW;
                }
            }
        }
        c.disableScissor();
        settingsHeight = y + scroll - rTop + 8;
        scrollBar(c, settingsHeight);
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
        waiting = waiting != null && Draw.in(px, py, right() - 140, 0, 140, PH) ? waiting : null;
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
        int d = (int) (vertical * 20 * Config.data.scrollSpeed / 100.0); if (tab == 0 && (editing == null || (split() && (mx - ox) / sc < PW - DW))) gridScroll = Math.max(0, gridScroll - d); else scroll = Math.max(0, scroll - d);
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
