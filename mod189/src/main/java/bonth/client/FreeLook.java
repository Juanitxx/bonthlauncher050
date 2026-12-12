package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;

/**
 * Free look: la camara gira alrededor del personaje sin girarlo. Durante el tick (movimiento, golpes, paquetes) el jugador tiene su
 * rotacion real; al terminar el tick y mientras se dibuja tiene la del free look, asi el mouse y la camara la mueven solos.
 */
public final class FreeLook {
    public static boolean active;
    public static float realYaw, realPitch, yaw, pitch;
    private static int before;
    private FreeLook() {}

    public static void start(Minecraft mc) {
        if (active || mc.thePlayer == null) return;
        realYaw = yaw = mc.thePlayer.rotationYaw;
        realPitch = pitch = mc.thePlayer.rotationPitch;
        before = mc.gameSettings.thirdPersonView;
        mc.gameSettings.thirdPersonView = 1;
        active = true;
    }

    public static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        if (mc.thePlayer != null) set(mc.thePlayer, realYaw, realPitch);
        mc.gameSettings.thirdPersonView = before;
    }

    private static void set(EntityPlayerSP p, float y, float pt) {
        p.rotationYaw = y; p.rotationPitch = pt;
        p.prevRotationYaw = y; p.prevRotationPitch = pt;
    }

    /** Inicio del tick: el juego y el servidor ven la rotacion real; con la camara suelta no se golpea ni se usa nada. */
    public static void beforeTick(Minecraft mc) {
        if (!active) return;
        if (mc.thePlayer == null) { active = false; return; }
        yaw = mc.thePlayer.rotationYaw; pitch = mc.thePlayer.rotationPitch;
        set(mc.thePlayer, realYaw, realPitch);
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindAttack.getKeyCode(), false);
        KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(), false);
        while (mc.gameSettings.keyBindAttack.isPressed()) { }
        while (mc.gameSettings.keyBindUseItem.isPressed()) { }
    }

    /** Fin del tick: se devuelve la rotacion libre para que la camara y el mouse la usen. */
    public static void afterTick(Minecraft mc) {
        if (!active || mc.thePlayer == null) return;
        if (mc.thePlayer.rotationYaw != realYaw || mc.thePlayer.rotationPitch != realPitch) { realYaw = mc.thePlayer.rotationYaw; realPitch = mc.thePlayer.rotationPitch; }
        set(mc.thePlayer, yaw, pitch);
    }
}
