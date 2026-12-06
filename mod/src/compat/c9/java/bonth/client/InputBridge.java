package bonth.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Recibe los eventos de raton y teclado con el formato de 1.21.9+ (Click, KeyInput, CharInput) y los pasa a ganchos iguales para todas las versiones. */
public abstract class InputBridge extends Screen {
    protected InputBridge(String title) { super(Text.literal(title)); }

    public boolean bClick(double mx, double my, int btn) { return false; }
    public boolean bDrag(double mx, double my, int btn, double dx, double dy) { return false; }
    public boolean bRelease(double mx, double my, int btn) { return false; }
    public boolean bScroll(double mx, double my, double h, double v) { return false; }
    public boolean bKey(int key, int scan, int mods) { return false; }
    public boolean bChar(char chr, int mods) { return false; }

    @Override public boolean mouseClicked(Click click, boolean doubled) { return bClick(click.x(), click.y(), click.button()) || super.mouseClicked(click, doubled); }
    @Override public boolean mouseDragged(Click click, double dx, double dy) { return bDrag(click.x(), click.y(), click.button(), dx, dy) || super.mouseDragged(click, dx, dy); }
    @Override public boolean mouseReleased(Click click) { return bRelease(click.x(), click.y(), click.button()) || super.mouseReleased(click); }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { return bScroll(mx, my, h, v) || super.mouseScrolled(mx, my, h, v); }
    @Override public boolean keyPressed(KeyInput input) { return bKey(input.key(), input.scancode(), input.modifiers()) || super.keyPressed(input); }
    @Override public boolean charTyped(CharInput input) {
        String s = input.asString();
        return (!s.isEmpty() && bChar(s.charAt(0), input.modifiers())) || super.charTyped(input);
    }
}
