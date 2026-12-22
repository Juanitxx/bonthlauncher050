package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Keyboard;
import java.util.EnumMap;
import java.util.Map;

/** Editor de HUD (Shift derecho): inicio al estilo Lunar con MODS y Emotes; arrastra elementos, la rueda cambia su tamano, clic derecho = menu. */
public class HudEditorScreen extends BScreen {
    private final Map<Module, int[]> sizes = new EnumMap<Module, int[]>(Module.class);
    private final GuiScreen parent;
    private Module dragging;
    private int offX, offY, lastMx, lastMy;
    private Module menu; private int menuX, menuY;
    private int[] menuBox;
    private static final String[] GROW = {"Crece: derecha y abajo", "Crece: izquierda y abajo", "Crece: derecha y arriba", "Crece: izquierda y arriba"};

    public HudEditorScreen() { this(null); }
    public HudEditorScreen(GuiScreen parent) { this.parent = parent; }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        hits.clear();
        lastMx = mx; lastMy = my;
        Draw.fill(0, 0, width, height, 0x70000000);
        Draw.fill(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        Draw.fill(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);
        Draw.center("Arrastra los elementos. Rueda = tamano, Supr o la X = quitar, clic derecho = menu. ESC para guardar.", width / 2, 10, -1);
        int cx = width / 2, cy = height / 2;
        Draw.logo(cx - 28, cy - 78, 56);
        Draw.center("BONTH CLIENT", cx, cy - 16, -1);
        button(mx, my, cx - 82, cy, 36, 28, "", 0xCC1B1E2A, () -> mc.displayGuiScreen(new EmoteSlotsScreen(this)));
        Icons.dance(cx - 72, cy + 6, 16, 0xFFE8EAF2);
        button(mx, my, cx - 42, cy, 84, 28, "MODS", 0xCC1B1E2A, () -> mc.displayGuiScreen(new ModMenuScreen(this)));
        button(mx, my, cx + 46, cy, 36, 28, "", 0xCC1B1E2A, () -> mc.displayGuiScreen(new CosmeticsScreen(this)));
        Icons.shirt(cx + 56, cy + 6, 16, 0xFFE8EAF2);
        Draw.center("Emotes", cx - 64, cy + 32, 0xFFA8ACC0);
        Draw.center("Cosmeticos", cx + 64, cy + 32, 0xFFA8ACC0);
        ScaledResolution sr = new ScaledResolution(mc);
        Module hover = null;
        for (Module m : Module.values()) {
            if (!m.hud || !m.on()) continue;
            int[] s = Hud.draw(m, true, sr);
            sizes.put(m, s);
            Config.State st = m.state();
            boolean over = mx >= st.x && mx <= st.x + s[0] && my >= st.y && my <= st.y + s[1];
            if (over) hover = m;
            Draw.border(st.x - 1, st.y - 1, s[0] + 2, s[1] + 2, m == dragging || over ? 0xFFFFFFFF : Config.color());
            // X en la esquina de abajo a la derecha: quita el elemento del HUD con un clic
            int qx = st.x + s[0] - 5, qy = st.y + s[1] - 5;
            boolean ox = Draw.in(mx, my, qx, qy, 10, 10);
            Draw.round(qx, qy, 10, 10, 3, ox ? 0xFFE04848 : (over ? 0xE0B83A3A : 0x90802A2A));
            Draw.line(qx + 3, qy + 3, qx + 7, qy + 7, 1.2f, 0xFFFFFFFF); Draw.line(qx + 7, qy + 3, qx + 3, qy + 7, 1.2f, 0xFFFFFFFF);
            final Module mm = m;
            hits.add(new Hit(qx, qy, 10, 10, () -> { mm.state().enabled = false; sizes.remove(mm); if (menu == mm) menu = null; dragging = null; }));
        }
        if (hover != null) Draw.center(Tr.t(hover.label) + "  (x" + String.format(java.util.Locale.ROOT, "%.1f", hover.num("scale")) + ")", width / 2, 24, Config.color());
        if (menu != null && menu.on()) drawMenu(mx, my); else menuBox = null;
    }

