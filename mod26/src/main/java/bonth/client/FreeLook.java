package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import java.lang.reflect.Field;

/**
 * Free look: la camara gira libre alrededor del personaje sin girarlo (igual que en 1.21.11).
 *
 * El jugador "presta" su rotacion:
 *  - durante el tick (movimiento, golpes, paquetes al servidor) tiene su rotacion REAL;
 *  - al terminar el tick y mientras se dibuja, tiene la rotacion del FREE LOOK, asi el mouse y la camara de
 *    Minecraft la mueven solos.
 */
public class FreeLook {
    public static boolean active;
    /** Rotacion real del jugador (hacia donde mira su cuerpo) y rotacion libre de la camara. */
    public static float realYaw, realPitch, yaw, pitch;
    private static Object before;
    public static int swaps;
    public static boolean prevOk;

    private static Field fPrevYaw, fPrevPitch;
    private static boolean looked;

    private static Field probe(Entity e, boolean yawSetter) {
        float oy = e.getYRot(), op = e.getXRot();
        try {
            Field[] all = Entity.class.getDeclaredFields();
            float[] before = new float[all.length];
            for (int i = 0; i < all.length; i++) {
                if (all[i].getType() != float.class || java.lang.reflect.Modifier.isStatic(all[i].getModifiers())) continue;
                all[i].setAccessible(true);
                before[i] = all[i].getFloat(e);
            }
            if (yawSetter) e.setYRot(oy + 37.25f); else e.setXRot(op + 11.5f);
            Field hit = null;
            for (int i = 0; i < all.length; i++) {
                if (all[i].getType() != float.class || java.lang.reflect.Modifier.isStatic(all[i].getModifiers())) continue;
                if (all[i].getFloat(e) != before[i]) { hit = all[i]; break; }
            }
            return hit;
        } catch (Throwable t) { return null; }
        finally { e.setYRot(oy); e.setXRot(op); }
    }

    private static void discover(Entity e) {
        try {
            Field fy = probe(e, true), fp = probe(e, false);
            if (fy == null || fp == null) return;
            Field[] all = Entity.class.getDeclaredFields();
            int iy = -1, ip = -1;
            for (int i = 0; i < all.length; i++) { if (all[i].equals(fy)) iy = i; if (all[i].equals(fp)) ip = i; }
            // En Entity los campos van juntos: yRot, xRot, yRotO, xRotO.
            if (iy < 0 || ip != iy + 1 || ip + 2 >= all.length) return;
            Field a = all[ip + 1], b = all[ip + 2];
            if (a.getType() != float.class || b.getType() != float.class) return;
            a.setAccessible(true); b.setAccessible(true);
            fPrevYaw = a; fPrevPitch = b;
        } catch (Throwable ignored) { }
    }

    private static void set(Entity e, float y, float p) {
        e.setYRot(y);
        e.setXRot(p);
        if (!looked) {
            looked = true;
            discover(e);
            e.setYRot(y); e.setXRot(p);
            prevOk = fPrevYaw != null && fPrevPitch != null;
        }
        try {
            if (fPrevYaw != null) fPrevYaw.setFloat(e, y);
            if (fPrevPitch != null) fPrevPitch.setFloat(e, p);
        } catch (Throwable ignored) { }
    }

    /** La opcion de camara (CameraType) se maneja por reflexion: el nombre del metodo varia entre 26.x. */
    private static Object camera(Minecraft mc) {
        Object o = R26.call(mc.options, "getCameraType");
        return o;
    }
    private static void setCamera(Minecraft mc, Object type) {
        if (type != null) R26.call(mc.options, "setCameraType", type);
    }
    private static Object thirdPersonBack() {
        for (Class<?> c : new Class<?>[]{ net.minecraft.client.CameraType.class }) {
            for (Object k : c.getEnumConstants()) if (k.toString().equals("THIRD_PERSON_BACK")) return k;
        }
        return null;
    }

    public static void start(Minecraft mc) {
        if (active || mc.player == null) return;
        realYaw = yaw = mc.player.getYRot();
        realPitch = pitch = mc.player.getXRot();
        before = camera(mc);
        setCamera(mc, thirdPersonBack());
        active = true;
    }

    public static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        if (mc == null) return;
        if (mc.player != null) set(mc.player, realYaw, realPitch);
        setCamera(mc, before);
    }

    /** Inicio del tick: el juego (y el servidor) ven la rotacion real. */
    public static void beforeTick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null) { active = false; return; }
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        set(mc.player, realYaw, realPitch);
        // Con la camara suelta no se golpea ni se usa nada.
        Object atk = R26.field(mc.options, "keyAttack"), use = R26.field(mc.options, "keyUse");
        R26.call(atk, "setDown", false);
        R26.call(use, "setDown", false);
        for (int i = 0; i < 20 && Boolean.TRUE.equals(R26.call(atk, "consumeClick")); i++) { }
        for (int i = 0; i < 20 && Boolean.TRUE.equals(R26.call(use, "consumeClick")); i++) { }
    }

    /** Fin del tick: se le devuelve al jugador la rotacion libre para que la camara y el mouse la usen. */
    public static void afterTick(Minecraft mc) {
        if (!active || mc.player == null) return;
        if (mc.player.getYRot() != realYaw || mc.player.getXRot() != realPitch) { realYaw = mc.player.getYRot(); realPitch = mc.player.getXRot(); }
        set(mc.player, yaw, pitch);
        swaps++;
    }

    /** El free look solo mueve la camara: la cabeza del personaje sigue donde mira su cuerpo de verdad. */
    public static void headFix(net.minecraft.client.player.AbstractClientPlayer p, net.minecraft.client.model.player.PlayerModel m) {
        if (!active || p != Minecraft.getInstance().player) return;
        float rel = Math.max(-75f, Math.min(75f, net.minecraft.util.Mth.wrapDegrees(realYaw - p.yBodyRot)));
        float ry = rel * 0.017453292f, rp = realPitch * 0.017453292f;
        m.head.yRot = ry; m.head.xRot = rp;
        if (!m.head.hasChild("hat")) { m.hat.yRot = ry; m.hat.xRot = rp; }
    }
}
