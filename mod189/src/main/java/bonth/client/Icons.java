package bonth.client;

/** Iconos propios de Bonth (cuadros de color), para no usar objetos de Minecraft como simbolos. */
public final class Icons {
    private Icons() {}
    private static void sym(int x, int y, int size, int col, int[][] half) {
        for (int[] q : half) {
            int[][] two = {{q[0], q[1], q[2], q[3]}, {16 - q[0] - q[2], q[1], q[2], q[3]}};
            for (int[] r : two)
                Draw.fill(x + Math.round(r[0] * size / 16f), y + Math.round(r[1] * size / 16f), x + Math.round((r[0] + r[2]) * size / 16f), y + Math.round((r[1] + r[3]) * size / 16f), col);
        }
    }
    public static void gear(int x, int y, int size, int col) { sym(x, y, size, col, new int[][]{{6, 0, 2, 3}, {0, 6, 3, 2}, {2, 2, 2, 2}, {2, 12, 2, 2}, {5, 3, 3, 2}, {5, 11, 3, 2}, {3, 5, 2, 6}, {4, 4, 1, 1}, {4, 11, 1, 1}}); }
    public static void dance(int x, int y, int size, int col) { sym(x, y, size, col, new int[][]{{6, 0, 2, 4}, {5, 5, 3, 5}, {3, 5, 2, 1}, {2, 3, 1, 2}, {1, 1, 1, 2}, {5, 10, 2, 4}, {4, 14, 2, 2}}); }
    public static void shirt(int x, int y, int size, int col) { sym(x, y, size, col, new int[][]{{3, 1, 3, 1}, {4, 2, 4, 12}, {1, 2, 3, 3}, {0, 4, 2, 4}}); }
    public static void grid(int x, int y, int size, int col) { sym(x, y, size, col, new int[][]{{1, 1, 6, 6}, {1, 9, 6, 6}}); }
}