    private void drawMenu(int mx, int my) {
        final Module m = menu;
        int w = 150, h = 6 + 5 * 20;
        int x = Math.max(2, Math.min(width - w - 2, menuX)), y = Math.max(2, Math.min(height - h - 2, menuY));
        Draw.round(x - 3, y - 3, w + 6, h + 4, 6, 0xEE0E1018);
        Draw.textShadow(Tr.t(m.label) + "  x" + String.format(java.util.Locale.ROOT, "%.1f", m.num("scale")), x + 4, y + 2, Config.color());
        int by = y + 14;
        button(mx, my, x, by, 72, 18, "Agrandar +", 0xFF2B3A66, () -> resize(m, 0.1));
        button(mx, my, x + 78, by, 72, 18, "Achicar -", 0xFF2B3A66, () -> resize(m, -0.1));
        int g = Math.floorMod((int) m.num("grow"), 4);
        button(mx, my, x, by + 22, w, 18, GROW[g], 0xFF1B1E2A, () -> m.state().opts.put("grow", (double) ((Math.floorMod((int) m.num("grow"), 4) + 1) % 4)));
        button(mx, my, x, by + 44, w, 18, "Tamano normal (x1.0)", 0xFF1B1E2A, () -> resize(m, 1.0 - m.num("scale")));
        button(mx, my, x, by + 66, w, 18, "Quitar del HUD", 0xFF8A2A2A, () -> { m.state().enabled = false; sizes.remove(m); menu = null; });
        menuBox = new int[]{x - 3, y - 3, w + 6, h + 4};
    }

    private Module at(int mx, int my) {
        for (Map.Entry<Module, int[]> e : sizes.entrySet()) {
            if (!e.getKey().on()) continue;
            Config.State s = e.getKey().state();
            if (mx >= s.x && mx <= s.x + e.getValue()[0] && my >= s.y && my <= s.y + e.getValue()[1]) return e.getKey();
        }
        return null;
    }

    @Override
    protected boolean bClick(int mx, int my, int btn) {
        if (menu != null && btn == 0) {
            if (menuBox != null && Draw.in(mx, my, menuBox[0], menuBox[1], menuBox[2], menuBox[3])) { clickHits(mx, my); return true; }
            menu = null; menuBox = null; return true;
        }
        if (btn == 1) {
            menu = at(mx, my);
            if (menu != null) { menuX = mx; menuY = my; }
            return true;
        }
        if (btn != 0) return true;
        if (clickHits(mx, my)) return true;
        Module m = at(mx, my);
        if (m != null) { dragging = m; offX = mx - m.state().x; offY = my - m.state().y; }
        return true;
    }

    @Override
    protected void bDrag(int mx, int my, int btn) {
        if (dragging == null) return;
        int[] size = sizes.get(dragging);
        dragging.state().x = Math.max(0, Math.min(width - size[0], mx - offX));
        dragging.state().y = Math.max(0, Math.min(height - size[1], my - offY));
    }

    @Override protected void bRelease(int mx, int my, int btn) { dragging = null; }

    @Override
    protected void bScroll(int mx, int my, int dir) {
        Module m = at(mx, my);
        if (m != null) resize(m, dir * 0.1);
    }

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

    @Override
    protected boolean bKey(char c, int key) {
        if (key == Keyboard.KEY_ESCAPE || key == BonthMod.menuKey.getKeyCode()) { Config.save(); mc.displayGuiScreen(parent); return true; }
        Module m = at(lastMx, lastMy);
        if (m == null) m = dragging;
        if (m == null) return true;
        if (key == Keyboard.KEY_EQUALS || key == Keyboard.KEY_ADD) { resize(m, 0.1); return true; }
        if (key == Keyboard.KEY_MINUS || key == Keyboard.KEY_SUBTRACT) { resize(m, -0.1); return true; }
        if (key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK) { m.state().enabled = false; sizes.remove(m); dragging = null; }
        return true;
    }
}
