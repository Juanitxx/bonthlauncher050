package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import java.util.function.IntConsumer;

/** Selector de color completo (cuadro de saturacion/brillo, barra de tono, HEX, RGB y colores rapidos), como el del launcher. Devuelve el color con Config.custom(rgb). */
public class ColorPickerScreen extends PanelScreen {
    private static final int SX = 40, SY = 50, SQ = 150, HX = 200, HW = 14;
    private static final int[] QUICK = {0xE0261B, 0xF59E0B, 0xFACC15, 0x10B981, 0x22D3EE, 0x3B82F6, 0x8B5CF6, 0xEC4899, 0xF43F5E, 0xFFFFFF, 0x9CA3AF, 0x000000};
    private final IntConsumer done;
    private float h, s, v;
    private int drag, cx, cy; // drag: 0 nada, 1 cuadro, 2 tono
    private String hex;
    private boolean hexFocus;

    public ColorPickerScreen(GuiScreen parent, String label, int rgb, IntConsumer done) {
        super(Tr.t("Color") + ": " + Tr.t(label), parent);
        this.done = done;
        set(rgb & 0xFFFFFF);
    }

    private void set(int rgb) {
        float[] hsv = toHsv(rgb);
        h = hsv[0]; s = hsv[1]; v = hsv[2];
        hex = String.format("%06X", rgb);
    }

    private int rgb() { return hsv(h, s, v); }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        int cell = 5, n = SQ / cell;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++)
            Draw.fill(SX + i * cell, SY + j * cell, SX + (i + 1) * cell, SY + (j + 1) * cell, 0xFF000000 | hsv(h, (i + 0.5f) / n, 1 - (j + 0.5f) / n));
        int kx = SX + (int) (s * SQ), ky = SY + (int) ((1 - v) * SQ);
        Draw.border(kx - 3, ky - 3, 7, 7, 0xFFFFFFFF);
        Draw.border(kx - 2, ky - 2, 5, 5, 0xFF000000);
        hits.add(new Hit(SX, SY, SQ, SQ, () -> { drag = 1; pick(cx, cy); }));
        for (int j = 0; j < SQ / 2; j++) Draw.fill(HX, SY + j * 2, HX + HW, SY + j * 2 + 2, 0xFF000000 | hsv(j * 2f / SQ, 1, 1));
        int hy = SY + (int) (h * SQ);
        Draw.border(HX - 2, hy - 2, HW + 4, 5, 0xFFFFFFFF);
        hits.add(new Hit(HX - 2, SY, HW + 4, SQ, () -> { drag = 2; pick(cx, cy); }));

        int px = 240, rgb = rgb();
        Draw.textShadow("Vista previa", px, SY, 0xFFD0D3E0);
        Draw.round(px, SY + 12, 70, 34, 6, 0xFF000000 | rgb);
        Draw.textShadow("HEX", px, SY + 56, 0xFF8A8FA3);
        Draw.round(px + 26, SY + 52, 70, 16, 5, hexFocus ? 0xFF1F2334 : 0xFF0E1018);
        if (hexFocus) Draw.border(px + 26, SY + 52, 70, 16, Config.color());
        Draw.textShadow("#" + hex + (hexFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), px + 31, SY + 56, -1);
        hits.add(new Hit(px + 26, SY + 52, 70, 16, () -> hexFocus = true));
        Draw.textShadow("RGB  " + ((rgb >> 16) & 255) + ", " + ((rgb >> 8) & 255) + ", " + (rgb & 255), px, SY + 76, 0xFFA8ACC0);
        Draw.textShadow("HSV  " + Math.round(h * 360) + ", " + Math.round(s * 100) + "%, " + Math.round(v * 100) + "%", px, SY + 90, 0xFFA8ACC0);
        Draw.textShadow("Colores rapidos", px, SY + 108, 0xFFD0D3E0);
        for (int i = 0; i < QUICK.length; i++) {
            final int q = QUICK[i];
            int x = px + (i % 6) * 20, y = SY + 122 + (i / 6) * 20;
            Draw.round(x, y, 16, 16, 4, 0xFF000000 | q);
            if (q == rgb) Draw.border(x - 2, y - 2, 20, 20, 0xFFFFFFFF);
            hits.add(new Hit(x, y, 16, 16, () -> set(q)));
        }
        button(mx, my, PW - 200, PH - 34, 84, 20, "CANCELAR", 0xFF2C3148, () -> close());
        button(mx, my, PW - 108, PH - 34, 84, 20, "GUARDAR", 0xFF2BAA5E, () -> { done.accept(rgb()); close(); });
        end();
    }

    private void pick(double px, double py) {
        if (drag == 1) {
            s = clamp((float) ((px - SX) / SQ)); v = 1 - clamp((float) ((py - SY) / SQ));
        } else if (drag == 2) {
            h = Math.min(0.999f, clamp((float) ((py - SY) / SQ)));
        } else return;
        hex = String.format("%06X", rgb());
    }

    private static float clamp(float f) { return Math.max(0, Math.min(1, f)); }

    @Override protected boolean click(int px, int py, int btn) { hexFocus = false; cx = px; cy = py; return super.click(px, py, btn); }
    @Override protected void bDrag(int mxs, int mys, int btn) { if (drag != 0) pick(px(mxs), py(mys)); }
    @Override protected void bRelease(int mxs, int mys, int btn) { drag = 0; }

    @Override protected boolean bKey(char chr, int key) {
        if (key == Keyboard.KEY_ESCAPE) { close(); return true; }
        if (!hexFocus) return true;
        char u = Character.toUpperCase(chr);
        if (key == Keyboard.KEY_BACK) { if (!hex.isEmpty()) hex = hex.substring(0, hex.length() - 1); }
        else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) { applyHex(); hexFocus = false; }
        else if (((u >= '0' && u <= '9') || (u >= 'A' && u <= 'F')) && hex.length() < 6) { hex += u; if (hex.length() == 6) applyHex(); }
        return true;
    }

    private void applyHex() {
        try { if (hex.length() == 6) { float[] hsv = toHsv(Integer.parseInt(hex, 16)); h = hsv[0]; s = hsv[1]; v = hsv[2]; } } catch (NumberFormatException ignored) { }
    }

    static int hsv(float h, float s, float v) {
        float r, g, b, hh = (h % 1f) * 6f;
        int i = (int) Math.floor(hh);
        float f = hh - i, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        switch (i) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    static float[] toHsv(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min, hh;
        if (d == 0) hh = 0;
        else if (max == r) hh = ((g - b) / d) % 6f;
        else if (max == g) hh = (b - r) / d + 2;
        else hh = (r - g) / d + 4;
        hh /= 6f; if (hh < 0) hh += 1;
        return new float[]{hh, max == 0 ? 0 : d / max, max};
    }
}
