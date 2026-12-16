package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.util.Identifier;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Motion Blur (1.19.4 a 1.21.1): carga un efecto de pantalla que mezcla cada cuadro con el anterior.
 *  El metodo de Minecraft que carga efectos cambia de nombre, asi que se busca por su forma: void (Identifier). */
public final class MotionBlur {
    private MotionBlur() {}
    private static Method load;
    private static boolean searched;
    private static String current;
    private static Object camera;

    public static void tick(MinecraftClient mc) {
        if (!Compat.MOTION_OK || mc.gameRenderer == null) return;
        boolean on = Module.MOTIONBLUR.on() && mc.world != null;
        String want = on ? "minecraft:shaders/post/bonth_motion" + Math.max(1, Math.min(9, (int) Module.MOTIONBLUR.num("amount"))) + ".json" : null;
        Object cam = mc.getCameraEntity();
        // Minecraft quita el efecto al cambiar de camara (por ejemplo al reaparecer): se vuelve a poner
        if (java.util.Objects.equals(want, current) && (want == null || cam == camera)) return;
        camera = cam;
        if (!searched) {
            searched = true;
            for (Method m : GameRenderer.class.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!Modifier.isStatic(m.getModifiers()) && p.length == 1 && p[0] == Identifier.class && m.getReturnType() == void.class) { m.setAccessible(true); load = m; break; }
            }
        }
        if (load == null) return;
        try {
            // para quitarlo se pide un efecto que no existe: Minecraft cierra el actual y no dibuja ninguno
            load.invoke(mc.gameRenderer, Identifier.tryParse(want != null ? want : "bonthclient:shaders/post/off.json"));
        } catch (Throwable t) { System.err.println("[Bonth] motion blur: " + t); }
        current = want;
    }
}
