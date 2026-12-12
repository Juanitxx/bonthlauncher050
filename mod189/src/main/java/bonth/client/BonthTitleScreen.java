package bonth.client;

import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;

/** Menu principal de Bonth para 1.8.9 (reemplaza al de Minecraft/Forge), con el estilo de las otras versiones. */
public class BonthTitleScreen extends BScreen {
    private final long opened = System.currentTimeMillis();
    private int fails;
    public static boolean failed;

    @Override
    public void drawScreen(int mx, int my, float pt) {
        try { paint(mx, my); fails = 0; }
        catch (Throwable e) {
            if (++fails < 30) return;
            failed = true;
            System.err.println("[Bonth] Bonth main menu disabled: " + e);
            mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
        }
    }

    private void paint(int mx, int my) {
        hits.clear();
        drawGradientRect(0, 0, width, height, 0xFF0D0D16, 0xFF1C1030);
        Draw.fill(0, 0, width, height, Draw.alpha(Config.color(), 0x10));
        int cx = width / 2, top = Math.max(8, height / 2 - 96);
        Draw.logo(cx - 32, top, 64);
        int bw = 236, bx = cx - bw / 2, by = top + 76;
        button(mx, my, bx, by, bw, 26, "Un jugador", 0xE0141420, () -> mc.displayGuiScreen(new GuiSelectWorld(this)));
        button(mx, my, bx, by + 30, bw, 26, "Multijugador", 0xE0141420, () -> mc.displayGuiScreen(new GuiMultiplayer(this)));
        button(mx, my, bx, by + 60, bw, 26, "Mods", Draw.alpha(Config.color(), 0xE0), () -> mc.displayGuiScreen(new ModMenuScreen(this)));
        button(mx, my, bx, by + 90, 116, 22, "Cosmeticos", 0xE0141420, () -> mc.displayGuiScreen(new CosmeticsScreen(this)));
        button(mx, my, bx + 120, by + 90, 116, 22, "Emotes", 0xE0141420, () -> mc.displayGuiScreen(new EmoteSlotsScreen(this)));
        button(mx, my, bx, by + 116, 116, 22, "Opciones", 0xE0141420, () -> mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)));
        button(mx, my, bx + 120, by + 116, 116, 22, "Salir", 0xE0141420, () -> mc.shutdown());

        // Cuenta (arriba a la izquierda)
        String name = mc.getSession() == null ? "" : mc.getSession().getUsername();
        int aw = Math.max(110, Draw.width(name) + 46);
        Draw.round(8, 8, aw, 30, 8, 0xC0101016);
        if (!Skins.head(name, 13, 13, 20)) {
            Draw.round(13, 13, 20, 20, 5, Config.color());
            Draw.textShadow(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(), 20, 19, -1);
        }
        Draw.textShadow(name, 40, 19, -1);

        Draw.textShadow("Bonth Client 1.8.9 (v0.2.0)", 8, height - 14, 0xFFB0B0C0);
        String legal = "No afiliado con Mojang ni Microsoft.";
        Draw.textShadow(legal, width - Draw.width(legal) - 8, height - 14, 0xFF8A8AA0);

        long ms = System.currentTimeMillis() - opened;
        if (ms < 700) Draw.fill(0, 0, width, height, Draw.alpha(0x000000, (int) (160 * (1 - ms / 700.0))));
    }

    @Override protected boolean bKey(char c, int key) { return true; } // ESC no cierra el menu principal
}
