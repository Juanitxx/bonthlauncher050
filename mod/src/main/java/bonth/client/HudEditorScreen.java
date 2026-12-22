package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import java.util.EnumMap;
import java.util.Map;

/** Editor de HUD: arrastra los elementos; la rueda del raton cambia su tamano. */
public class HudEditorScreen extends BScreen {
    private final Map<Module, int[]> sizes = new EnumMap<>(Module.class);
    private final Screen parent;
    private Module dragging;
    private int offX, offY, lastMx, lastMy;
    private Module menu; private int menuX, menuY;
    private static final String[] GROW = {"Crece: derecha y abajo", "Crece: izquierda y abajo", "Crece: derecha y arriba", "Crece: izquierda y arriba"};

    public HudEditorScreen() { this(null); }
    public HudEditorScreen(Screen parent) { super("Editor de HUD"); this.parent = parent; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        lastMx = mx; lastMy = my;
        c.fill(0, 0, width, height, 0x70000000);
        c.fill(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        c.fill(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);
        c.drawCenteredTextWithShadow(textRenderer, "Arrastra los elementos. Shift der. = mas grande, Ctrl der. = mas pequeno, Supr o la X = quitar, clic derecho = menu. ESC para guardar.", width / 2, 10, -1);
        // Inicio al estilo Lunar: logo y acceso directo a Emotes, Mods y Cosmeticos.
        int cx = width / 2, cy = height / 2;
        Draw.logo(c, cx - 28, cy - 78, 56);
        Draw.center(c, "BONTH CLIENT", cx, cy - 16, -1);
        button(c, mx, my, cx - 82, cy, 36, 28, "", 0xCC1B1E2A, () -> client.setScreen(new EmoteSlotsScreen(this)));
        Icons.dance(c, cx - 72, cy + 6, 16, 0xFFE8EAF2);
        button(c, mx, my, cx - 42, cy, 84, 28, "MODS", 0xCC1B1E2A, () -> client.setScreen(new ModMenuScreen(this)));
        button(c, mx, my, cx + 46, cy, 36, 28, "", 0xCC1B1E2A, () -> client.setScreen(new CosmeticsScreen(this)));
        Icons.shirt(c, cx + 56, cy + 6, 16, 0xFFE8EAF2);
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
            // X en la esquina de abajo a la derecha: quita el elemento del HUD con un clic
            int qx = st.x + s[0] - 5, qy = st.y + s[1] - 5;
            boolean ox = Draw.in(mx, my, qx, qy, 10, 10);
            Draw.round(c, qx, qy, 10, 10, 3, ox ? 0xFFE04848 : (over ? 0xE0B83A3A : 0x90802A2A));
            Draw.line(c, qx + 3, qy + 3, qx + 6, qy + 6, 1, 0xFFFFFFFF); Draw.line(c, qx + 6, qy + 3, qx + 3, qy + 6, 1, 0xFFFFFFFF);
            final Module mm = m;
            hits.add(new Hit(qx, qy, 10, 10, () -> { mm.state().enabled = false; sizes.remove(mm); if (menu == mm) menu = null; dragging = null; }));
        }
        if (hover != null) c.drawCenteredTextWithShadow(textRenderer, hover.label + "  (x" + String.format("%.1f", hover.num("scale")) + ")", width / 2, 24, Config.color());
        if (menu != null && menu.on()) drawMenu(c, mx, my);
    }

