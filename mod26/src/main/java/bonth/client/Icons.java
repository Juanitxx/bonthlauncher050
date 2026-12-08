package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Iconos propios de Bonth (dibujados con cuadros de color), para no usar objetos de Minecraft como simbolos. */
public class Icons {
    private static void px(GuiGraphicsExtractor c, int x, int y, int u, int[] rc, int col) { c.fill(x + rc[0] * u, y + rc[1] * u, x + (rc[0] + rc[2]) * u, y + (rc[1] + rc[3]) * u, col); }

    /** Dibuja rectangulos de una rejilla de 16x16 (mitad izquierda) y su reflejo, para que el icono quede centrado en su cuadro. */
    private static void sym(GuiGraphicsExtractor c, int x, int y, int size, int col, int[][] half) {
        for (int[] q : half) {
            int[][] two = {{q[0], q[1], q[2], q[3]}, {16 - q[0] - q[2], q[1], q[2], q[3]}};
            for (int[] r : two)
                c.fill(x + Math.round(r[0] * size / 16f), y + Math.round(r[1] * size / 16f), x + Math.round((r[0] + r[2]) * size / 16f), y + Math.round((r[1] + r[3]) * size / 16f), col);
        }
    }

    /** Figura celebrando (brazos en V, piernas abiertas): emotes. Ocupa todo el cuadro y es simetrica. */
    public static void dance(GuiGraphicsExtractor c, int x, int y, int size, int col) {
        sym(c, x, y, size, col, new int[][]{{6, 0, 2, 4}, {5, 5, 3, 5}, {3, 5, 2, 1}, {2, 3, 1, 2}, {1, 1, 1, 2}, {5, 10, 2, 4}, {4, 14, 2, 2}});
    }

    /** Camiseta: cosmeticos. */
    public static void shirt(GuiGraphicsExtractor c, int x, int y, int size, int col) {
        sym(c, x, y, size, col, new int[][]{{3, 1, 3, 1}, {4, 2, 4, 12}, {1, 2, 3, 3}, {0, 4, 2, 4}});
    }

    /** Engranaje: opciones. */
    public static void gear(GuiGraphicsExtractor c, int x, int y, int size, int col) {
        sym(c, x, y, size, col, new int[][]{{6, 0, 2, 3}, {0, 6, 3, 2}, {2, 2, 2, 2}, {2, 12, 2, 2}, {5, 3, 3, 2}, {5, 11, 3, 2}, {3, 5, 2, 6}, {4, 4, 1, 1}, {4, 11, 1, 1}});
    }

    /** Cuatro cuadritos: mods. */
    public static void grid(GuiGraphicsExtractor c, int x, int y, int size, int col) {
        sym(c, x, y, size, col, new int[][]{{1, 1, 6, 6}, {1, 9, 6, 6}});
    }
}
