package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Base de los paneles de Bonth (cosmeticos, emotes, waypoints): ventana de 540x300 que se escala sola, cabecera con logo y boton de cerrar. */
public abstract class PanelScreen extends BScreen {
    protected static final int PW = 540, PH = 300;
    protected float sc = 1f, ox, oy;
    /** Cuanto puede crecer el cuadro si la pantalla es grande (1 = tamano normal). */
    protected float maxScale() { return 1f; }
    protected int mx, my, scroll;
    protected final Screen parent;
    private final String heading;

    protected PanelScreen(String title, String heading, Screen parent) { super(title); this.heading = heading; this.parent = parent; }

    /** Empieza el cuadro: calcula la escala, dibuja el fondo y la cabecera. Termina con end(). */
    protected void begin(GuiGraphicsExtractor c, int mxs, int mys) {
        hits.clear();
        sc = Math.min(maxScale(), Math.min((width - 8) / (float) PW, (height - 8) / (float) PH));
        ox = (width - PW * sc) / 2f; oy = (height - PH * sc) / 2f;
        mx = (int) ((mxs - ox) / sc); my = (int) ((mys - oy) / sc);
        if (client.level == null) Draw.background(c, width, height); else c.fill(0, 0, width, height, 0x66000000);
        Compat.push(c, ox, oy, sc);
        Draw.frame(c, PW, PH, 10, Config.data.uiTransparent ? 0xDC0F0F11 : 0xFF0F0F11, Config.color());
        Draw.logo(c, 10, 7, 20);
        Draw.scaledText(c, heading, 36, 12, 1.0f, -1);
        button(c, mx, my, PW - 30, 8, 22, 18, "X", 0xFF4A2630, this::close);
    }

    protected void end(GuiGraphicsExtractor c) {
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) Draw.textShadow(c, message, 12, PH - 11, 0xFFFFD166);
        Compat.pop(c);
    }

    protected void scissor(GuiGraphicsExtractor c, int x1, int y1, int x2, int y2) {
        Compat.scissor(c, ox, oy, sc, x1, y1, x2, y2);
    }

    /** Zona de clic recortada a la parte visible de una lista con scroll. */
    protected void clipHit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
        int y1 = Math.max(y, top), y2 = Math.min(y + h, bottom);
        if (y2 - y1 > 0) hits.add(new Hit(x, y1, w, y2 - y1, r));
    }

    protected void scrollBar(GuiGraphicsExtractor c, int x, int top, int bottom, int content) {
        int view = bottom - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        if (content > view) {
            int bar = Math.max(16, view * view / content), pos = top + (view - bar) * scroll / Math.max(1, content - view);
            c.fill(x, pos, x + 2, pos + bar, 0xFF565658);
        }
    }

    protected int contentClamp(int content, int view) { return Math.max(0, Math.min(scroll, Math.max(0, content - view))); }

    @Override
    public boolean bClick(double mxs, double mys, int btn) {
        double px = (mxs - ox) / sc, py = (mys - oy) / sc;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (Draw.in(px, py, h.x(), h.y(), h.w(), h.h())) {
                if (btn == 0) { h.action().run(); Config.save(); }
                return true;
            }
        }
        return rightClick(px, py, btn);
    }

    /** Clic derecho u otro clic que no cayo en un boton. */
    protected boolean rightClick(double px, double py, int btn) { return true; }

    @Override public boolean bScroll(double mxs, double mys, double h, double v) { scroll = Math.max(0, scroll - (int) (v * 20)); return true; }
    @Override public void close() { Config.save(); Bonth26.open(client, parent); }
    @Override public boolean shouldPause() { return false; }
}
