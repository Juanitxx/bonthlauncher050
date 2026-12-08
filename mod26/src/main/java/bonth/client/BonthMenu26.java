package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu de Bonth para 26.x (Shift derecho): MODS con interruptor y color, WAYPOINTS y datos de la musica. */
public class BonthMenu26 extends Screen {
    private static final String[] TABS = {"MODS", "Waypoints", "AJUSTES"};
    private int PW = 440, PH = 250;
    private int tab, rowScroll, filter;
    private String search = "";
    private String editing;
    private final boolean[] prevKey = new boolean[512];
    private static final String[] FILTERS = {"TODOS", "HUD", "VISUAL", "MECANICAS"};
    private static final java.util.Set<String> SUB = java.util.Set.of("hbmobs", "hbeye", "hblook", "hbwalls");
    private static int category(String id) {
        return switch (id) { case "hitbox" -> 2; case "waypoints", "screenshots", "chatcopy" -> 3; default -> 1; };
    }
    private static final int[] CAT_COLOR = {0, 0xFF3B63C4, 0xFF8B5CF6, 0xFF2FA55B};
    private static String norm(String x) { return java.text.Normalizer.normalize(x, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(); }
    // mods que llevan color al lado del interruptor: id -> color por defecto
    private static int defColor(String id) { return switch (id) { case "hitbox", "hbmobs" -> 0; case "hbeye" -> 1; case "hblook" -> 6; default -> -1; }; }

    public BonthMenu26(int tab) { super(Component.literal("Bonth Client")); this.tab = tab; }

    private int px() { PW = Math.min(580, width - 8); return (width - PW) / 2; }
    private int py() { PH = Math.min(300, height - 8); return (height - PH) / 2; }
    private int cols() { return Math.max(1, (PW - 16) / 141); }

    private static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill) { g.fill(x, y, x + w, y + h, fill); }
    private boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private void label(GuiGraphicsExtractor g, String es, int x, int y, int c) { g.text(font, Tr26.t(es), x, y, c); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xC00B0D12);
        int x = px(), y = py();
        box(g, x, y, PW, PH, 0xF0161922);
        g.text(font, "BONTH CLIENT", x + 12, y + 10, 0xFFFF3B3B);
        for (int i = 0; i < TABS.length; i++) {
            int tx = x + 130 + i * 100;
            box(g, tx, y + 6, 94, 18, i == tab ? 0xFFD42A2A : in(mx, my, tx, y + 6, 94, 18) ? 0xFF2A2F3C : 0xFF20242F);
            String t = Tr26.t(TABS[i]);
            g.text(font, t, tx + 47 - font.width(t) / 2, y + 12, 0xFFFFFFFF);
        }
        if (tab == 0) mods(g, mx, my, x, y);
        else if (tab == 1) waypoints(g, mx, my, x, y);
        else settings(g, x, y);
        label(g, "Esc para cerrar", x + 12, y + PH - 14, 0xFF7C8594);
    }

    private java.util.List<Bonth26.Mod> list() {
        java.util.List<Bonth26.Mod> out = new java.util.ArrayList<>();
        String q = norm(search).trim();
        for (Bonth26.Mod m : Bonth26.MODS) {
            if (SUB.contains(m.id())) continue;
            if (filter > 0 && category(m.id()) != filter) continue;
            if (!q.isEmpty() && !norm(Tr26.t(m.label())).contains(q) && !norm(m.label()).contains(q)) continue;
            out.add(m);
        }
        return out;
    }

    /** Escribe en el buscador leyendo el teclado directamente (letras, numeros, espacio y borrar). */
    private static java.lang.reflect.Method glfwGetKey;
    private static boolean down(long win, int key) throws Exception {
        if (glfwGetKey == null) glfwGetKey = Class.forName("org.lwjgl.glfw.GLFW").getMethod("glfwGetKey", long.class, int.class);
        return ((Integer) glfwGetKey.invoke(null, win, key)) == 1;
    }

    private void typing() {
        long win = R26.window(Minecraft.getInstance());
        if (win == 0L) return;
        try {
            for (int k = 32; k <= 90; k++) {
                if (k != 32 && (k < 48 || k > 57) && (k < 65 || k > 90)) continue;
                boolean d = down(win, k);
                if (d && !prevKey[k] && search.length() < 24) { search += (char) k; rowScroll = 0; }
                prevKey[k] = d;
            }
            boolean bs = down(win, 259);
            if (bs && !prevKey[259] && !search.isEmpty()) { search = search.substring(0, search.length() - 1); rowScroll = 0; }
            prevKey[259] = bs;
        } catch (Throwable t) { }
    }

    private void chip(GuiGraphicsExtractor g, int x, int y, int w, int h, String s, int bg) {
        box(g, x, y, w, h, bg);
        g.text(font, s, x + w / 2 - font.width(s) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    private void mods(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        if (editing != null) { options(g, mx, my, x, y); return; }
        typing();
        int cx = x + 12;
        for (int i = 0; i < FILTERS.length; i++) {
            String s = Tr26.t(FILTERS[i]); int w = font.width(s) + 14;
            chip(g, cx, y + 32, w, 16, s, filter == i ? 0xFFD42A2A : in(mx, my, cx, y + 32, w, 16) ? 0xFF3A4568 : 0xFF2A3350);
            cx += w + 4;
        }
        int sx = cx + 4, sw = x + PW - 12 - sx;
        box(g, sx, y + 32, sw, 16, 0xFF0E1018);
        g.text(font, search.isEmpty() ? Tr26.t("Buscar...") : search + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 6, y + 36, search.isEmpty() ? 0xFF6A6F80 : 0xFFFFFFFF);
        java.util.List<Bonth26.Mod> list = list();
        int cols = cols(), top = y + 54, rowH = 80, rowsVisible = Math.max(1, (y + PH - 6 - top) / rowH), rows = (list.size() + cols - 1) / cols;
        rowScroll = Math.max(0, Math.min(rowScroll, Math.max(0, rows - rowsVisible)));
        if (list.isEmpty()) g.text(font, Tr26.t("Sin resultados"), x + 12, top + 6, 0xFF8A8FA3);
        for (int i = 0; i < list.size(); i++) {
            int r = i / cols - rowScroll;
            if (r < 0 || r >= rowsVisible) continue;
            Bonth26.Mod m = list.get(i);
            int bx = x + 12 + (i % cols) * 141, by = top + r * rowH;
            boolean on = Bonth26.on(m.id());
            box(g, bx, by, 133, 74, in(mx, my, bx, by, 133, 74) ? 0xFF222637 : 0xFF1A1D2A);
            box(g, bx + 50, by + 6, 33, 33, 0xFF11141E);
            String ini = Tr26.t(m.label()).replaceAll("[^A-Za-z0-9]", "");
            ini = (ini.length() > 2 ? ini.substring(0, 2) : ini).toUpperCase();
            box(g, bx + 54, by + 10, 25, 25, CAT_COLOR[category(m.id())]);
            g.text(font, ini, bx + 66 - font.width(ini) / 2, by + 19, 0xFFFFFFFF);
            String nm = Tr26.t(m.label());
            g.text(font, nm, bx + 66 - font.width(nm) / 2, by + 43, 0xFFFFFFFF);
            boolean opt = m.id().equals("hitbox");
            box(g, bx + 6, by + 56, opt ? 94 : 121, 12, on ? 0xFF2BAA5E : 0xFFC0394D);
            String st = Tr26.t(on ? "ACTIVADO" : "DESACTIVADO");
            g.text(font, st, bx + 6 + (opt ? 47 : 60) - font.width(st) / 2, by + 59, 0xFFFFFFFF);
            if (opt) {
                box(g, bx + 104, by + 56, 23, 12, in(mx, my, bx + 104, by + 56, 23, 12) ? 0xFF3A4060 : 0xFF2C3148);
                g.text(font, "...", bx + 115 - font.width("...") / 2, by + 56, 0xFFD0D3E0);
            }
        }
        if (rows > rowsVisible) {
            int ty = top, th = rowsVisible * rowH - 6, bar = Math.max(16, th * rowsVisible / rows), pos = ty + (th - bar) * rowScroll / Math.max(1, rows - rowsVisible);
            box(g, x + PW - 7, pos, 2, bar, 0xFF55596E);
        }
    }

    /** Ajustes de la hitbox: colores y cada linea por separado. */
    private void options(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        g.text(font, Tr26.t("Ajustes de la hitbox"), x + 12, y + 36, 0xFFFFFFFF);
        chip(g, x + PW - 80, y + 32, 68, 16, Tr26.t("VOLVER"), in(mx, my, x + PW - 80, y + 32, 68, 16) ? 0xFF3A4568 : 0xFF2A3350);
        String[] ids = {"hitbox", "hbmobs", "hbeye", "hblook", "hbwalls"};
        String[] names = {"Hitbox", "Incluir mobs", "Linea de ojos (roja)", "Linea de mirada", "Ocultar tras paredes"};
        for (int i = 0; i < ids.length; i++) {
            int ry = y + 58 + i * 26;
            box(g, x + 12, ry, PW - 24, 22, in(mx, my, x + 12, ry, PW - 24, 22) ? 0xFF2A2F3C : 0xFF20242F);
            g.text(font, Tr26.t(i == 0 ? "Color" : names[i]) + (i == 0 ? " (" + Tr26.t("Hitbox") + ")" : ""), x + 20, ry + 7, 0xFFFFFFFF);
            int dc = defColor(ids[i]);
            if (dc >= 0) box(g, x + PW - 150, ry + 5, 14, 12, Bonth26.argb(ids[i], dc));
            if (i > 0) {
                boolean on = Bonth26.on(ids[i]);
                box(g, x + PW - 120, ry + 4, 100, 14, on ? 0xFF2FA55B : 0xFF8A2A3A);
                String s = on ? "ON" : "OFF";
                g.text(font, s, x + PW - 70 - font.width(s) / 2, ry + 7, 0xFFFFFFFF);
            }
        }
    }

    private void waypoints(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        box(g, x + 12, y + 34, 150, 20, in(mx, my, x + 12, y + 34, 150, 20) ? 0xFFE03A3A : 0xFFD42A2A);
        String add = Tr26.t("+ ANADIR AQUI");
        g.text(font, add, x + 87 - font.width(add) / 2, y + 40, 0xFFFFFFFF);
        if (Bonth26.WAYPOINTS.isEmpty()) { label(g, "Sin waypoints todavia.", x + 12, y + 66, 0xFF8A8FA3); return; }
        for (int i = 0; i < Math.min(8, Bonth26.WAYPOINTS.size()); i++) {
            Bonth26.Wp w = Bonth26.WAYPOINTS.get(i);
            int ry = y + 62 + i * 22;
            box(g, x + 12, ry, PW - 24, 20, 0xFF20242F);
            box(g, x + 18, ry + 4, 12, 12, Bonth26.COLORS[Math.floorMod(w.color, Bonth26.COLORS.length)]);
            g.text(font, w.name + "  (" + w.x + " " + w.y + " " + w.z + ")", x + 38, ry + 6, w.on ? 0xFFFFFFFF : 0xFF7C8594);
            box(g, x + PW - 142, ry + 3, 56, 14, w.on ? 0xFF2FA55B : 0xFF8A2A3A);
            String s = w.on ? "ON" : "OFF";
            g.text(font, s, x + PW - 114 - font.width(s) / 2, ry + 6, 0xFFFFFFFF);
            box(g, x + PW - 80, ry + 3, 62, 14, 0xFF8A2A3A);
            String d = Tr26.t("Borrar");
            g.text(font, d, x + PW - 49 - font.width(d) / 2, ry + 6, 0xFFFFFFFF);
        }
    }

    private void settings(GuiGraphicsExtractor g, int x, int y) {
        label(g, "Musica del menu", x + 12, y + 40, 0xFFFFFFFF);
        label(g, Music26.on ? "Activada" : "Desactivada", x + 12, y + 56, Music26.on ? 0xFF2FA55B : 0xFFFF6B6B);
        g.text(font, Tr26.t("Volumen") + ": " + Math.round(Music26.volume * 100) + "%", x + 12, y + 72, 0xFFFFFFFF);
        label(g, "Se cambia desde los ajustes de Bonth Client.", x + 12, y + 96, 0xFF8A8FA3);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int x = px(), y = py();
        for (int i = 0; i < TABS.length; i++) if (in(mx, my, x + 130 + i * 100, y + 6, 94, 18)) { tab = i; return true; }
        if (tab == 0) {
            if (editing != null) {
                if (in(mx, my, x + PW - 80, y + 32, 68, 16)) { editing = null; return true; }
                String[] ids = {"hitbox", "hbmobs", "hbeye", "hblook", "hbwalls"};
                for (int i = 0; i < ids.length; i++) {
                    int ry = y + 58 + i * 26, dc = defColor(ids[i]);
                    if (dc >= 0 && in(mx, my, x + PW - 156, ry + 2, 26, 18)) { Bonth26.cycle(ids[i], dc); return true; }
                    if (i > 0 && in(mx, my, x + PW - 120, ry + 4, 100, 14)) { Bonth26.toggle(ids[i]); return true; }
                }
                return true;
            }
            int cx = x + 12;
            for (int i = 0; i < FILTERS.length; i++) {
                int w = font.width(Tr26.t(FILTERS[i])) + 14;
                if (in(mx, my, cx, y + 32, w, 16)) { filter = i; rowScroll = 0; return true; }
                cx += w + 4;
            }
            java.util.List<Bonth26.Mod> list = list();
            int cols = cols(), top = y + 54, rowH = 80, rowsVisible = Math.max(1, (y + PH - 6 - top) / rowH);
            for (int i = 0; i < list.size(); i++) {
                int r = i / cols - rowScroll;
                if (r < 0 || r >= rowsVisible) continue;
                Bonth26.Mod m = list.get(i);
                int bx = x + 12 + (i % cols) * 141, by = top + r * rowH;
                boolean opt = m.id().equals("hitbox");
                if (opt && in(mx, my, bx + 104, by + 56, 23, 12)) { editing = "hitbox"; return true; }
                if (in(mx, my, bx, by, 133, 74)) { Bonth26.toggle(m.id()); return true; }
            }
        } else if (tab == 1) {
            if (in(mx, my, x + 12, y + 34, 150, 20)) { Bonth26.addHere(Minecraft.getInstance()); return true; }
            for (int i = 0; i < Math.min(8, Bonth26.WAYPOINTS.size()); i++) {
                int ry = y + 62 + i * 22;
                Bonth26.Wp w = Bonth26.WAYPOINTS.get(i);
                if (in(mx, my, x + PW - 80, ry + 3, 62, 14)) { Bonth26.WAYPOINTS.remove(i); Bonth26.save(); return true; }
                if (in(mx, my, x + PW - 142, ry + 3, 56, 14)) { w.on = !w.on; Bonth26.save(); return true; }
                if (in(mx, my, x + 18, ry + 2, 16, 16)) { w.color = (w.color + 1) % Bonth26.COLORS.length; Bonth26.save(); return true; }
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double sx, double sy) { if (tab == 0 && editing == null) rowScroll = Math.max(0, rowScroll - (int) Math.signum(sy)); return true; }
}
