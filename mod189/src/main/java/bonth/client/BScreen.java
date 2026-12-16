package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Base de las pantallas de Bonth en 1.8.9: botones dibujados a mano con zonas de clic, y un panel que se escala solo. */
public abstract class BScreen extends GuiScreen {
    protected static final class Hit {
        final int x, y, w, h; final Runnable action;
        Hit(int x, int y, int w, int h, Runnable action) { this.x = x; this.y = y; this.w = w; this.h = h; this.action = action; }
    }
    protected final List<Hit> hits = new ArrayList<Hit>();
    protected String message = "";
    protected long messageUntil;
    /** Panel escalado: tamano logico, escala y esquina en pantalla. */
    protected float sc = 1f, ox, oy;
    /** Cuanto puede crecer el cuadro si la pantalla es grande (1 = tamano normal). */
    protected float maxScale() { return 1f; }

    protected void say(String m) { message = m; messageUntil = System.currentTimeMillis() + 4000; }

    protected void button(int mx, int my, int x, int y, int w, int h, String label, int base, Runnable action) {
        boolean hover = Draw.in(mx, my, x, y, w, h);
        Draw.round(x, y, w, h, 6, hover ? lighten(base) : base);
        Draw.textShadow(label, x + (w - Draw.width(label)) / 2, y + (h - 8) / 2, -1);
        hits.add(new Hit(x, y, w, h, action));
    }

    protected static int lighten(int argb) {
        int a = argb >>> 24, r = Math.min(255, ((argb >> 16) & 255) + 22), g = Math.min(255, ((argb >> 8) & 255) + 22), b = Math.min(255, (argb & 255) + 22);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Empieza un panel de pw x ph centrado y escalado para que quepa. */
    protected void beginPanel(int pw, int ph) {
        sc = Math.min(maxScale(), Math.min((width - 8) / (float) pw, (height - 8) / (float) ph));
        ox = (width - pw * sc) / 2f; oy = (height - ph * sc) / 2f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(ox, oy, 0);
        GlStateManager.scale(sc, sc, 1);
    }
    protected void endPanel() { GlStateManager.popMatrix(); }
    protected int px(int mxs) { return (int) ((mxs - ox) / sc); }
    protected int py(int mys) { return (int) ((mys - oy) / sc); }

    /** Recorte en coordenadas del panel. */
    protected void clip(int x0, int y0, int x1, int y1) {
        Draw.scissor((int) (ox + x0 * sc), (int) (oy + y0 * sc), (int) Math.ceil(ox + x1 * sc), (int) Math.ceil(oy + y1 * sc));
    }

    protected boolean clickHits(double x, double y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (Draw.in(x, y, h.x, h.y, h.w, h.h)) { h.action.run(); return true; }
        }
        return false;
    }

    // Entrada simplificada para las pantallas hijas (coordenadas de pantalla)
    protected boolean bClick(int mx, int my, int btn) { return btn == 0 && clickHits(mx, my); }
    protected void bDrag(int mx, int my, int btn) {}
    protected void bRelease(int mx, int my, int btn) {}
    protected void bScroll(int mx, int my, int dir) {}
    protected boolean bKey(char c, int key) { return false; }

    @Override protected void mouseClicked(int mx, int my, int btn) throws IOException { if (!bClick(mx, my, btn)) super.mouseClicked(mx, my, btn); }
    @Override protected void mouseClickMove(int mx, int my, int btn, long t) { bDrag(mx, my, btn); }
    @Override protected void mouseReleased(int mx, int my, int btn) { bRelease(mx, my, btn); }
    @Override protected void keyTyped(char c, int key) throws IOException { if (!bKey(c, key)) super.keyTyped(c, key); }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int d = Mouse.getEventDWheel();
        if (d != 0) {
            int mx = Mouse.getEventX() * width / mc.displayWidth, my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
            bScroll(mx, my, d > 0 ? 1 : -1);
        }
    }

    @Override public boolean doesGuiPauseGame() { return false; }
    @Override public void onGuiClosed() { Config.save(); }
}
