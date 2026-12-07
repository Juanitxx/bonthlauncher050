package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

/** Pantalla de carga de Bonth: se dibuja encima de la de Mojang mientras carga el juego. */
public class BonthSplash {
    private static long start = -1;

    public static void render(DrawContext c) {
        if (Bonth.splashFailed) return;
        try { draw(c); } catch (Throwable e) { Bonth.splashFailed = true; System.err.println("[Bonth] Pantalla de carga desactivada: " + e); }
    }

    private static void draw(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getOverlay() == null) return; // la carga ya termino
        if (start < 0) { start = System.currentTimeMillis(); MenuMusic.start(); }
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        double t = (System.currentTimeMillis() - start) / 1000.0;
        Draw.background(c, w, h);
        Draw.snow(c, w, h);
        int size = 64, bob = (int) Math.round(Math.sin(t * 2) * 2);
        Draw.logo(c, w / 2 - size / 2, h / 2 - 54 + bob, size);
        Draw.center(c, "Iniciando Bonth Launcher", w / 2, h / 2 + 22, -1);
        int bw = 150, bx = w / 2 - bw / 2, by = h / 2 + 38;
        Draw.round(c, bx, by, bw, 5, 2, 0x55FFFFFF);
        double p = 1 - Math.exp(-t / 3.5);
        Draw.round(c, bx, by, Math.max(4, (int) (bw * p)), 5, 2, Config.color());
    }
}
