package bonth.client;

/** Datos compartidos por varios modulos del HUD. */
public class Stats {
    public static double speed;
    public static int combo;
    public static double reach;
    public static long joinedAt;
    // Cronometro: 0 = parado, 1 = corriendo
    public static boolean swRunning;
    public static long swStart, swElapsed;

    public static void stopwatchPress() {
        long now = System.currentTimeMillis();
        if (!swRunning && swElapsed == 0) { swRunning = true; swStart = now; }
        else if (swRunning) { swRunning = false; swElapsed += now - swStart; }
        else { swElapsed = 0; }
    }

    public static long stopwatch() { return swElapsed + (swRunning ? System.currentTimeMillis() - swStart : 0); }
}
