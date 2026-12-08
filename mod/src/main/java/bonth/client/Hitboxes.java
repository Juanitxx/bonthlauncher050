package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Hitbox: usa la oficial del juego (la de F3+B) en todas las versiones. No dibuja nada propio. */
public class Hitboxes {
    private static boolean on;

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean want = mc.player != null && mc.world != null && Module.HITBOX.on();
        try {
            if (want != on) { Compat.vanillaHitbox(want); on = want; }
        } catch (Throwable t) { on = want; }
    }
}
