package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.item.Items;
import java.util.EnumMap;
import java.util.Map;

/** Editor de HUD: arrastra los elementos; la rueda del raton cambia su tamano. */
public class HudEditorScreen extends BScreen {
    private final Map<Module, int[]> sizes = new EnumMap<>(Module.class);
    private final Screen parent;
    private Module dragging;
    private int offX, offY;

    public HudEditorScreen() { this(null); }
    public HudEditorScreen(Screen parent) { super("Editor de HUD"); this.parent = parent; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        c.fill(0, 0, width, height, 0x70000000);
        c.fill(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        c.fill(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, "Arrastra los elementos. Rueda del raton = tamano. ESC para guardar.", width / 2, 10, -1);
        // Inicio al estilo Lunar: logo y acceso directo a Emotes, Mods y Cosmeticos.
        int cx = width / 2, cy = height / 2;
        Draw.logo(c, cx - 28, cy - 78, 56);
        Draw.center(c, "BONTH CLIENT", cx, cy - 16, -1);
        button(c, mx, my, cx - 82, cy, 36, 28, "", 0xCC1B1E2A, () -> client.setScreen(new EmoteSlotsScreen(this)));
        Draw.item(c, Items.NOTE_BLOCK, cx - 74, cy + 6, 1.0f);
        button(c, mx, my, cx - 42, cy, 84, 28, "MODS", 0xCC1B1E2A, () -> client.setScreen(new ModMenuScreen(this)));
        button(c, mx, my, cx + 46, cy, 36, 28, "", 0xCC1B1E2A, () -> client.setScreen(new CosmeticsScreen(this)));
        Draw.item(c, Items.LEATHER_CHESTPLATE, cx + 54, cy + 6, 1.0f);
        Draw.center(c, "Emotes", cx - 64, cy + 32, 0xFFA8ACC0);
        Draw.center(c, "Cosmeticos", cx + 64, cy + 32, 0xFFA8ACC0);
        Module hover = null;
        for (Module m : Module.values()) {
            if (!m.hud || !m.on()) continue;
            int[] s = Hud.draw(c, m, true);
            sizes.put(m, s);
            Config.State st = m.state();
            boolean over = mx >= st.x && mx <= st.x + s[0] && my >= st.y && my <= st.y + s[1];
            if (over) hover = m;
            Draw.border(c, st.x - 1, st.y - 1, s[0] + 2, s[1] + 2, m == dragging || over ? 0xFFFFFFFF : Config.color());
        }
        if (hover != null) c.drawCenteredTextWithShadow(textRenderer, hover.label + "  (x" + String.format("%.1f", hover.num("scale")) + ")", width / 2, 24, Config.color());
    }

    public boolean bClick(double mx, double my, int btn) {
        if (btn == 0) for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (Draw.in(mx, my, h.x(), h.y(), h.w(), h.h())) { h.action().run(); return true; }
        }
        for (var e : sizes.entrySet()) {
            if (!e.getKey().on()) continue;
            Config.State s = e.getKey().state();
            if (mx >= s.x && mx <= s.x + e.getValue()[0] && my >= s.y && my <= s.y + e.getValue()[1]) {
                dragging = e.getKey(); offX = (int) mx - s.x; offY = (int) my - s.y;
                return true;
            }
        }
        return false;
    }

    public boolean bDrag(double mx, double my, int btn, double dx, double dy) {
        if (dragging == null) return false;
        int[] size = sizes.get(dragging);
        dragging.state().x = Math.max(0, Math.min(width - size[0], (int) mx - offX));
        dragging.state().y = Math.max(0, Math.min(height - size[1], (int) my - offY));
        return true;
    }

    public boolean bScroll(double mx, double my, double horizontal, double vertical) {
        for (var e : sizes.entrySet()) {
            Module m = e.getKey();
            if (!m.on()) continue;
            Config.State s = m.state();
            if (mx >= s.x && mx <= s.x + e.getValue()[0] && my >= s.y && my <= s.y + e.getValue()[1]) {
                double v = Math.max(0.5, Math.min(2.0, Math.round((m.num("scale") + Math.signum(vertical) * 0.1) * 10) / 10.0));
                s.opts.put("scale", v);
                return true;
            }
        }
        return false;
    }

    public boolean bRelease(double mx, double my, int btn) { dragging = null; return true; }
    @Override public void close() { Config.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
