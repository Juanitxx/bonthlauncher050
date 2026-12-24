package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.MathHelper;
import org.lwjgl.input.Keyboard;
import java.util.List;

/** Navegador de waypoints: lista, y una ventana para crear o editar (nombre, coordenadas, color, distancia y haz de luz). */
public class WaypointScreen extends PanelScreen {
    private static final String[] DIMS = {"TODOS", "OVERWORLD", "NETHER", "END"};
    private static final String[] DIM_IDS = {null, "minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};
    private static int dimFilter = 0;
    private static boolean dimOk(Config.Waypoint w) { return dimFilter == 0 || DIM_IDS[dimFilter].equals(w.dim); }
    private static int countDim(int f) { int n = 0; for (Config.Waypoint w : Config.data.waypoints) if (f == 0 || DIM_IDS[f].equals(w.dim)) n++; return n; }
    private static int shownCount() { return countDim(dimFilter); }

    private static final int BOTTOM = PH - 8;
    private boolean modal;
    private int editIndex = -1, focus = 0, color = 5;
    private final String[] fields = {"", "", "", ""};
    private boolean showDist = true, beam = true;
    private String dim = "";

    public WaypointScreen(GuiScreen parent) { super("WAYPOINTS", parent); }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        final List<Config.Waypoint> list = Config.data.waypoints;
        if (mc.thePlayer != null) button(mx, my, 12, 34, 140, 18, "+ ANADIR WAYPOINT", Draw.alpha(Config.color(), 0xE0), () -> openModal(-1));
        else Draw.textShadow("Entra a un mundo para anadir waypoints", 12, 40, 0xFF8A8FA3);
        boolean on = Module.WAYPOINTS.on();
        button(mx, my, PW - 200, 34, 160, 18, on ? "MOSTRAR EN EL MUNDO: SI" : "MOSTRAR EN EL MUNDO: NO", on ? 0xFF2BAA5E : 0xFFC0394D, () -> Module.WAYPOINTS.state().enabled = !Module.WAYPOINTS.state().enabled);
        // Waypoints por dimension (como en Lunar): Todos / Overworld / Nether / End, con cuantos hay en cada una
        int chipX = 12;
        for (int d = 0; d < DIMS.length; d++) {
            final int fd = d;
            String lab = Tr.t(DIMS[d]) + " (" + countDim(d) + ")";
            int bw = Draw.width(lab) + 16;
            button(mx, my, chipX, 58, bw, 18, lab, dimFilter == d ? Draw.alpha(Config.color(), 0xE0) : 0xFF262628, () -> { dimFilter = fd; scroll = 0; });
            chipX += bw + 5;
        }
        int top = 84, rowH = 26, content = shownCount() * rowH;
        scroll = contentClamp(content, BOTTOM - top);
        clip(8, top, PW - 8, BOTTOM);
        String here = Waypoints.dimension(mc);
        int row = 0;
        for (int i = 0; i < list.size(); i++) {
            final Config.Waypoint w = list.get(i);
            if (!dimOk(w)) continue;
            int y = top + (row++) * rowH - scroll;
            if (y + rowH < top || y > BOTTOM) continue;
            Draw.round(12, y, PW - 24, 22, 6, 0xFF1C1C1E);
            Draw.round(18, y + 5, 12, 12, 3, Config.pick(w.color));
            Draw.textShadow(Draw.trim(w.name, 130), 38, y + 7, -1);
            Draw.textShadow(w.x + " " + w.y + " " + w.z, 176, y + 7, 0xFFA8ACC0);
            Draw.textShadow(w.dim.replace("minecraft:", ""), 290, y + 7, 0xFF6A6F80);
            if (mc.thePlayer != null && w.dim.equals(here)) Draw.textShadow((int) Waypoints.dist(mc.thePlayer, w) + "m", 350, y + 7, 0xFFC8CCDC);
            if (y >= top - 4 && y + 20 <= BOTTOM) {
                int ey = y + 3;
                final int idx = i;
                button(mx, my, PW - 118, ey, 30, 16, w.enabled ? "ON" : "OFF", w.enabled ? 0xFF2BAA5E : 0xFFC0394D, () -> w.enabled = !w.enabled);
                button(mx, my, PW - 84, ey, 40, 16, "EDITAR", 0xFF303032, () -> openModal(idx));
                button(mx, my, PW - 40, ey, 20, 16, "x", 0xFF4A2630, () -> list.remove(w));
            }
        }
        Draw.noScissor();
        if (list.isEmpty()) Draw.textShadow("Todavia no tienes waypoints. Crea uno aqui o marca uno desde el juego con tus teclas.", 12, top + 6, 0xFF8A8FA3);
        else if (shownCount() == 0) Draw.textShadow("No hay waypoints en esta dimension", 12, top + 6, 0xFF8A8FA3);
        scrollBar(PW - 10, top, BOTTOM, content);
        if (modal) modal();
        end();
    }

