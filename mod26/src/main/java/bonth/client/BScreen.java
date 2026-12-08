package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;

/** Base para las pantallas de Bonth: botones dibujados a mano con zonas de clic. */
public abstract class BScreen extends InputBridge {
    protected record Hit(int x, int y, int w, int h, Runnable action) {}
    protected final List<Hit> hits = new ArrayList<>();
    protected String message = "";
    protected long messageUntil;

    protected BScreen(String title) { super(title); }

    protected void say(String m) { message = m; messageUntil = System.currentTimeMillis() + 4000; }

    protected void button(GuiGraphicsExtractor c, int mx, int my, int x, int y, int w, int h, String label, int base, Runnable action) {
        boolean hover = Draw.in(mx, my, x, y, w, h);
        int bg = hover ? lighten(base) : base;
        Draw.round(c, x, y, w, h, 6, bg);
        int ty = y + (h - 8) / 2;
        Draw.textShadow(c, label, x + (w - Draw.width(label)) / 2, ty, -1);
        hits.add(new Hit(x, y, w, h, action));
    }

    protected static int lighten(int argb) {
        int a = argb >>> 24, r = Math.min(255, ((argb >> 16) & 255) + 22), g = Math.min(255, ((argb >> 8) & 255) + 22), b = Math.min(255, (argb & 255) + 22);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    protected void drawMessage(GuiGraphicsExtractor c, int cx, int y) {
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) Draw.center(c, message, cx, y, 0xFFFFD166);
    }

    public boolean bClick(double mx, double my, int btn) {
        if (btn == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (Draw.in(mx, my, h.x, h.y, h.w, h.h)) { h.action.run(); return true; }
            }
        }
        return false;
    }
}
