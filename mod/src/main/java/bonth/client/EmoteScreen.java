package bonth.client;

import net.minecraft.client.gui.DrawContext;

/** Rueda de emotes (tecla B): los que elegiste en Bonth Client, con tu skin en pequeno. Al elegir uno la camara pasa a free look. */
public class EmoteScreen extends BScreen {
    private int hover = -1;
    private double lastMx, lastMy;

    public EmoteScreen() { super("Emotes"); }

    private int radius() { return Math.max(48, Math.min(92, height / 2 - 40)); }
    /** Con Bonth+ (16 espacios): 2 paginas de 8. La rueda del raton o las flechas cambian de pagina. */
    private static int page;
    private static int base() { return Closet.MAX > 8 ? Math.min(page, 1) * 8 : 0; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        lastMx = mx; lastMy = my;
        c.fill(0, 0, width, height, 0x88000000);
        Closet.reloadIfChanged();
        int n = Math.min(8, Closet.MAX - base()), have = Looks.mine.emotes.size(), cx = width / 2, cy = height / 2, R = radius();
        String me = Accounts.current();
        // Aro de la rueda
        for (int i = 0; i < 72; i++) {
            double a = Math.PI * 2 * i / 72;
            c.fill(cx + (int) (Math.cos(a) * (R + 30)), cy + (int) (Math.sin(a) * (R + 30)), cx + (int) (Math.cos(a) * (R + 30)) + 2, cy + (int) (Math.sin(a) * (R + 30)) + 2, 0x33FFFFFF);
        }
        Draw.round(c, cx - 30, cy - 14, 60, 28, 10, 0xE6121218);
        if (have == 0) {
            // Sin emotes: tu personaje y un aviso, como en Lunar
            c.fill(0, 0, width, height, 0xB00B0D12);
            int s = Math.max(2, Math.min(4, (height - 120) / 40));
            if (!Skins.figure(c, me, cx - 8 * s, cy - 18 * s - 10, s)) Draw.round(c, cx - 8 * s, cy - 18 * s - 10, 16 * s, 32 * s, 6, 0xFF2A2E40);
            Draw.center(c, "Todavia no tienes emotes...", cx, cy + 14 * s - 4, -1);
            Draw.center(c, "Elige tus emotes en Bonth Client > Emotes", cx, cy + 14 * s + 10, 0xFF8A8FA3);
            button(c, mx, my, cx - 40, cy + 14 * s + 26, 80, 18, "Cerrar", 0xFF2A2A38, this::close);
            return;
        }
        double dx = mx - cx, dy = my - cy;
        hover = -1;
        if (Math.hypot(dx, dy) > 22) {
            double ang = Math.atan2(dy, dx) + Math.PI / 2;
            hover = (int) Math.floorMod(Math.round(ang / (Math.PI * 2) * n), (long) n);
        }
        for (int i = 0; i < n; i++) {
            Look.Emote e = at(i);
            double a = -Math.PI / 2 + Math.PI * 2 * i / n;
            int ex = cx + (int) Math.round(Math.cos(a) * R), ey = cy + (int) Math.round(Math.sin(a) * R);
            boolean h = i == hover && e != null;
            int w = 46, ht = 56;
            float k = 1f; // 8 por pagina: tamano normal
            if (k < 1f) Compat.push(c, ex * (1 - k), ey * (1 - k), k);
            Draw.round(c, ex - w / 2, ey - ht / 2, w, ht, 9, h ? Draw.alpha(Config.color(), 0xE0) : e == null ? 0x60121218 : 0xD0121218);
            if (e == null) { Draw.center(c, String.valueOf(base() + i + 1), ex, ey - 4, 0xFF4A4F60); if (k < 1f) Compat.pop(c); continue; }
            boolean ok3d = h ? Skins.drawSheet(c, "sheet-emo-" + e.id(), 4, 3, Skins.emoteFrame(e, (System.currentTimeMillis() % 600000) / 1000.0), ex - 20, ey - 27, 40, 40) : Skins.drawThumb(c, "emo-" + e.id(), ex - 20, ey - 27, 40, 40);
            if (!ok3d && !Skins.drawThumb(c, "emo-" + e.id(), ex - 20, ey - 27, 40, 40) && !Skins.figure(c, me, ex - 8, ey - 22, 1)) Draw.textShadow(c, e.name().substring(0, 1).toUpperCase(), ex - 2, ey - 14, -1);
            String nm = client.textRenderer.trimToWidth(Tr.t(e.name()), w - 4);
            Draw.textShadow(c, nm, ex - Draw.width(nm) / 2, ey + 14, -1);
            if (k < 1f) Compat.pop(c);
            final Look.Emote em = e;
            hits.add(new Hit(ex - w / 2, ey - ht / 2, w, ht, () -> { Emotes.play(em); close(); }));
        }
        String center = hover >= 0 && at(hover) != null ? at(hover).name() : "Emotes";
        Draw.center(c, client.textRenderer.trimToWidth(center, 56), cx, cy - 4, -1);
        if (Closet.MAX > 8) {
            int py = Math.min(cy + R + 34, height - 50);
            button(c, mx, my, cx - 60, py, 22, 16, "<", page == 1 ? 0xFF2A2E40 : 0x60121218, () -> page = 0);
            button(c, mx, my, cx + 38, py, 22, 16, ">", page == 0 ? 0xFF2A2E40 : 0x60121218, () -> page = 1);
            Draw.center(c, (Math.min(page, 1) + 1) + " / 2", cx, py + 4, 0xFFB8BCCB);
        }
        button(c, mx, my, cx - 42, height - 28, 84, 18, "Parar emote", 0xFF3A2228, () -> { Emotes.stop(); close(); });
    }

    public boolean bScroll(double mx, double my, double h, double v) { if (Closet.MAX > 8) { page = v > 0 ? 0 : 1; return true; } return false; }

    @Override
    public boolean bClick(double mx, double my, int btn) {
        if (btn == 0 && super.bClick(mx, my, btn)) return true;
        if (btn == 0 && hover >= 0 && at(hover) != null) { Emotes.play(at(hover)); close(); return true; }
        return false;
    }

    /** El emote que esta en el espacio i de la rueda (null si esta libre). */
    private static Look.Emote at(int i) {
        i += base();
        String id = Closet.SLOTS8[i];
        return id == null || id.isEmpty() ? null : Looks.mine.emote(id);
    }

    public boolean bKey(int key, int scan, int mods) {
        if (Compat.matches(Bonth.emoteKey, key, scan)) { close(); return true; }
        return false;
    }

    @Override public boolean shouldPause() { return false; }
}
