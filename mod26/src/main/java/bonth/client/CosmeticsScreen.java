package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Cosmeticos (se porta en una etapa siguiente): por ahora un aviso. */
public class CosmeticsScreen extends PanelScreen {
    public CosmeticsScreen(Screen parent) { super("Cosmeticos", "COSMETICOS", parent); }
    @Override protected void bRender(GuiGraphicsExtractor c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        Draw.center(c, "Proximamente en 26.x", PW / 2, PH / 2 - 4, 0xFFA8ACC0);
        end(c);
    }
    @Override public void close() { Bonth26.open(client, parent); }
}
