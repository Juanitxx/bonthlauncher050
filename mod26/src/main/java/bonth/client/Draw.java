package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;

public class Draw {
    public static final Identifier LOGO = Identifier.tryParse("bonthclient" + ":" + "textures/gui/logo.png");
    public static final Identifier BG = Identifier.tryParse("bonthclient" + ":" + "textures/gui/background.png");

    private static final java.util.HashMap<Integer, int[]> INSETS = new java.util.HashMap<>();
    /** Recorte de cada fila de la esquina para un radio dado (se calcula una vez; antes se hacia una raiz cuadrada por fila y por cuadro). */
    private static int[] insets(int r) {
        return INSETS.computeIfAbsent(r, k -> {
            int[] a = new int[k];
            for (int i = 0; i < k; i++) { double d = k - i - 0.5; a[i] = k - (int) Math.round(Math.sqrt(k * k - d * d)); }
            return a;
        });
    }

    /** Rectangulo con esquinas redondeadas. */
    public static void round(GuiGraphicsExtractor c, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        c.fill(x, y + r, x + w, y + h - r, color);
        if (r == 0) return;
        int[] in = insets(r);
        // Las filas contiguas con el mismo recorte se dibujan juntas: mismos pixeles, bastantes menos llamadas a fill.
        for (int i = 0; i < r; ) {
            int j = i;
            while (j + 1 < r && in[j + 1] == in[i]) j++;
            c.fill(x + in[i], y + i, x + w - in[i], y + j + 1, color);
            c.fill(x + in[i], y + h - j - 1, x + w - in[i], y + h - i, color);
            i = j + 1;
        }
    }

    /** Marco de 1 pixel (igual en todas las versiones). */
    public static void border(GuiGraphicsExtractor c, int x, int y, int w, int h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y + 1, x + 1, y + h - 1, color);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void text(GuiGraphicsExtractor c, String s, int x, int y, int color) {
        c.text(Minecraft.getInstance().font, Tr.t(s), x, y, color, Config.data.shadow);
    }

    public static void textShadow(GuiGraphicsExtractor c, String s, int x, int y, int color) {
        c.text(Minecraft.getInstance().font, Tr.t(s), x, y, color, true);
    }

    public static int width(String s) { return Minecraft.getInstance().font.width(Tr.t(s)); }

    public static void center(GuiGraphicsExtractor c, String s, int cx, int y, int color) { textShadow(c, s, cx - width(s) / 2, y, color); }

    public static void scaledText(GuiGraphicsExtractor c, String s, int x, int y, float scale, int color) {
        Compat.push(c, x, y, scale);
        textShadow(c, s, 0, 0, color);
        Compat.pop(c);
    }

    private static boolean stacksOk;
    private static long nextCheck;
    /** En 26.x los items solo se pueden crear cuando el juego ya cargo sus datos (al entrar a un mundo); en el menu principal falla con "Components not bound yet". Se reintenta cada segundo. */
    public static boolean stacksReady() {
        if (stacksOk) return true;
        long n = System.currentTimeMillis();
        if (n < nextCheck) return false;
        nextCheck = n + 1000;
        try { new ItemStack(Items.STONE); stacksOk = true; } catch (Throwable t) { }
        return stacksOk;
    }

    /** ItemStack seguro: vacio si todavia no se pueden crear. */
    public static ItemStack stack(Item item) {
        if (!stacksReady()) return ItemStack.EMPTY;
        try { return new ItemStack(item); } catch (Throwable t) { return ItemStack.EMPTY; }
    }

    public static void item(GuiGraphicsExtractor c, Item item, int x, int y, float scale) {
        Compat.push(c, x, y, scale);
        try {
            // si esta version no deja dibujar el item real, se usa su imagen (o un cuadro con la inicial)
            if (!(stacksReady() && Compat.item(c, new ItemStack(item), 0, 0)) && !ItemIcons.draw(c, item)) placeholder(c, item);
        } catch (Throwable t) { placeholder(c, item); }
        Compat.pop(c);
    }

    /** Icono de reemplazo (cuadro de color con la inicial) mientras los items reales no estan disponibles. */
    private static void placeholder(GuiGraphicsExtractor c, Item item) {
        String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
        String name = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        int h = Math.abs(name.hashCode());
        int col = 0xFF000000 | ((70 + h % 130) << 16) | ((70 + (h / 7) % 130) << 8) | (70 + (h / 49) % 130);
        round(c, 1, 1, 14, 14, 4, col);
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        textShadow(c, letter, 8 - width(letter) / 2, 4, -1);
    }

