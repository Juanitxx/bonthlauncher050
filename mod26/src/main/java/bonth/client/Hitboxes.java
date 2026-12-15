package bonth.client;

/** Hitbox: la de F3+B (la prende Hitbox26) pintada del color elegido. El color lo pone HitboxColorMixin dentro del propio dibujo
 *  de Minecraft (como HitBox+), asi que no dibuja nada extra ni cuesta FPS. */
public class Hitboxes {
    /** Color elegido (0xRRGGBB), o -1 si hay que dejar el blanco de Minecraft. */
    public static int color() {
        if (!Module.HITBOX.on()) return -1;
        int c = Config.COLORS[Math.floorMod((int) Module.HITBOX.num("color"), Config.COLORS.length)] & 0xFFFFFF;
        return c == 0xFFFFFF ? -1 : c;
    }
}
