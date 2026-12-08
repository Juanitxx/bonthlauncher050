package bonth.client;

import java.util.concurrent.ConcurrentHashMap;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Registro de que ganchos (mixins) se aplicaron de verdad en esta version del juego. Se escribe una vez en el log. */
public class Hooks {
    private static final ConcurrentHashMap<String, Integer> HITS = new ConcurrentHashMap<>();
    private static boolean reported;
    private static int ticks;

    private static int worldTicks;
    /** True cuando llevamos un rato dentro del mundo: da tiempo a que los ganchos de FOV se apliquen antes de usar el camino alternativo. */
    public static boolean tickedLongEnough() { return worldTicks > 60; }

    public static void hit(String id) { HITS.merge(id, 1, Integer::sum); }
    public static int hits(String id) { return HITS.getOrDefault(id, 0); }

    /** True si la clase tiene un metodo con ese nombre (sirve para elegir el camino alternativo cuando no existe). */
    public static boolean has(String cls, String method) {
        try {
            for (java.lang.reflect.Method m : Class.forName(cls).getDeclaredMethods()) if (m.getName().equals(method)) return true;
        } catch (Throwable t) { }
        return false;
    }

    /** Escribe una vez, a los ~20 s dentro de un mundo, que ganchos se activaron. */
    public static void tick(boolean inWorld) {
        if (inWorld) worldTicks++; else worldTicks = 0;
        if (reported || !inWorld || ++ticks < 400) return;
        reported = true;
        System.err.println("[Bonth] ganchos activos: " + new java.util.TreeMap<>(HITS)
            + " | GameRenderer.getFov=" + has("net.minecraft.client.renderer.GameRenderer", "getFov")
            + " Camera.getFov=" + has("net.minecraft.client.Camera", "getFov")
            + " GameRenderer.bobHurt=" + has("net.minecraft.client.renderer.GameRenderer", "bobHurt"));
    }

    private static Boolean cameraMine;
    /** True si GameRenderer ya no tiene getFov: entonces el zoom se aplica en Camera. */
    public static boolean cameraMine() {
        if (cameraMine == null) cameraMine = !has("net.minecraft.client.renderer.GameRenderer", "getFov");
        return cameraMine;
    }

    /** Aplica el zoom al FOV que devuelve el juego (float o double, en grados) y guarda el FOV real para los waypoints. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void fov(CallbackInfoReturnable<?> cr) {
        CallbackInfoReturnable<Object> cir = (CallbackInfoReturnable) cr;
        Object v = cir.getReturnValue();
        double d = v instanceof Float f ? f : v instanceof Double db ? db : -1;
        if (d < 5 || d > 179) return; // no es un FOV en grados
        hit("fov");
        if (Module.ZOOM.on()) {
            double z = Zoom.factor(Bonth.zoomKey != null && R26.down(Bonth.zoomKey));
            if (z > 1.001) { d /= z; cir.setReturnValue(v instanceof Float ? (Object) (float) d : (Object) d); }
        }
        Waypoints.fov = d;
    }

    /** Time Changer en 26.x: la hora del dia que se ve es la configurada (se conserva el numero de dia). */
    public static long time(long orig) {
        long t = (long) Module.TIMECHANGER.num("time");
        return Math.floorDiv(orig, 24000L) * 24000L + t;
    }
}
