package bonth.client;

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
    @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) { bRender(g, mx, my, delta); }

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

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubled) { return bClick(e.x(), e.y(), e.button()) || super.mouseClicked(e, doubled); }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return bDrag(e.x(), e.y(), e.button(), dx, dy) || super.mouseDragged(e, dx, dy); }
    @Override public boolean mouseReleased(MouseButtonEvent e) { return bRelease(e.x(), e.y(), e.button()) || super.mouseReleased(e); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { return bScroll(mx, my, h, v) || super.mouseScrolled(mx, my, h, v); }
    @Override public boolean keyPressed(KeyEvent e) { return bKey(e.key(), scan(e), e.modifiers()) || super.keyPressed(e); }
    private static int scan(KeyEvent e) { Object o = R26.call(e, "scancode"); return o instanceof Integer i ? i : 0; }
    @Override public boolean charTyped(CharacterEvent e) {
        String s = new String(Character.toChars(e.codepoint()));
        return (!s.isEmpty() && bChar(s.charAt(0), 0)) || super.charTyped(e);
    }
}
