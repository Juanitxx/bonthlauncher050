package bonth.client;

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

    /** Busca por comportamiento (sin nombres) el campo float que cambia al llamar a un setter. */
    private static Field probe(Entity e, boolean yawSetter) {
        float oy = e.getYaw(), op = e.getPitch();
        try {
            Field[] all = Entity.class.getDeclaredFields();
            float[] before = new float[all.length];
            for (int i = 0; i < all.length; i++) {
                if (all[i].getType() != float.class || java.lang.reflect.Modifier.isStatic(all[i].getModifiers())) continue;
                all[i].setAccessible(true);
                before[i] = all[i].getFloat(e);
            }
            if (yawSetter) e.setYaw(oy + 37.25f); else e.setPitch(op + 11.5f);
            Field hit = null;
            for (int i = 0; i < all.length; i++) {
                if (all[i].getType() != float.class || java.lang.reflect.Modifier.isStatic(all[i].getModifiers())) continue;
                if (all[i].getFloat(e) != before[i]) { hit = all[i]; break; }
            }
            return hit;
        } catch (Throwable t) { return null; }
        finally { e.setYaw(oy); e.setPitch(op); }
    }

    private static void discover(Entity e) {
        try {
            Field fy = probe(e, true), fp = probe(e, false);
            if (fy == null || fp == null) return;
            Field[] all = Entity.class.getDeclaredFields();
            int iy = -1, ip = -1;
            for (int i = 0; i < all.length; i++) { if (all[i].equals(fy)) iy = i; if (all[i].equals(fp)) ip = i; }
            // En Entity los campos van juntos: yaw, pitch, prevYaw, prevPitch.
            if (iy < 0 || ip != iy + 1 || ip + 2 >= all.length) return;
            Field a = all[ip + 1], b = all[ip + 2];
            if (a.getType() != float.class || b.getType() != float.class) return;
            a.setAccessible(true); b.setAccessible(true);
            fPrevYaw = a; fPrevPitch = b;
        } catch (Throwable ignored) { }
    }

    private static void set(Entity e, float y, float p) {
        e.setYaw(y);
        e.setPitch(p);
        if (!looked) {
            looked = true;
            discover(e);
            e.setYaw(y); e.setPitch(p);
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

    /** El free look solo mueve la camara: la cabeza del personaje sigue donde mira su cuerpo de verdad. */
    public static void headFix(net.minecraft.client.network.AbstractClientPlayerEntity p, net.minecraft.client.render.entity.model.PlayerEntityModel m) {
        if (!active || p != MinecraftClient.getInstance().player) return;
        float rel = Math.max(-75f, Math.min(75f, net.minecraft.util.math.MathHelper.wrapDegrees(realYaw - p.bodyYaw)));
        float ry = rel * 0.017453292f, rp = realPitch * 0.017453292f;
        m.head.yaw = ry; m.head.pitch = rp;
        if (!m.head.hasChild("hat")) { m.hat.yaw = ry; m.hat.pitch = rp; }
    }
}
