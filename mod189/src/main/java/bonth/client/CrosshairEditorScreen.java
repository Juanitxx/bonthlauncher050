package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import java.util.ArrayDeque;

/** Dibuja tu propia mira con cuadritos: clic izquierdo pinta, derecho borra, SUPR limpia, TAB vista previa. */
public class CrosshairEditorScreen extends PanelScreen {
    private static final int CELL = 13, GX = 190, GY = 44;
    private boolean[] grid;
    private boolean preview;
    private int paint = -1;
    private final ArrayDeque<boolean[]> undo = new ArrayDeque<boolean[]>();

    public CrosshairEditorScreen(GuiScreen parent) { super("EDITOR DE MIRA", parent); grid = Crosshair.grid().clone(); }

    private void remember() { undo.push(grid.clone()); if (undo.size() > 40) undo.removeLast(); }
    private void use() {
        Crosshair.setGrid(grid);
        Module.CROSSHAIR.state().opts.put("style", (double) Crosshair.DRAWN);
        Module.CROSSHAIR.state().enabled = true;
        Config.save(); say("Mira guardada y activada");
    }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        Crosshair.P cur = Crosshair.current();
        int col = cur.color | 0xFF000000;
        Draw.textShadow("EJEMPLOS", 12, 36, 0xFF8A8AA0);
        for (int i = 0; i < Crosshair.PATTERNS.length; i++) {
            final int k = i; int y = 48 + i * 27;
            boolean hov = Draw.in(mx, my, 10, y, 166, 24);
            Draw.round(10, y, 166, 24, 5, hov ? 0xFF2A2F44 : 0xFF1A1D2A);
            Crosshair.drawGrid(24, y + 12, Crosshair.pattern(i), 1, col, false);
            Draw.textShadow(Crosshair.PATTERNS[i], 42, y + 8, 0xFFD0D3E0);
            hits.add(new Hit(10, y, 166, 24, () -> { remember(); grid = Crosshair.pattern(k); }));
        }
        int gw = Crosshair.G * CELL;
        Draw.round(GX - 4, GY - 4, gw + 8, gw + 8, 6, 0xFF0B0C12);
        if (preview) {
            for (int gx = 0; gx < gw; gx += 10) for (int gy = 0; gy < gw; gy += 10) Draw.fill(GX + gx, GY + gy, GX + Math.min(gx + 10, gw), GY + Math.min(gy + 10, gw), ((gx + gy) / 10) % 2 == 0 ? 0xFF3A6B3A : 0xFF6A8FBF);
            Crosshair.drawGrid(GX + gw / 2, GY + gw / 2, grid, Math.max(1, cur.thick), (Math.max(10, Math.min(100, cur.alpha)) * 255 / 100) << 24 | (cur.color & 0xFFFFFF), cur.outline);
            Draw.center("Vista previa (TAB para volver)", GX + gw / 2, GY + gw + 8, 0xFF8A8FA3);
        } else {
            for (int i = 0; i < Crosshair.G * Crosshair.G; i++) {
                int x = GX + (i % Crosshair.G) * CELL, y = GY + (i / Crosshair.G) * CELL;
                boolean mid = i == (Crosshair.G * Crosshair.G) / 2;
                Draw.fill(x, y, x + CELL - 1, y + CELL - 1, grid[i] ? col : mid ? 0xFF2A2E3E : 0xFF1A1D28);
            }
            Draw.center("Clic izquierdo pinta, derecho borra", GX + gw / 2, GY + gw + 8, 0xFF8A8FA3);
        }
        int hx = GX + gw + 14, hw = PW - hx - 10;
        Draw.round(hx, 40, hw, 92, 6, 0xFF161922);
        Draw.center("AYUDA", hx + hw / 2, 46, -1);
        String[][] help = {{"MOUSE1", "Pintar"}, {"MOUSE2", "Borrar"}, {"SUPR", "Limpiar"}, {"TAB", "Vista previa"}, {"CTRL+Z", "Deshacer"}};
        for (int i = 0; i < help.length; i++) {
            int y = 60 + i * 14;
            Draw.round(hx + 6, y - 2, 46, 12, 3, 0xFFD8DAE2);
            Draw.font().drawString(help[i][0], hx + 29 - Draw.font().getStringWidth(help[i][0]) / 2, y, 0xFF16181F);
            Draw.textShadow(help[i][1], hx + 58, y, 0xFFC8CCDC);
        }
        button(mx, my, hx, 140, hw, 18, "Usar esta mira", Draw.alpha(Config.color(), 0xE0), () -> use());
        button(mx, my, hx, 162, hw, 18, "Limpiar", 0xFF2C3148, () -> { remember(); grid = new boolean[Crosshair.G * Crosshair.G]; });
        button(mx, my, hx, 184, hw, 18, "Invertir", 0xFF2C3148, () -> { remember(); for (int i = 0; i < grid.length; i++) grid[i] = !grid[i]; });
        button(mx, my, hx, 206, hw, 18, preview ? "Editar" : "Vista previa", 0xFF2C3148, () -> preview = !preview);
        Draw.textShadow("Color, grosor y contorno:", hx, 232, 0xFF8A8FA3);
        Draw.textShadow("en las opciones de Crosshair", hx, 242, 0xFF8A8FA3);
        end();
    }

    private int cellAt(int px, int py) {
        int gx = Math.floorDiv(px - GX, CELL), gy = Math.floorDiv(py - GY, CELL);
        return gx < 0 || gy < 0 || gx >= Crosshair.G || gy >= Crosshair.G ? -1 : gy * Crosshair.G + gx;
    }

    @Override
    protected boolean click(int px, int py, int btn) {
        if (btn == 0 && clickHits(px, py)) return true;
        if (preview) return true;
        int i = cellAt(px, py);
        if (i >= 0 && (btn == 0 || btn == 1)) { remember(); paint = btn == 0 ? 1 : 0; grid[i] = paint == 1; }
        return true;
    }
    @Override protected void bDrag(int mxs, int mys, int btn) { if (paint >= 0 && !preview) { int i = cellAt(px(mxs), py(mys)); if (i >= 0) grid[i] = paint == 1; } }
    @Override protected void bRelease(int mx, int my, int btn) { paint = -1; }

    @Override
    protected boolean bKey(char c, int key) {
        if (key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK) { remember(); grid = new boolean[Crosshair.G * Crosshair.G]; return true; }
        if (key == Keyboard.KEY_TAB) { preview = !preview; return true; }
        if (key == Keyboard.KEY_Z && isCtrlKeyDown() && !undo.isEmpty()) { grid = undo.pop(); return true; }
        return super.bKey(c, key);
    }

    @Override protected void close() { Crosshair.setGrid(grid); super.close(); }
}