    /** Linea de grosor t pixeles. Agrupa los pixeles en tramos rectos para usar pocos fill (rapido incluso con muchas lineas). */
    public static void line(GuiGraphicsExtractor c, int x0, int y0, int x1, int y1, int t, int color) {
        int dx = x1 - x0, dy = y1 - y0, n = Math.max(Math.abs(dx), Math.abs(dy));
        if (n > 6000) return;
        if (n == 0) { c.fill(x0, y0, x0 + t, y0 + t, color); return; }
        boolean horiz = Math.abs(dx) >= Math.abs(dy);
        int startMajor = horiz ? x0 : y0, lastMajor = startMajor, minor = horiz ? y0 : x0;
        for (int i = 1; i <= n; i++) {
            int major = (horiz ? x0 : y0) + (int) Math.round((horiz ? dx : dy) * (double) i / n);
            int mn = (horiz ? y0 : x0) + (int) Math.round((horiz ? dy : dx) * (double) i / n);
            if (mn != minor || i == n) {
                int endMajor = mn != minor ? lastMajor : major;
                int a = Math.min(startMajor, endMajor), b = Math.max(startMajor, endMajor) + 1;
                if (horiz) c.fill(a, minor, b, minor + t, color); else c.fill(minor, a, minor + t, b, color);
                if (mn != minor && i == n) { if (horiz) c.fill(major, mn, major + 1, mn + t, color); else c.fill(mn, major, mn + t, major + 1, color); }
                startMajor = major; minor = mn;
            }
            lastMajor = major;
        }
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public static int alpha(int color, int a) { return (a << 24) | (color & 0xFFFFFF); }

    /** Fondo de Bonth a pantalla completa (recorta para cubrir sin deformar). */
    public static void background(GuiGraphicsExtractor c, int w, int h) {
        c.fill(0, 0, w, h, 0xFF0C0C0E); // base oscura: si la imagen no carga igual queda el fondo de Bonth
        float ar = w / (float) h;
        int rw = 1280, rh = 720;
        float u = 0, v = 0;
        if (ar > 16f / 9f) { rh = Math.max(1, (int) (1280 / ar)); v = (720 - rh) / 2f; }
        else { rw = Math.max(1, (int) (720 * ar)); u = (1280 - rw) / 2f; }
        Compat.tex(c, BG, 0, 0, w, h, u, v, rw, rh, 1280, 720);
        c.fill(0, 0, w, h, 0x55000000);
    }

    public static void logo(GuiGraphicsExtractor c, int x, int y, int size) {
        Compat.tex(c, LOGO, x, y, size, size, 0f, 0f, 256, 256, 256, 256);
    }

    /** Nieve ligera animada, sin estado. */
    /** Tema de navidad (nieve en el menu y la pantalla de carga): cambia a true en diciembre. */
    public static boolean XMAS = false;
    public static void snow(GuiGraphicsExtractor c, int w, int h) {
        if (!XMAS) return;
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 60; i++) {
            double seed = (i * 7919L % 1000) / 1000.0, seed2 = (i * 104729L % 1000) / 1000.0;
            double speed = 8 + seed2 * 14;
            int x = (int) (((seed * w + Math.sin(t * 0.6 + i) * 8) % w + w) % w);
            int y = (int) ((seed2 * h + t * speed) % (h + 6)) - 3;
            int s = i % 5 == 0 ? 2 : 1;
            c.fill(x, y, x + s, y + s, 0xB0FFFFFF);
        }
    }

    /** Recorta el texto para que quepa en w pixeles. */
    public static String trim(String s, int w) {
        net.minecraft.client.gui.Font f = Minecraft.getInstance().font;
        if (s == null) return "";
        while (!s.isEmpty() && f.width(s) > w) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** Marco de los menus de Bonth: sombra suave, borde fino, panel y un brillo del color del cliente arriba. */
    public static void frame(GuiGraphicsExtractor c, int w, int h, int r, int bg, int accent) {
        round(c, -7, -6, w + 14, h + 14, r + 6, 0x22000000);
        round(c, -3, -2, w + 6, h + 6, r + 3, 0x38000000);
        round(c, -1, -1, w + 2, h + 2, r + 1, 0x24FFFFFF);
        round(c, 0, 0, w, h, r, bg);
        int rgb = accent & 0xFFFFFF;
        for (int i = 0; i < 12; i++) {
            int a = (int) (0x30 * (1 - i / 12.0));
            c.fill(i < 3 ? r - i * 2 : 1, 1 + i * 4, i < 3 ? w - r + i * 2 : w - 1, 5 + i * 4, (a << 24) | rgb);
        }
        c.fill(r, 0, w - r, 1, 0x30FFFFFF);
    }
}
