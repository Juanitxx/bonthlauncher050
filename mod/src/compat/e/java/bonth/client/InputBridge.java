package bonth.client;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

/** Recibe los eventos de raton y teclado con el formato de esta version y los pasa a ganchos iguales para todas. */
public abstract class InputBridge extends Screen {
    protected InputBridge(String title) { super(Text.literal(title)); }

    /** En 1.19 Screen dibuja con MatrixStack: se envuelve en un DrawContext propio. */
    @Override public void render(MatrixStack matrices, int mx, int my, float delta) { render(new DrawContext(matrices), mx, my, delta); }
    public void render(DrawContext c, int mx, int my, float delta) { }

    public boolean bClick(double mx, double my, int btn) { return false; }
    public boolean bDrag(double mx, double my, int btn, double dx, double dy) { return false; }
    public boolean bRelease(double mx, double my, int btn) { return false; }
    public boolean bScroll(double mx, double my, double h, double v) { return false; }
    public boolean bKey(int key, int scan, int mods) { return false; }
    public boolean bChar(char chr, int mods) { return false; }

    @Override public boolean mouseClicked(double mx, double my, int btn) { return bClick(mx, my, btn) || super.mouseClicked(mx, my, btn); }
    @Override public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) { return bDrag(mx, my, btn, dx, dy) || super.mouseDragged(mx, my, btn, dx, dy); }
    @Override public boolean mouseReleased(double mx, double my, int btn) { return bRelease(mx, my, btn) || super.mouseReleased(mx, my, btn); }
    @Override public boolean mouseScrolled(double mx, double my, double amount) { return bScroll(mx, my, 0, amount) || super.mouseScrolled(mx, my, amount); }
    @Override public boolean keyPressed(int key, int scan, int mods) { return bKey(key, scan, mods) || super.keyPressed(key, scan, mods); }
    @Override public boolean charTyped(char chr, int mods) { return bChar(chr, mods) || super.charTyped(chr, mods); }
}
