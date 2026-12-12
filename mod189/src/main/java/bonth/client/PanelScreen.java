package bonth.client;

import net.minecraft.client.gui.GuiScreen;

/** Base de los paneles de Bonth (cosmeticos, emotes): ventana de 540x300 que se escala sola, con cabecera y boton de cerrar. */
public abstract class PanelScreen extends BScreen {
    protected static final int PW = 540, PH = 300;
    protected int mx, my, scroll;
    protected final GuiScreen parent;
    private final String heading;

    protected PanelScreen(String heading, GuiScreen parent) { this.heading = heading; this.parent = parent; }

    protected void begin(int mxs, int mys) {
        hits.clear();
        if (mc.theWorld == null) drawGradientRect(0, 0, width, height, 0xFF0D0D16, 0xFF1C1030); else Draw.fill(0, 0, width, height, 0x66000000);
        beginPanel(PW, PH);
        mx = px(mxs); my = py(mys);
        Draw.round(0, 0, PW, PH, 8, 0xD2101016);
        Draw.logo(10, 7, 20);
        Draw.scaledText(heading, 36, 12, 1.0f, -1);
        button(mx, my, PW - 30, 8, 22, 18, "X", 0xFF4A2630, () -> close());
    }

    protected void end() {
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) Draw.textShadow(message, 12, PH - 11, 0xFFFFD166);
        endPanel();
    }

    protected void close() { Config.save(); mc.displayGuiScreen(parent); }

    protected void clipHit(int x, int y, int w, int h, int top, int bottom, Runnable r) {
        int y1 = Math.max(y, top), y2 = Math.min(y + h, bottom);
        if (y2 - y1 > 0) hits.add(new Hit(x, y1, w, y2 - y1, r));
    }

    protected void scrollBar(int x, int top, int bottom, int content) {
        int view = bottom - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        if (content > view) {
            int bar = Math.max(16, view * view / content), pos = top + (view - bar) * scroll / Math.max(1, content - view);
            Draw.fill(x, pos, x + 2, pos + bar, 0xFF55596E);
        }
    }

    protected int contentClamp(int content, int view) { return Math.max(0, Math.min(scroll, Math.max(0, content - view))); }

    /** Clic en coordenadas del panel. */
    protected boolean click(int px, int py, int btn) {
        if (btn == 0 && clickHits(px, py)) { Config.save(); return true; }
        return true;
    }

    @Override protected final boolean bClick(int mxs, int mys, int btn) { return click(px(mxs), py(mys), btn); }
    @Override protected void bScroll(int mxs, int mys, int dir) { scroll = Math.max(0, scroll - dir * 20); }
    @Override protected boolean bKey(char c, int key) {
        if (key == org.lwjgl.input.Keyboard.KEY_ESCAPE) { close(); return true; }
        return false;
    }
}
