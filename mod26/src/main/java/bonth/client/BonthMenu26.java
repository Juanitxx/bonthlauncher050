package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu de mods de Bonth (Shift derecho). */
public class BonthMenu26 extends Screen {
    public BonthMenu26() { super(Component.literal("Bonth Client")); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xE00B0D12);
        g.text(font, "Bonth Client", width / 2 - 40, 30, 0xFFFFFFFF);
        g.text(font, "HUD de FPS: " + (Bonth26.hudOn ? "ACTIVADO" : "DESACTIVADO") + "  (clic para cambiar)", width / 2 - 100, 60, 0xFFB7BEC9);
        g.text(font, "Esc para cerrar", width / 2 - 45, height - 30, 0xFF7C8594);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        Bonth26.hudOn = !Bonth26.hudOn;
        return true;
    }
}
