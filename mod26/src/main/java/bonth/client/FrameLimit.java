package bonth.client;

import net.minecraft.client.Minecraft;

/** Ajustes > Rendimiento: con el juego en segundo plano baja los FPS (menos calor y consumo). */
public final class FrameLimit {
    private FrameLimit() {}
    private static long last;

    public static void frame(Minecraft mc) {
        long now = System.nanoTime();
        if (!Config.data.limitUnfocused || !Boolean.FALSE.equals(R26.call(mc, "isWindowActive"))) { last = now; return; }
        long target = 1_000_000_000L / Math.max(5, Config.data.unfocusedFps), wait = target - (now - last);
        if (wait > 0 && wait < 1_000_000_000L) {
            try { Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L)); } catch (InterruptedException ignored) { }
        }
        last = System.nanoTime();
    }
}
