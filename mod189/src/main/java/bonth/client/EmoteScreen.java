package bonth.client;

import org.lwjgl.input.Keyboard;

/** Rueda de emotes (tecla B): los 8 que elegiste en Bonth Client. */
public class EmoteScreen extends BScreen {
    private int hover = -1;

    private int radius() { return Closet.MAX > 8 ? Math.max(64, Math.min(128, height / 2 - 34)) : Math.max(48, Math.min(92, height / 2 - 40)); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        hits.clear();
        Draw.fill(0, 0, width, height, 0x88000000);
        Closet.reloadIfChanged();
        Looks.reloadIfChanged();
        int n = Closet.MAX, cx = width / 2, cy = height / 2, R = radius();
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
            float k = n > 8 ? 0.7f : 1f; // 16 espacios (Bonth+): tarjetas mas pequenas
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            if (k < 1f) { net.minecraft.client.renderer.GlStateManager.translate(ex * (1 - k), ey * (1 - k), 0); net.minecraft.client.renderer.GlStateManager.scale(k, k, 1); }
            Draw.round(ex - w / 2, ey - ht / 2, w, ht, 9, h ? Draw.alpha(Config.color(), 0xE0) : e == null ? 0x60121218 : 0xD0121218);
            if (e == null) { Draw.center(String.valueOf(i + 1), ex, ey - 4, 0xFF4A4F60); net.minecraft.client.renderer.GlStateManager.popMatrix(); continue; }
            double tt = (System.currentTimeMillis() % 600000) / 1000.0;
            boolean shown = h ? Skins.drawSheet("sheet-emo-" + e.id, 4, 3, Skins.emoteFrame(e, tt), ex - 15, ey - 19, 30, 24) : Skins.drawThumb("emo-" + e.id, ex - 15, ey - 19, 30, 24);
            if (!shown && !Skins.drawThumb("emo-" + e.id, ex - 15, ey - 19, 30, 24)) Icons.dance(ex - 9, ey - 17, 18, -1);
            String nm = Draw.trim(e.name, w - 4);
            Draw.textShadow(nm, ex - Draw.width(nm) / 2, ey + 5, -1);
            net.minecraft.client.renderer.GlStateManager.popMatrix();
            final Look.Emote em = e;
            if (n <= 8) hits.add(new Hit(ex - w / 2, ey - ht / 2, w, ht, () -> { Emotes.play(em); mc.displayGuiScreen(null); }));
        }
        String center = hover >= 0 && at(hover) != null ? at(hover).name : "Emotes";
        Draw.center(Draw.trim(center, 56), cx, cy - 4, -1);
        button(mx, my, cx - 42, height - 28, 84, 18, "Parar emote", 0xFF3A2228, () -> { Emotes.stop(); mc.displayGuiScreen(null); });
    }

    @Override
    protected boolean bClick(int mx, int my, int btn) {
        if (btn != 0) return true;
        if (clickHits(mx, my)) return true;
        if (hover >= 0 && at(hover) != null) { Emotes.play(at(hover)); mc.displayGuiScreen(null); }
        return true;
    }

    private static Look.Emote at(int i) {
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
