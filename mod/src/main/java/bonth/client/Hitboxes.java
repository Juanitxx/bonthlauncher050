package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Hitbox: prende las hitbox de F3+B y las pinta del color elegido. El color lo pone HitboxColorMixin dentro del propio dibujo
 *  de Minecraft (como HitBox+), asi que no dibuja nada extra ni cuesta FPS. */
public class Hitboxes {
    private static boolean on;

    public static void render(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean want = mc.player != null && mc.world != null && Module.HITBOX.on();
        try {
            if (want != on) { Compat.vanillaHitbox(want); on = want; }
        } catch (Throwable t) { on = want; }
    }

    /** Color elegido (0xRRGGBB), o -1 si hay que dejar el blanco de Minecraft. */
    public static int color() {
        if (!Module.HITBOX.on()) return -1;
        int c = Config.COLORS[Math.floorMod((int) Module.HITBOX.num("color"), Config.COLORS.length)] & 0xFFFFFF;
        return c == 0xFFFFFF ? -1 : c;
    }
}
