package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Recibe los eventos de raton y teclado de 26.x y los pasa a ganchos iguales a los de las demas versiones. */
public abstract class InputBridge extends Screen {
    protected final Minecraft client = Minecraft.getInstance();
    protected InputBridge(String title) { super(Component.literal(title)); }

    /** Dibujo de la pantalla (en 26.x se llama desde extractRenderState). */
    protected void bRender(GuiGraphicsExtractor c, int mx, int my, float delta) { }
    private double rx, ry;
    private static int logged;
    // Hasta 26.3 llega con raton y delta; en 26.4 solo con los graficos (el raton se lee aparte). Sin @Override para compilar en ambas.
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) { rx = mx; ry = my; bRender(g, mx, my, delta); }
    public void extractRenderState(GuiGraphicsExtractor g) { int[] m = V264.mouse(); extractRenderState(g, m[0], m[1], 0f); }

    // Botones de raton: en 26.3 (SDL) los numeros pueden no ser los de GLFW, asi que se traducen a 0 izquierdo / 1 derecho / 2 central.
    private static int mb(String n, int d) { try { return InputConstants.class.getField(n).getInt(null); } catch (Throwable t) { return d; } }
    private static final int LEFT = mb("MOUSE_BUTTON_LEFT", 0), RIGHT = mb("MOUSE_BUTTON_RIGHT", 1), MIDDLE = mb("MOUSE_BUTTON_MIDDLE", 2);
    private static int canon(int b) { return b == LEFT ? 0 : b == RIGHT ? 1 : b == MIDDLE ? 2 : b; }

    /** Si la posicion del evento no coincide con la que se dibujo (escala distinta en alguna version), se usa la del dibujo, que es la que ve el jugador. */
    private double px(double x, double y) { return Math.abs(x - rx) > 4 || Math.abs(y - ry) > 4 ? rx : x; }
    private double py(double x, double y) { return Math.abs(x - rx) > 4 || Math.abs(y - ry) > 4 ? ry : y; }
    private void log(MouseButtonEvent e) {
        if (logged++ < 6) System.err.println("[Bonth] click: button=" + e.button() + " (left=" + LEFT + ") x=" + e.x() + " y=" + e.y() + " | drawn cursor=" + rx + "," + ry + " | " + getClass().getSimpleName());
    }

    /** Cerrar la pantalla (en 26.x el metodo de Minecraft se llama onClose). */
    public void close() { super.onClose(); }
    @Override public void onClose() { close(); }
    public boolean shouldPause() { return true; }
    public boolean isPauseScreen() { return shouldPause(); }

    public boolean bClick(double mx, double my, int btn) { return false; }
    public boolean bDrag(double mx, double my, int btn, double dx, double dy) { return false; }
    public boolean bRelease(double mx, double my, int btn) { return false; }
    public boolean bScroll(double mx, double my, double h, double v) { return false; }
    public boolean bKey(int key, int scan, int mods) { return false; }
    public boolean bChar(char chr, int mods) { return false; }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) { log(e); return bClick(px(e.x(), e.y()), py(e.x(), e.y()), canon(e.button())) || super.mouseClicked(e, doubled); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return bDrag(px(e.x(), e.y()), py(e.x(), e.y()), canon(e.button()), dx, dy) || super.mouseDragged(e, dx, dy); }
    @Override public boolean mouseReleased(MouseButtonEvent e) { return bRelease(px(e.x(), e.y()), py(e.x(), e.y()), canon(e.button())) || super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { return bScroll(px(mx, my), py(mx, my), h, v) || super.mouseScrolled(mx, my, h, v); }
    @Override public boolean keyPressed(KeyEvent e) { return bKey(e.key(), scan(e), e.modifiers()) || super.keyPressed(e); }
    // Codigo de escaneo: el nombre del dato cambia (26.4); se toma el 2o numero del record (tecla, escaneo, modificadores)
    private static java.lang.reflect.Method SCAN; private static boolean scanTried;
    private static int scan(KeyEvent e) {
        if (!scanTried) {
            scanTried = true;
            try { var rc = KeyEvent.class.getRecordComponents(); int n = 0; if (rc != null) for (var c : rc) if (c.getType() == int.class && ++n == 2) { SCAN = c.getAccessor(); break; } } catch (Throwable t) { }
        }
        try { return SCAN == null ? 0 : (int) SCAN.invoke(e); } catch (Throwable t) { return 0; }
    }
    @Override public boolean charTyped(CharacterEvent e) {
        String s = new String(Character.toChars(e.codepoint()));
        return (!s.isEmpty() && bChar(s.charAt(0), 0)) || super.charTyped(e);
    }
}
