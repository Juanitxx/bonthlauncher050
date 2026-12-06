package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu de mods de Bonth (Shift derecho): lista de mods con interruptor. */
public class BonthMenu26 extends Screen {
    public BonthMenu26() { super(Component.literal("Bonth Client")); }

    private int left() { return width / 2 - 110; }
    private int top() { return height / 2 - 70; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xC00B0D12);
        g.fill(left() - 12, top() - 34, left() + 232, top() + Bonth26.NAMES.length * 26 + 26, 0xF0161922);
        g.text(font, "BONTH CLIENT", left(), top() - 22, 0xFFFF3B3B);
        for (int i = 0; i < Bonth26.NAMES.length; i++) {
            int y = top() + i * 26;
            boolean on = Bonth26.ON[i];
            boolean hov = mx >= left() && mx < left() + 220 && my >= y && my < y + 22;
            g.fill(left(), y, left() + 220, y + 22, hov ? 0xFF2A2F3C : 0xFF20242F);
            g.text(font, Bonth26.NAMES[i], left() + 8, y + 7, 0xFFFFFFFF);
            g.fill(left() + 170, y + 4, left() + 214, y + 18, on ? 0xFF2FA55B : 0xFF8A2A3A);
            g.text(font, on ? "ON" : "OFF", left() + (on ? 185 : 183), y + 7, 0xFFFFFFFF);
        }
        g.text(font, "Esc para cerrar", left(), top() + Bonth26.NAMES.length * 26 + 8, 0xFF7C8594);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        for (int i = 0; i < Bonth26.NAMES.length; i++) {
            int y = top() + i * 26;
            if (mx >= left() && mx < left() + 220 && my >= y && my < y + 22) { Bonth26.ON[i] = !Bonth26.ON[i]; Bonth26.save(); return true; }
        }
        return false;
    }
}
