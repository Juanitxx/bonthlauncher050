package bonth.client;

import net.minecraft.client.gui.DrawContext;

/** Iconos propios de Bonth (dibujados con cuadros de color), para no usar objetos de Minecraft como simbolos. */
public class Icons {
    private static void px(DrawContext c, int x, int y, int u, int[] rc, int col) { c.fill(x + rc[0] * u, y + rc[1] * u, x + (rc[0] + rc[2]) * u, y + (rc[1] + rc[3]) * u, col); }

    /** Figura bailando (cabeza, cuerpo y brazos en alto) en un cuadro de size px. */
    public static void dance(DrawContext c, int x, int y, int size, int col) {
        int u = Math.max(1, size / 12);
        int[][] r = {{5, 0, 2, 2}, {5, 2, 2, 4}, {2, 0, 2, 3}, {3, 2, 2, 1}, {8, 3, 2, 1}, {9, 1, 2, 3}, {4, 6, 1, 4}, {7, 6, 1, 4}, {3, 9, 1, 1}, {8, 9, 1, 1}};
        for (int[] q : r) px(c, x, y, u, q, col);
    }

    /** Camiseta (cosmeticos). */
    public static void shirt(DrawContext c, int x, int y, int size, int col) {
        int u = Math.max(1, size / 12);
        int[][] r = {{0, 1, 3, 3}, {9, 1, 3, 3}, {3, 0, 6, 1}, {3, 1, 6, 9}, {0, 3, 3, 1}, {9, 3, 3, 1}};
        for (int[] q : r) px(c, x, y, u, q, col);
        c.fill(x + 4 * u, y, x + 8 * u, y + u, 0xFF101016); // cuello
    }

    /** Engranaje / mods (cuatro cuadritos). */
    public static void grid(DrawContext c, int x, int y, int size, int col) {
        int u = Math.max(1, size / 12);
        int[][] r = {{0, 0, 5, 5}, {7, 0, 5, 5}, {0, 7, 5, 5}, {7, 7, 5, 5}};
        for (int[] q : r) px(c, x, y, u, q, col);
    }
}
