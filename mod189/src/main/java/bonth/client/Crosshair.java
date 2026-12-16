package bonth.client;


/** Mira personalizada: varios estilos con tamano, hueco, grosor, color, contorno y transparencia. Se usa en el juego y en la vista previa del menu. */
public class Crosshair {
    public static final String[] STYLES = {"Cruz", "Punto", "Cruz con punto", "Cruz en T", "Cuadrado", "Circulo", "Diamante", "Dibujada"};
    /** Mira al apuntar a un jugador: la misma o cambiar a otro estilo. */
    public static final String[] TSTYLES = {"Misma", "Cruz", "Punto", "Cruz con punto", "Cruz en T", "Cuadrado", "Circulo", "Diamante", "Dibujada"};
    public static final int G = 15, DRAWN = 7;
    public static final class P {
        final int style, size, gap, thick, color, alpha; final boolean outline, dot;
        public P(int style, int size, int gap, int thick, int color, boolean outline, boolean dot, int alpha) { this.style = style; this.size = size; this.gap = gap; this.thick = thick; this.color = color; this.outline = outline; this.dot = dot; this.alpha = alpha; }
    }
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
        int col = Config.pick(m.num("color"));
        int style = (int) m.num("style");
        if (live && onPlayer()) {
            if (m.flag("tgt")) col = Config.pick(m.num("tcolor"));
            int ts = (int) m.num("tstyle");
            if (ts > 0) style = ts - 1;
        }
        return new P(style, (int) m.num("size"), (int) m.num("gap"), (int) m.num("thick"), col, m.flag("outline"), m.flag("dot"), (int) m.num("alpha"));
    }

    private static boolean onPlayer() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        return mc.thePlayer != null && mc.objectMouseOver != null && mc.objectMouseOver.entityHit instanceof net.minecraft.entity.player.EntityPlayer && mc.objectMouseOver.entityHit != mc.thePlayer;
    }

    public static void apply(Object[] pr) {
        Config.State st = Module.CROSSHAIR.state();
        String[] keys = {"style", "size", "gap", "thick", "color", "outline", "dot", "alpha"};
        for (int i = 0; i < keys.length; i++) {
            Object v = pr[i + 1];
            st.opts.put(keys[i], v instanceof Boolean ? (((Boolean) v) ? 1.0 : 0.0) : ((Number) v).doubleValue());
        }
    }

    public static P of(Object[] pr) {
        return new P((Integer) pr[1], (Integer) pr[2], (Integer) pr[3], (Integer) pr[4], Config.COLORS[(Integer) pr[5]], (Boolean) pr[6], (Boolean) pr[7], (Integer) pr[8]);
    }

    public static void draw(int cx, int cy, P p) {
        int col = (Math.max(10, Math.min(100, p.alpha)) * 255 / 100) << 24 | (p.color & 0xFFFFFF);
        if (p.style == DRAWN) { drawGrid(cx, cy, grid(), Math.max(1, p.thick), col, p.outline); return; }
        if (p.outline) shape(cx, cy, p, 0xFF000000, 1);
        shape(cx, cy, p, col, 0);
    }

    private static void r(int x0, int y0, int x1, int y1, int col, int grow) { Draw.fill(x0 - grow, y0 - grow, x1 + grow, y1 + grow, col); }

    /** Cuadricula de la mira dibujada (si esta vacia, una cruz). */
    public static boolean[] grid() {
        boolean[] g = new boolean[G * G];
        String s = Config.data.crossPix;
        if (s == null || s.length() != G * G || s.indexOf('1') < 0) return pattern(0);
        for (int i = 0; i < G * G; i++) g[i] = s.charAt(i) == '1';
        return g;
    }
    public static void setGrid(boolean[] g) { StringBuilder b = new StringBuilder(); for (boolean v : g) b.append(v ? '1' : '0'); Config.data.crossPix = b.toString(); }
    public static final String[] PATTERNS = {"Cruz", "Punto", "Cuadro", "Equis", "Circulo", "Esquinas", "Flecha", "Mas grande"};
    /** Dibujos de ejemplo para empezar a editar. */
    public static boolean[] pattern(int k) {
        boolean[] g = new boolean[G * G]; int c = G / 2;
        java.util.function.BiConsumer<Integer, Integer> p = (x, y) -> { if (x >= 0 && y >= 0 && x < G && y < G) g[y * G + x] = true; };
        switch (k) {
            case 0: for (int i = 2; i <= 5; i++) { p.accept(c - i, c); p.accept(c + i, c); p.accept(c, c - i); p.accept(c, c + i); } break;
            case 1: p.accept(c, c); p.accept(c - 1, c); p.accept(c + 1, c); p.accept(c, c - 1); p.accept(c, c + 1); break;
            case 2: for (int i = -4; i <= 4; i++) { p.accept(c + i, c - 4); p.accept(c + i, c + 4); p.accept(c - 4, c + i); p.accept(c + 4, c + i); } p.accept(c, c); break;
            case 3: for (int i = 2; i <= 5; i++) { p.accept(c - i, c - i); p.accept(c + i, c - i); p.accept(c - i, c + i); p.accept(c + i, c + i); } break;
            case 4: for (int a = 0; a < 48; a++) { double t = a * Math.PI * 2 / 48; p.accept(c + (int) Math.round(Math.cos(t) * 5), c + (int) Math.round(Math.sin(t) * 5)); } p.accept(c, c); break;
            case 5: for (int s1 : new int[]{-1, 1}) for (int s2 : new int[]{-1, 1}) { p.accept(c + 4 * s1, c + 4 * s2); p.accept(c + 3 * s1, c + 4 * s2); p.accept(c + 4 * s1, c + 3 * s2); } p.accept(c, c); break;
            case 6: p.accept(c, c); for (int i = 1; i <= 4; i++) { p.accept(c - i, c + i); p.accept(c + i, c + i); } break;
            default: for (int i = 1; i <= 7; i++) { p.accept(c - i, c); p.accept(c + i, c); p.accept(c, c - i); p.accept(c, c + i); } p.accept(c - 1, c - 1); p.accept(c + 1, c - 1); p.accept(c - 1, c + 1); p.accept(c + 1, c + 1);
        }
        return g;
    }
    /** Dibuja la cuadricula: cada celda = px pixeles. */
    public static void drawGrid(int cx, int cy, boolean[] g, int px, int col, boolean outline) {
        int x0 = cx - (G * px) / 2, y0 = cy - (G * px) / 2;
        if (outline) for (int i = 0; i < G * G; i++) if (g[i]) Draw.fill(x0 + (i % G) * px - 1, y0 + (i / G) * px - 1, x0 + (i % G) * px + px + 1, y0 + (i / G) * px + px + 1, 0xFF000000);
        for (int i = 0; i < G * G; i++) if (g[i]) Draw.fill(x0 + (i % G) * px, y0 + (i / G) * px, x0 + (i % G) * px + px, y0 + (i / G) * px + px, col);
    }

    private static void shape(int cx, int cy, P p, int col, int g) {
        int t = Math.max(1, p.thick), h = t / 2, s = Math.max(1, p.size), gap = Math.max(0, p.gap);
        boolean cross = p.style == 0 || p.style == 2 || p.style == 3;
        if (cross) {
            r(cx - gap - s, cy - h, cx - gap, cy - h + t, col, g);
            r(cx + gap + 1, cy - h, cx + gap + 1 + s, cy - h + t, col, g);
            if (p.style != 3) r(cx - h, cy - gap - s, cx - h + t, cy - gap, col, g);
            r(cx - h, cy + gap + 1, cx - h + t, cy + gap + 1 + s, col, g);
        }
        if (p.style == 1 || p.style == 2 || p.dot) r(cx - h, cy - h, cx - h + t, cy - h + t, col, g);
        if (p.style == 4) {
            int d = gap + s;
            r(cx - d, cy - d, cx + d + 1, cy - d + t, col, g);
            r(cx - d, cy + d + 1 - t, cx + d + 1, cy + d + 1, col, g);
            r(cx - d, cy - d, cx - d + t, cy + d + 1, col, g);
            r(cx + d + 1 - t, cy - d, cx + d + 1, cy + d + 1, col, g);
        }
        if (p.style == 5) {
            int rad = gap + s;
            int steps = Math.max(24, rad * 8);
            for (int i = 0; i < steps; i++) {
                double a = Math.PI * 2 * i / steps;
                int x = cx + (int) Math.round(Math.cos(a) * rad), y = cy + (int) Math.round(Math.sin(a) * rad);
                r(x, y, x + t, y + t, col, g);
            }
        }
        if (p.style == 6) {
            int rad = gap + s;
            for (int i = 0; i <= rad; i++) {
                r(cx + i, cy - rad + i, cx + i + t, cy - rad + i + t, col, g);
                r(cx - i, cy - rad + i, cx - i + t, cy - rad + i + t, col, g);
                r(cx + i, cy + rad - i, cx + i + t, cy + rad - i + t, col, g);
                r(cx - i, cy + rad - i, cx - i + t, cy + rad - i + t, col, g);
            }
        }
    }
}
