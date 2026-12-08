package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Pantalla de carga de Bonth: se dibuja encima de la de Mojang mientras carga el juego. */
public class BonthSplash {
    private static long start = -1;

    public static void render(GuiGraphicsExtractor c) {
        if (Bonth.splashFailed) return;
        // 26.3+ (SDL): mientras Minecraft recarga los recursos no se piden texturas propias (logo, fondo); se sospecha que eso
        // tumba el juego de forma nativa (codigo 3221225477 justo al cargar unifont). Ahi se ve la carga normal de Mojang.
        if (R26.sdl()) return;
        try { draw(c); } catch (Throwable e) { Bonth.splashFailed = true; System.err.println("[Bonth] Pantalla de carga desactivada: " + e); }
    }

    private static void draw(GuiGraphicsExtractor c) {
        Minecraft mc = Minecraft.getInstance();
        if (overlay(mc) == null) return; // la carga ya termino
        if (start < 0) { start = System.currentTimeMillis(); MenuMusic.start(); }
        int w = c.guiWidth(), h = c.guiHeight();
        double t = (System.currentTimeMillis() - start) / 1000.0;
        Draw.background(c, w, h);
        Draw.snow(c, w, h);
        int size = 64, bob = (int) Math.round(Math.sin(t * 2) * 2);
        Draw.logo(c, w / 2 - size / 2, h / 2 - 54 + bob, size);
        if (fontReady(mc)) Draw.center(c, "Iniciando Bonth Client", w / 2, h / 2 + 22, -1); // mientras la fuente no carga, el juego dibuja cuadritos
        int bw = 150, bx = w / 2 - bw / 2, by = h / 2 + 38;
        Draw.round(c, bx, by, bw, 5, 2, 0x55FFFFFF);
        double p = 1 - Math.exp(-t / 3.5);
        Draw.round(c, bx, by, Math.max(4, (int) (bw * p)), 5, 2, Config.color());
    }

    private static boolean fontOk;
    /** La fuente esta cargada cuando una "i" y una "W" miden distinto (si no, todas las letras son el mismo cuadrito). */
    private static boolean fontReady(Minecraft mc) {
        if (fontOk) return true;
        try { fontOk = mc.font != null && mc.font.width("i") != mc.font.width("W"); } catch (Throwable t) { }
        return fontOk;
    }

    static boolean loading(Minecraft mc) { try { return overlay(mc) != null; } catch (Throwable t) { return false; } }

    /** La pantalla de carga activa de Minecraft; en 26.2+ se movio a Gui, por eso se busca por reflexion. */
    private static Object overlay(Minecraft mc) {
        Object o = R26.call(mc, "getOverlay");
        if (o == null) o = R26.field(mc, "overlay");
        Object gui = R26.field(mc, "gui");
        if (o == null && gui != null) { o = R26.call(gui, "getOverlay"); if (o == null) o = R26.field(gui, "overlay"); }
        return o;
    }
}
