package bonth.client;

/** Zoom suave: el aumento sube y baja poco a poco en vez de saltar. */
public class Zoom {
    private static double cur = 1;
    private static long last;

    /** Aumento actual (1 = sin zoom). Se llama una vez por cuadro. */
    public static double factor(boolean pressed) {
        double target = pressed ? Math.max(1, Module.ZOOM.num("factor")) : 1;
        long now = System.nanoTime();
        double dt = last == 0 ? 0.016 : Math.min(0.1, (now - last) / 1e9);
        last = now;
        double smooth = Module.ZOOM.num("smooth");
        if (smooth <= 0.01) cur = target;
        else cur += (target - cur) * (1 - Math.exp(-dt * smooth * 2.4));
        if (Math.abs(cur - target) < 0.003) cur = target;
        return cur;
    }
}
