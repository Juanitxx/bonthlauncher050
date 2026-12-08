package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Hitbox: usa la oficial del juego (la de F3+B) en todas las versiones. No dibuja nada propio. */
public class Hitboxes {
    private static boolean on;

    public static void render(GuiGraphicsExtractor c) {
        Minecraft mc = Minecraft.getInstance();
        boolean want = mc.player != null && mc.level != null && Module.HITBOX.on();
        try {
            if (want != on) { Compat.vanillaHitbox(want); on = want; }
        } catch (Throwable t) { on = want; }
    }
}