    private void openModal(int index) {
        modal = true; editIndex = index; focus = 0;
        if (index >= 0) {
            Config.Waypoint w = Config.data.waypoints.get(index);
            fields[0] = w.name; fields[1] = String.valueOf(w.x); fields[2] = String.valueOf(w.y); fields[3] = String.valueOf(w.z);
            color = w.color; showDist = w.showDist; beam = w.beam; dim = w.dim;
        } else {
            fields[0] = "Waypoint " + (Config.data.waypoints.size() + 1);
            setCurrent();
            color = Math.floorMod(Config.data.waypoints.size(), Config.COLORS.length); showDist = true; beam = true;
            dim = Waypoints.dimension(mc);
        }
    }

    private void setCurrent() {
        if (mc.thePlayer == null) return;
        fields[1] = String.valueOf(MathHelper.floor_double(mc.thePlayer.posX)); fields[2] = String.valueOf(MathHelper.floor_double(mc.thePlayer.posY)); fields[3] = String.valueOf(MathHelper.floor_double(mc.thePlayer.posZ));
    }

    private void modal() {
        Draw.fill(0, 0, PW, PH, 0xA0000000);
        hits.add(new Hit(0, 0, PW, PH, () -> { }));
        int x = 90, y = 28, w = 360, h = 244;
        Draw.round(x, y, w, h, 9, 0xFF18181A);
        Draw.textShadow(editIndex >= 0 ? "Editar waypoint" : "Crear waypoint", x + 14, y + 12, -1);
        button(mx, my, x + w - 30, y + 8, 22, 16, "X", 0xFF4A2630, () -> modal = false);
        Draw.textShadow("Nombre", x + 14, y + 34, 0xFFD0D3E0);
        field(0, x + 14, y + 46, w - 28);
        Draw.textShadow("Coordenadas", x + 14, y + 72, 0xFFD0D3E0);
        String[] ax = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) { Draw.textShadow(ax[i], x + 14 + i * 90, y + 88, 0xFF8A8FA3); field(i + 1, x + 24 + i * 90, y + 84, 70); }
        button(mx, my, x + w - 124, y + 68, 110, 14, "Poner mi posicion", 0xFF303032, () -> setCurrent());
        Draw.textShadow(Tr.t("Dimension:") + " " + (dim.isEmpty() ? "?" : dim.replace("minecraft:", "")), x + 14, y + 110, 0xFF6A6F80);
        Draw.textShadow("Color", x + 14, y + 128, 0xFFD0D3E0);
        for (int i = 0; i < Config.COLORS.length; i++) {
            final int ci = i;
            int sx = x + 14 + i * 20;
            Draw.round(sx, y + 141, 16, 16, 4, Config.COLORS[i]);
            if (i == color) Draw.border(sx - 2, y + 139, 20, 20, 0xFFFFFFFF);
            hits.add(new Hit(sx, y + 141, 16, 16, () -> color = ci));
        }
        {
            int sx = x + 14 + Config.COLORS.length * 20;
            final int cur = Config.pick(color);
            boolean own = color >= 0x1000000;
            if (own) Draw.round(sx, y + 141, 16, 16, 4, cur);
            else for (int k = 0; k < 8; k++) Draw.fill(sx + 2 * k, y + 141, sx + 2 * k + 2, y + 157, 0xFF000000 | ColorPickerScreen.hsv(k / 8f, 0.8f, 1));
            if (own) Draw.border(sx - 2, y + 139, 20, 20, 0xFFFFFFFF);
            hits.add(new Hit(sx, y + 141, 16, 16, () -> mc.displayGuiScreen(new ColorPickerScreen(this, "Color", cur, rgb -> color = Config.custom(rgb)))));
        }
        toggle("Mostrar distancia", x + 14, y + 168, showDist, () -> showDist = !showDist);
        toggle("Haz de luz", x + 190, y + 168, beam, () -> beam = !beam);
        button(mx, my, x + w - 190, y + h - 30, 84, 20, "CANCELAR", 0xFF303032, () -> modal = false);
        button(mx, my, x + w - 98, y + h - 30, 84, 20, editIndex >= 0 ? "GUARDAR" : "CREAR", 0xFF2BAA5E, () -> save());
    }

    private void toggle(String label, int x, int y, boolean v, Runnable r) {
        button(mx, my, x, y, 34, 16, v ? "ON" : "OFF", v ? 0xFF2BAA5E : 0xFFC0394D, r);
        Draw.textShadow(label, x + 40, y + 4, 0xFFD0D3E0);
    }

    private void field(final int i, int x, int y, int w) {
        boolean f = focus == i;
        Draw.round(x, y, w, 16, 5, f ? 0xFF222224 : 0xFF0F0F11);
        if (f) Draw.border(x, y, w, 16, Config.color());
        String t = fields[i] + (f && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Draw.textShadow(Draw.trim(t, w - 8), x + 5, y + 4, -1);
        hits.add(new Hit(x, y, w, 16, () -> focus = i));
    }

    private void save() {
        try {
            String name = fields[0].trim().isEmpty() ? "Waypoint" : fields[0].trim();
            int x = Integer.parseInt(fields[1].trim()), y = Integer.parseInt(fields[2].trim()), z = Integer.parseInt(fields[3].trim());
            Config.Waypoint w;
            if (editIndex >= 0 && editIndex < Config.data.waypoints.size()) { w = Config.data.waypoints.get(editIndex); w.name = name; w.x = x; w.y = y; w.z = z; }
            else { w = new Config.Waypoint(name, dim.isEmpty() ? Waypoints.dimension(mc) : dim, x, y, z); Config.data.waypoints.add(w); }
            w.color = color; w.showDist = showDist; w.beam = beam;
            Module.WAYPOINTS.state().enabled = true;
            modal = false;
            Config.save();
        } catch (NumberFormatException e) { say("Las coordenadas deben ser numeros enteros"); }
    }

    @Override
    protected boolean bKey(char chr, int key) {
        if (modal) {
            if (key == Keyboard.KEY_ESCAPE) modal = false;
            else if (key == Keyboard.KEY_BACK) { if (!fields[focus].isEmpty()) fields[focus] = fields[focus].substring(0, fields[focus].length() - 1); }
            else if (key == Keyboard.KEY_TAB) focus = (focus + 1) % 4;
            else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) save();
            else if (chr >= 32) {
                if (focus == 0) { if (fields[0].length() < 24) fields[0] += chr; }
                else if ((Character.isDigit(chr) || (chr == '-' && fields[focus].isEmpty())) && fields[focus].length() < 9) fields[focus] += chr;
            }
            return true;
        }
        if (key == BonthMod.wpMenuKey.getKeyCode()) { close(); return true; }
        return super.bKey(chr, key);
    }

    @Override protected void bScroll(int mx, int my, int dir) { if (!modal) super.bScroll(mx, my, dir); }
}
