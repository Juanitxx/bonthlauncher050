package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import java.lang.reflect.Field;

/**
 * Free look: la camara gira libre alrededor del personaje sin girarlo.
 *
 * No se engancha a la camara ni al mouse (cada version los cambia). En su lugar el jugador "presta" su rotacion:
 *  - durante el tick (movimiento, golpes, paquetes al servidor) el jugador tiene su rotacion REAL;
 *  - al terminar el tick y mientras se dibuja, el jugador tiene la rotacion del FREE LOOK, asi el mouse y la camara de
 *    Minecraft la mueven solos, igual que siempre.
 */
public class FreeLook {
    public static boolean active;
    /** Rotacion real del jugador (hacia donde mira su cuerpo) y rotacion libre de la camara. */
    public static float realYaw, realPitch, yaw, pitch;
    private static Perspective before;
    /** Diagnostico: ticks intercambiados y si se pudo fijar la rotacion previa (para que la camara no tiemble). */
    public static int swaps;
    public static boolean prevOk;

    private static Field fPrevYaw, fPrevPitch;
    private static boolean looked;

    private static Field field(String... names) {
        for (String n : names) {
            try {
                String real = FabricLoader.getInstance().getMappingResolver().mapFieldName("named", "net.minecraft.entity.Entity", n, "F");
                Field f = Entity.class.getDeclaredField(real);
                f.setAccessible(true);
                return f;
            } catch (Throwable ignored) { }
        }
        return null;
    }

    private static void set(Entity e, float y, float p) {
        e.setYaw(y);
        e.setPitch(p);
        if (!looked) {
            looked = true;
            fPrevYaw = field("prevYaw", "lastYaw");
            fPrevPitch = field("prevPitch", "lastPitch");
            prevOk = fPrevYaw != null && fPrevPitch != null;
        }
        try {
            if (fPrevYaw != null) fPrevYaw.setFloat(e, y);
            if (fPrevPitch != null) fPrevPitch.setFloat(e, p);
        } catch (Throwable ignored) { }
    }

    public static void start(MinecraftClient mc) {
        if (active || mc.player == null) return;
        realYaw = yaw = mc.player.getYaw();
        realPitch = pitch = mc.player.getPitch();
        before = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        active = true;
    }

    public static void stop(MinecraftClient mc) {
        if (!active) return;
        active = false;
        if (mc == null) return;
        if (mc.player != null) set(mc.player, realYaw, realPitch);
        mc.options.setPerspective(before);
    }

    /** Inicio del tick: el juego (y el servidor) ven la rotacion real. */
    public static void beforeTick(MinecraftClient mc) {
        if (!active) return;
        if (mc.player == null) { active = false; return; }
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        set(mc.player, realYaw, realPitch);
        // Con la camara suelta no se golpea ni se usa nada (se apuntaria hacia donde mira la camara, no el personaje).
        mc.options.attackKey.setPressed(false);
        mc.options.useKey.setPressed(false);
        while (mc.options.attackKey.wasPressed()) { }
        while (mc.options.useKey.wasPressed()) { }
    }

    /** Fin del tick: se le devuelve al jugador la rotacion libre para que la camara y el mouse la usen. */
    public static void afterTick(MinecraftClient mc) {
        if (!active || mc.player == null) return;
        // Si el servidor lo giro (teletransporte, etc.) esa pasa a ser su rotacion real.
        if (mc.player.getYaw() != realYaw || mc.player.getPitch() != realPitch) { realYaw = mc.player.getYaw(); realPitch = mc.player.getPitch(); }
        set(mc.player, yaw, pitch);
        swaps++;
    }
}
