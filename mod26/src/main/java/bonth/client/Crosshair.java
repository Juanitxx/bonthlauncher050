package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Mira personalizada: varios estilos con tamano, hueco, grosor, color, contorno y transparencia. Se usa en el juego y en la vista previa del menu. */
public class Crosshair {
    public static final String[] STYLES = {"Cruz", "Punto", "Cruz con punto", "Cruz en T", "Cuadrado", "Circulo", "Diamante"};
    public record P(int style, int size, int gap, int thick, int color, boolean outline, boolean dot, int alpha) {}
    /** Ejemplos listos para elegir: {nombre, estilo, largo, hueco, grosor, color, contorno, punto, opacidad}. */
    public static final Object[][] PRESETS = {
        {"Clasica", 0, 5, 2, 1, 7, false, false, 100},
        {"Punto", 1, 2, 0, 2, 7, true, false, 100},
        {"Tactica", 2, 4, 3, 1, 3, true, true, 100},
        {"Cruz en T", 3, 5, 2, 1, 5, true, false, 100},
        {"Cuadrada", 4, 5, 0, 1, 2, false, false, 90},
        {"Circulo", 5, 4, 1, 1, 4, true, true, 100},
        {"Diamante", 6, 5, 0, 1, 6, false, false, 100}
    };

    /** Mira de Bonth. En el juego (live) cambia de color si apuntas a otro jugador. */
    public static P current() { return current(false); }

    public static P current(boolean live) {
        Module m = Module.CROSSHAIR;
        int col = Config.COLORS[Math.floorMod((int) m.num("color"), Config.COLORS.length)];
        if (live && m.flag("tgt") && onPlayer()) col = Config.COLORS[Math.floorMod((int) m.num("tcolor"), Config.COLORS.length)];
        return new P((int) m.num("style"), (int) m.num("size"), (int) m.num("gap"), (int) m.num("thick"), col, m.flag("outline"), m.flag("dot"), (int) m.num("alpha"));
    }

    private static boolean onPlayer() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.player != null && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e
            && e.getEntity() instanceof net.minecraft.world.entity.player.Player p && p != mc.player;
    }

    public static void apply(Object[] pr) {
        Config.State st = Module.CROSSHAIR.state();
        String[] keys = {"style", "size", "gap", "thick", "color", "outline", "dot", "alpha"};
        for (int i = 0; i < keys.length; i++) {
            Object v = pr[i + 1];
            st.opts.put(keys[i], v instanceof Boolean b ? (b ? 1.0 : 0.0) : ((Number) v).doubleValue());
        }
    }

    public static P of(Object[] pr) {
        return new P((Integer) pr[1], (Integer) pr[2], (Integer) pr[3], (Integer) pr[4], Config.COLORS[(Integer) pr[5]], (Boolean) pr[6], (Boolean) pr[7], (Integer) pr[8]);
    }

    public static void draw(GuiGraphicsExtractor c, int cx, int cy, P p) {
        int col = (Math.max(10, Math.min(100, p.alpha)) * 255 / 100) << 24 | (p.color & 0xFFFFFF);
        if (p.outline) shape(c, cx, cy, p, 0xFF000000, 1);
        shape(c, cx, cy, p, col, 0);
    }

    private static void r(GuiGraphicsExtractor c, int x0, int y0, int x1, int y1, int col, int grow) { c.fill(x0 - grow, y0 - grow, x1 + grow, y1 + grow, col); }

    private static void shape(GuiGraphicsExtractor c, int cx, int cy, P p, int col, int g) {
        int t = Math.max(1, p.thick), h = t / 2, s = Math.max(1, p.size), gap = Math.max(0, p.gap);
        boolean cross = p.style == 0 || p.style == 2 || p.style == 3;
        if (cross) {
            r(c, cx - gap - s, cy - h, cx - gap, cy - h + t, col, g);
            r(c, cx + gap + 1, cy - h, cx + gap + 1 + s, cy - h + t, col, g);
            if (p.style != 3) r(c, cx - h, cy - gap - s, cx - h + t, cy - gap, col, g);
            r(c, cx - h, cy + gap + 1, cx - h + t, cy + gap + 1 + s, col, g);
        }
        if (p.style == 1 || p.style == 2 || p.dot) r(c, cx - h, cy - h, cx - h + t, cy - h + t, col, g);
        if (p.style == 4) {
            int d = gap + s;
            r(c, cx - d, cy - d, cx + d + 1, cy - d + t, col, g);
            r(c, cx - d, cy + d + 1 - t, cx + d + 1, cy + d + 1, col, g);
            r(c, cx - d, cy - d, cx - d + t, cy + d + 1, col, g);
            r(c, cx + d + 1 - t, cy - d, cx + d + 1, cy + d + 1, col, g);
        }
        if (p.style == 5) {
            int rad = gap + s;
            int steps = Math.max(24, rad * 8);
            for (int i = 0; i < steps; i++) {
                double a = Math.PI * 2 * i / steps;
                int x = cx + (int) Math.round(Math.cos(a) * rad), y = cy + (int) Math.round(Math.sin(a) * rad);
                r(c, x, y, x + t, y + t, col, g);
            }
        }
        if (p.style == 6) {
            int rad = gap + s;
            for (int i = 0; i <= rad; i++) {
                r(c, cx + i, cy - rad + i, cx + i + t, cy - rad + i + t, col, g);
                r(c, cx - i, cy - rad + i, cx - i + t, cy - rad + i + t, col, g);
                r(c, cx + i, cy + rad - i, cx + i + t, cy + rad - i + t, col, g);
                r(c, cx - i, cy + rad - i, cx - i + t, cy + rad - i + t, col, g);
            }
        }
    }
}
