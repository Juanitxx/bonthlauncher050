package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu de Bonth para 26.x (Shift derecho): MODS con interruptor y color, WAYPOINTS y datos de la musica. */
public class BonthMenu26 extends Screen {
    private static final String[] TABS = {"MODS", "Waypoints", "AJUSTES"};
    private static final int PW = 440, PH = 250;
    private int tab;
    // mods que llevan color al lado del interruptor: id -> color por defecto
    private static int defColor(String id) { return id.equals("hitbox") ? 5 : id.equals("hbmobs") ? 1 : -1; }

    public BonthMenu26(int tab) { super(Component.literal("Bonth Client")); this.tab = tab; }

    private int px() { return (width - PW) / 2; }
    private int py() { return (height - PH) / 2; }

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

    private void mods(GuiGraphicsExtractor g, int mx, int my, int x, int y) {
        for (int i = 0; i < Bonth26.MODS.length; i++) {
            Bonth26.Mod m = Bonth26.MODS[i];
            int cx = x + 12 + (i / 7) * 214, cy = y + 36 + (i % 7) * 26;
            boolean on = Bonth26.on(m.id());
            box(g, cx, cy, 206, 22, in(mx, my, cx, cy, 206, 22) ? 0xFF2A2F3C : 0xFF20242F);
            label(g, m.label(), cx + 8, cy + 7, 0xFFFFFFFF);
            int dc = defColor(m.id());
            if (dc >= 0) box(g, cx + 118, cy + 5, 14, 12, Bonth26.argb(m.id(), dc));
            box(g, cx + 144, cy + 4, 54, 14, on ? 0xFF2FA55B : 0xFF8A2A3A);
            String s = on ? "ON" : "OFF";
            g.text(font, s, cx + 171 - font.width(s) / 2, cy + 7, 0xFFFFFFFF);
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
        label(g, "Se cambia desde los ajustes de Bonth Launcher.", x + 12, y + 96, 0xFF8A8FA3);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int x = px(), y = py();
        for (int i = 0; i < TABS.length; i++) if (in(mx, my, x + 130 + i * 100, y + 6, 94, 18)) { tab = i; return true; }
        if (tab == 0) {
            for (int i = 0; i < Bonth26.MODS.length; i++) {
                Bonth26.Mod m = Bonth26.MODS[i];
                int cx = x + 12 + (i / 7) * 214, cy = y + 36 + (i % 7) * 26;
                int dc = defColor(m.id());
                if (dc >= 0 && in(mx, my, cx + 112, cy + 2, 26, 18)) { Bonth26.cycle(m.id(), dc); return true; }
                if (in(mx, my, cx, cy, 206, 22)) { Bonth26.toggle(m.id()); return true; }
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
}
