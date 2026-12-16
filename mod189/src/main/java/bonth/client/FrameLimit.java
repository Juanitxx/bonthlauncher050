package bonth.client;

/** Ajustes > Rendimiento: con el juego en segundo plano baja los FPS (menos calor y consumo). */
public final class FrameLimit {
    private FrameLimit() {}
    private static long last;

    public static void frame() {
        long now = System.nanoTime();
        boolean active = true;
        try { active = org.lwjgl.opengl.Display.isActive(); } catch (Throwable ignored) { }
        if (!Config.data.limitUnfocused || active) { last = now; return; }
        long target = 1000000000L / Math.max(5, Config.data.unfocusedFps), wait = target - (now - last);
        if (wait > 0 && wait < 1000000000L) {
            try { Thread.sleep(wait / 1000000L, (int) (wait % 1000000L)); } catch (InterruptedException ignored) { }
        }
        last = System.nanoTime();
    }
}
