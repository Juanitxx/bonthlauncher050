package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;

/** Dibuja tu propia mira con cuadritos (como en Lunar): clic izquierdo pinta, derecho borra, SUPR limpia, TAB vista previa. */
public class CrosshairEditorScreen extends PanelScreen {
    private static final int CELL = 13, GX = 190, GY = 44;
    private boolean[] grid;
    private boolean preview;
    private int paint = -1; // 1 pinta, 0 borra
    private final java.util.ArrayDeque<boolean[]> undo = new java.util.ArrayDeque<>();

    public CrosshairEditorScreen(Screen parent) { super("Crosshair", "EDITOR DE MIRA", parent); grid = Crosshair.grid().clone(); }

    private void remember() { undo.push(grid.clone()); if (undo.size() > 40) undo.removeLast(); }
    private void use() {
        Crosshair.setGrid(grid);
        Module.CROSSHAIR.state().opts.put("style", (double) Crosshair.DRAWN);
        Module.CROSSHAIR.state().enabled = true;
        Config.save(); say("Mira guardada y activada");
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        int col = Crosshair.current().color() | 0xFF000000;
        // ---- ejemplos (izquierda) ----
        Draw.textShadow(c, "EJEMPLOS", 12, 36, 0xFF8A8AA0);
        for (int i = 0; i < Crosshair.PATTERNS.length; i++) {
            final int k = i; int y = 48 + i * 27;
            boolean hov = Draw.in(mx, my, 10, y, 166, 24);
            Draw.round(c, 10, y, 166, 24, 5, hov ? 0xFF2A2F44 : 0xFF1A1D2A);
            Crosshair.drawGrid(c, 24, y + 12, Crosshair.pattern(i), 1, col, false);
            Draw.textShadow(c, Crosshair.PATTERNS[i], 42, y + 8, 0xFFD0D3E0);
            hits.add(new Hit(10, y, 166, 24, () -> { remember(); grid = Crosshair.pattern(k); }));
        }
        // ---- cuadricula (centro) ----
        int gw = Crosshair.G * CELL;
        Draw.round(c, GX - 4, GY - 4, gw + 8, gw + 8, 6, 0xFF0B0C12);
        if (preview) {
            for (int gx = 0; gx < gw; gx += 10) for (int gy = 0; gy < gw; gy += 10) c.fill(GX + gx, GY + gy, GX + Math.min(gx + 10, gw), GY + Math.min(gy + 10, gw), ((gx + gy) / 10) % 2 == 0 ? 0xFF3A6B3A : 0xFF6A8FBF);
            Crosshair.P p = Crosshair.current();
            Crosshair.drawGrid(c, GX + gw / 2, GY + gw / 2, grid, Math.max(1, p.thick()), (Math.max(10, Math.min(100, p.alpha())) * 255 / 100) << 24 | (p.color() & 0xFFFFFF), p.outline());
            Draw.center(c, "Vista previa (TAB para volver)", GX + gw / 2, GY + gw + 8, 0xFF8A8FA3);
        } else {
            for (int i = 0; i < Crosshair.G * Crosshair.G; i++) {
                int x = GX + (i % Crosshair.G) * CELL, y = GY + (i / Crosshair.G) * CELL;
                boolean mid = i == (Crosshair.G * Crosshair.G) / 2;
                c.fill(x, y, x + CELL - 1, y + CELL - 1, grid[i] ? col : mid ? 0xFF2A2E3E : 0xFF1A1D28);
            }
            Draw.center(c, "Clic izquierdo pinta, derecho borra", GX + gw / 2, GY + gw + 8, 0xFF8A8FA3);
        }
        // ---- ayuda y acciones (derecha) ----
        int hx = GX + gw + 14, hw = PW - hx - 10;
        Draw.round(c, hx, 40, hw, 92, 6, 0xFF161922);
        Draw.center(c, "AYUDA", hx + hw / 2, 46, -1);
        String[][] help = {{"MOUSE1", "Pintar"}, {"MOUSE2", "Borrar"}, {"SUPR", "Limpiar"}, {"TAB", "Vista previa"}, {"CTRL+Z", "Deshacer"}};
        for (int i = 0; i < help.length; i++) {
            int y = 60 + i * 14;
            Draw.round(c, hx + 6, y - 2, 46, 12, 3, 0xFFD8DAE2);
            Draw.center(c, help[i][0], hx + 29, y, 0xFF16181F);
            Draw.textShadow(c, help[i][1], hx + 58, y, 0xFFC8CCDC);
        }
        button(c, mx, my, hx, 140, hw, 18, "Usar esta mira", Draw.alpha(Config.color(), 0xE0), this::use);
        button(c, mx, my, hx, 162, hw, 18, "Limpiar", 0xFF2C3148, () -> { remember(); grid = new boolean[Crosshair.G * Crosshair.G]; });
        button(c, mx, my, hx, 184, hw, 18, "Invertir", 0xFF2C3148, () -> { remember(); for (int i = 0; i < grid.length; i++) grid[i] = !grid[i]; });
        button(c, mx, my, hx, 206, hw, 18, preview ? "Editar" : "Vista previa", 0xFF2C3148, () -> preview = !preview);
        Draw.textShadow(c, "Color, grosor y contorno:", hx, 232, 0xFF8A8FA3);
        Draw.textShadow(c, "en las opciones de Crosshair", hx, 242, 0xFF8A8FA3);
        end(c);
    }

    private int cellAt(double px, double py) {
        int gx = (int) Math.floor((px - GX) / CELL), gy = (int) Math.floor((py - GY) / CELL);
        return gx < 0 || gy < 0 || gx >= Crosshair.G || gy >= Crosshair.G ? -1 : gy * Crosshair.G + gx;
    }

    @Override
    protected boolean rightClick(double px, double py, int btn) {
        if (preview) return true;
        int i = cellAt(px, py);
        if (i >= 0 && (btn == 0 || btn == 1)) { remember(); paint = btn == 0 ? 1 : 0; grid[i] = paint == 1; }
        return true;
    }

    @Override
    public boolean bDrag(double mxs, double mys, int btn, double dx, double dy) {
        if (paint < 0 || preview) return false;
        int i = cellAt((mxs - ox) / sc, (mys - oy) / sc);
        if (i >= 0) grid[i] = paint == 1;
        return true;
    }

    @Override public boolean bRelease(double mx, double my, int btn) { paint = -1; return false; }

    public boolean bKey(int key, int scan, int mods) {
        if (key == InputConstants.KEY_DELETE || key == InputConstants.KEY_BACKSPACE) { remember(); grid = new boolean[Crosshair.G * Crosshair.G]; return true; }
        if (key == InputConstants.KEY_TAB) { preview = !preview; return true; }
        if (key == InputConstants.KEY_Z && (mods & 2) != 0 && !undo.isEmpty()) { grid = undo.pop(); return true; }
        return false;
    }

    @Override public void close() { Crosshair.setGrid(grid); super.close(); }
}
