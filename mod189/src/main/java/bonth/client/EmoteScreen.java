package bonth.client;

import org.lwjgl.input.Keyboard;

/** Rueda de emotes (tecla B): los 8 que elegiste en Bonth Client. */
public class EmoteScreen extends BScreen {
    private int hover = -1;

    private int radius() { return Math.max(48, Math.min(92, height / 2 - 40)); }
    /** Con Bonth+ (16 espacios): 2 paginas de 8. La rueda del raton o las flechas cambian de pagina. */
    private static int page;
    private static int base() { return Closet.MAX > 8 ? Math.min(page, 1) * 8 : 0; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        hits.clear();
        Draw.fill(0, 0, width, height, 0x88000000);
        Closet.reloadIfChanged();
        Looks.reloadIfChanged();
        int n = Math.min(8, Closet.MAX - base()), cx = width / 2, cy = height / 2, R = radius();
        for (int i = 0; i < 72; i++) {
            double a = Math.PI * 2 * i / 72;
            int x = cx + (int) (Math.cos(a) * (R + 30)), y = cy + (int) (Math.sin(a) * (R + 30));
            Draw.fill(x, y, x + 2, y + 2, 0x33FFFFFF);
        }
        Draw.round(cx - 30, cy - 14, 60, 28, 10, 0xE6121218);
        if (Looks.mine.emotes.isEmpty()) {
            // Sin emotes: tu cara en grande y un aviso, como en Lunar
            Draw.fill(0, 0, width, height, 0xB00B0D12);
            String me = Looks.myName.isEmpty() ? Accounts.current() : Looks.myName;
            if (!Skins.head(me, cx - 24, cy - 60, 48)) Draw.round(cx - 24, cy - 60, 48, 48, 8, 0xFF2A2E40);
            Draw.center("Todavia no tienes emotes...", cx, cy + 2, -1);
            Draw.center("Elige tus emotes en Bonth Client > Emotes", cx, cy + 16, 0xFF8A8FA3);
            button(mx, my, cx - 40, cy + 32, 80, 18, "Cerrar", 0xFF2A2A38, () -> mc.displayGuiScreen(null));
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
            int w = 46, ht = 40;
            float k = 1f; // 8 por pagina: tamano normal
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            if (k < 1f) { net.minecraft.client.renderer.GlStateManager.translate(ex * (1 - k), ey * (1 - k), 0); net.minecraft.client.renderer.GlStateManager.scale(k, k, 1); }
            Draw.round(ex - w / 2, ey - ht / 2, w, ht, 9, h ? Draw.alpha(Config.color(), 0xE0) : e == null ? 0x60121218 : 0xD0121218);
            if (e == null) { Draw.center(String.valueOf(base() + i + 1), ex, ey - 4, 0xFF4A4F60); net.minecraft.client.renderer.GlStateManager.popMatrix(); continue; }
            double tt = (System.currentTimeMillis() % 600000) / 1000.0;
            boolean shown = h ? Skins.drawSheet("sheet-emo-" + e.id, 4, 3, Skins.emoteFrame(e, tt), ex - 15, ey - 19, 30, 24) : Skins.drawThumb("emo-" + e.id, ex - 15, ey - 19, 30, 24);
            if (!shown && !Skins.drawThumb("emo-" + e.id, ex - 15, ey - 19, 30, 24)) Icons.dance(ex - 9, ey - 17, 18, -1);
            String nm = Draw.trim(e.name, w - 4);
            Draw.textShadow(nm, ex - Draw.width(nm) / 2, ey + 5, -1);
            net.minecraft.client.renderer.GlStateManager.popMatrix();
            final Look.Emote em = e;
            hits.add(new Hit(ex - w / 2, ey - ht / 2, w, ht, () -> { Emotes.play(em); mc.displayGuiScreen(null); }));
        }
        String center = hover >= 0 && at(hover) != null ? at(hover).name : "Emotes";
        Draw.center(Draw.trim(center, 56), cx, cy - 4, -1);
        if (Closet.MAX > 8) {
            int py = Math.min(cy + R + 34, height - 50);
            button(mx, my, cx - 60, py, 22, 16, "<", page == 1 ? 0xFF2A2E40 : 0x60121218, () -> page = 0);
            button(mx, my, cx + 38, py, 22, 16, ">", page == 0 ? 0xFF2A2E40 : 0x60121218, () -> page = 1);
            Draw.center((Math.min(page, 1) + 1) + " / 2", cx, py + 4, 0xFFB8BCCB);
        }
        button(mx, my, cx - 42, height - 28, 84, 18, "Parar emote", 0xFF3A2228, () -> { Emotes.stop(); mc.displayGuiScreen(null); });
    }

    @Override
    protected void bScroll(int mx, int my, int dir) { if (Closet.MAX > 8) page = dir > 0 ? 0 : 1; }

    @Override
    protected boolean bClick(int mx, int my, int btn) {
        if (btn != 0) return true;
        if (clickHits(mx, my)) return true;
        if (hover >= 0 && at(hover) != null) { Emotes.play(at(hover)); mc.displayGuiScreen(null); }
        return true;
    }

    private static Look.Emote at(int i) {
        i += base();
        String id = Closet.SLOTS8[i];
        if (id == null || id.isEmpty()) {
            // sin rueda guardada: los primeros emotes que tengas
            if (Closet.SLOTS8[0].isEmpty() && i < Looks.mine.emotes.size()) return Looks.mine.emotes.get(i);
            return null;
        }
        return Looks.mine.emote(id);
    }

    @Override
    protected boolean bKey(char c, int key) {
        if (key == BonthMod.emoteKey.getKeyCode() || key == Keyboard.KEY_ESCAPE) { mc.displayGuiScreen(null); return true; }
        return false;
    }
}