    /** Menu del clic derecho sobre un elemento: tamano, hacia donde crece y quitar. */
    private void drawMenu(DrawContext c, int mx, int my) {
        final Module m = menu;
        int w = 150, h = 6 + 5 * 20;
        int x = Math.max(2, Math.min(width - w - 2, menuX)), y = Math.max(2, Math.min(height - h - 2, menuY));
        Draw.round(c, x - 3, y - 3, w + 6, h + 4, 6, 0xEE0E1018);
        Draw.textShadow(c, m.label + "  x" + String.format("%.1f", m.num("scale")), x + 4, y + 2, Config.color());
        int by = y + 14;
        button(c, mx, my, x, by, 72, 18, "Agrandar +", 0xFF2B3A66, () -> resize(m, 0.1));
        button(c, mx, my, x + 78, by, 72, 18, "Achicar -", 0xFF2B3A66, () -> resize(m, -0.1));
        int g = Math.floorMod((int) m.num("grow"), 4);
        button(c, mx, my, x, by + 22, w, 18, GROW[g], 0xFF1B1E2A, () -> m.state().opts.put("grow", (double) ((Math.floorMod((int) m.num("grow"), 4) + 1) % 4)));
        button(c, mx, my, x, by + 44, w, 18, "Tamano normal (x1.0)", 0xFF1B1E2A, () -> resize(m, 1.0 - m.num("scale")));
        button(c, mx, my, x, by + 66, w, 18, "Quitar del HUD", 0xFF8A2A2A, () -> { m.state().enabled = false; sizes.remove(m); menu = null; });
        menuBox = new int[]{x - 3, y - 3, w + 6, h + 4};
    }
    private int[] menuBox;

    public boolean bClick(double mx, double my, int btn) {
        if (menu != null && btn == 0) {
            boolean inside = menuBox != null && Draw.in(mx, my, menuBox[0], menuBox[1], menuBox[2], menuBox[3]);
            if (inside) { for (int i = hits.size() - 1; i >= 0; i--) { Hit h = hits.get(i); if (Draw.in(mx, my, h.x(), h.y(), h.w(), h.h())) { h.action().run(); return true; } } return true; }
            menu = null; menuBox = null; return true;
        }
        if (btn == 1) {
            menu = null;
            for (var e : sizes.entrySet()) {
                if (!e.getKey().on()) continue;
                Config.State s = e.getKey().state();
                if (mx >= s.x && mx <= s.x + e.getValue()[0] && my >= s.y && my <= s.y + e.getValue()[1]) { menu = e.getKey(); menuX = (int) mx; menuY = (int) my; return true; }
            }
            return false;
        }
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
            if (mx >= s.x && mx <= s.x + e.getValue()[0] && my >= s.y && my <= s.y + e.getValue()[1]) { resize(m, Math.signum(vertical) * 0.1); return true; }
        }
        return false;
    }

    /** Elemento bajo el raton (para las teclas de tamano). */
    private Module under() {
        for (var e : sizes.entrySet()) {
            Module m = e.getKey();
            if (!m.on()) continue;
            Config.State s = m.state();
            if (lastMx >= s.x && lastMx <= s.x + e.getValue()[0] && lastMy >= s.y && lastMy <= s.y + e.getValue()[1]) return m;
        }
        return dragging;
    }

    /** Cambia el tamano manteniendo fija la esquina contraria a hacia donde crece (derecha/abajo por defecto). */
    private void resize(Module m, double d) {
        double old = m.num("scale"), v = Math.max(0.5, Math.min(4.0, Math.round((old + d) * 10) / 10.0));
        if (v == old) return;
        int[] sz = sizes.get(m);
        Config.State st = m.state();
        if (sz != null) {
            int g = Math.floorMod((int) m.num("grow"), 4);
            int nw = Math.round(sz[0] * (float) (v / old)), nh = Math.round(sz[1] * (float) (v / old));
            if (g == 1 || g == 3) st.x -= nw - sz[0];
            if (g == 2 || g == 3) st.y -= nh - sz[1];
            st.x = Math.max(0, Math.min(Math.max(0, width - nw), st.x));
            st.y = Math.max(0, Math.min(Math.max(0, height - nh), st.y));
        }
        st.opts.put("scale", v);
    }

    /** Shift derecho = agrandar, Ctrl derecho = achicar, Supr/Borrar = quitar el elemento del HUD. */
    public boolean bKey(int key, int scan, int mods) {
        Module m = under();
        if (m == null) return false;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) { resize(m, 0.1); return true; }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_CONTROL || key == org.lwjgl.glfw.GLFW.GLFW_KEY_MINUS) { resize(m, -0.1); return true; }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE || key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE) { m.state().enabled = false; sizes.remove(m); dragging = null; return true; }
        return false;
    }

    public boolean bRelease(double mx, double my, int btn) { dragging = null; return true; }
    @Override public void close() { Config.save(); client.setScreen(parent); }
    @Override public boolean shouldPause() { return false; }
}
