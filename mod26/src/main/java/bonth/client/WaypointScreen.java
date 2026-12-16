package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;

/** Navegador de waypoints: lista, y una ventana para crear o editar (nombre, coordenadas, color, distancia y haz de luz). */
public class WaypointScreen extends PanelScreen {
    private static final String[] DIMS = {"TODOS", "OVERWORLD", "NETHER", "END"};
    private static final String[] DIM_IDS = {null, "minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};
    private static int dimFilter = 0;
    private static boolean dimOk(Config.Waypoint w) { return dimFilter == 0 || DIM_IDS[dimFilter].equals(w.dim); }
    private static int countDim(int f) { int n = 0; for (Config.Waypoint w : Config.data.waypoints) if (f == 0 || DIM_IDS[f].equals(w.dim)) n++; return n; }
    private static int shownCount() { return countDim(dimFilter); }

    private static final int TOP = 40, BOTTOM = PH - 8;
    private boolean modal;
    private int editIndex = -1, focus = 0, color = 5;
    private final String[] fields = {"", "", "", ""}; // nombre, x, y, z
    private boolean showDist = true, beam = true;
    private String dim = "";

    public WaypointScreen(Screen parent) { super("Waypoints", "WAYPOINTS", parent); }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        var list = Config.data.waypoints;
        if (client.player != null) button(c, mx, my, 12, 34, 140, 18, "+ ANADIR WAYPOINT", Draw.alpha(Config.color(), 0xE0), () -> openModal(-1));
        else Draw.textShadow(c, "Entra a un mundo para anadir waypoints", 12, 40, 0xFF8A8FA3);
        boolean on = Module.WAYPOINTS.on();
        button(c, mx, my, PW - 200, 34, 160, 18, on ? "MOSTRAR EN EL MUNDO: SI" : "MOSTRAR EN EL MUNDO: NO", on ? 0xFF2BAA5E : 0xFFC0394D, () -> Module.WAYPOINTS.state().enabled = !Module.WAYPOINTS.state().enabled);
        // Waypoints por dimension (como en Lunar): Todos / Overworld / Nether / End, con cuantos hay en cada una
        int chipX = 12;
        for (int d = 0; d < DIMS.length; d++) {
            final int fd = d;
            String lab = Tr.t(DIMS[d]) + " (" + countDim(d) + ")";
            int bw = Draw.width(lab) + 16;
            button(c, mx, my, chipX, 58, bw, 18, lab, dimFilter == d ? Draw.alpha(Config.color(), 0xE0) : 0xFF23273A, () -> { dimFilter = fd; scroll = 0; });
            chipX += bw + 5;
        }
        int top = 84, rowH = 26, content = shownCount() * rowH;
        scroll = contentClamp(content, BOTTOM - top);
        scissor(c, 8, top, PW - 8, BOTTOM);
        String here = Waypoints.dimension(client);
        int row = 0;
        for (int i = 0; i < list.size(); i++) {
            Config.Waypoint w = list.get(i);
            if (!dimOk(w)) continue;
            int y = top + (row++) * rowH - scroll;
            if (y + rowH < top || y > BOTTOM) continue;
            Draw.round(c, 12, y, PW - 24, 22, 6, 0xFF1A1D2A);
            Draw.round(c, 18, y + 5, 12, 12, 3, Config.pick(w.color));
            Draw.textShadow(c, Draw.trim(w.name, 130), 38, y + 7, -1);
            Draw.textShadow(c, w.x + " " + w.y + " " + w.z, 176, y + 7, 0xFFA8ACC0);
            Draw.textShadow(c, w.dim.replace("minecraft:", ""), 290, y + 7, 0xFF6A6F80);
            if (client.player != null && w.dim.equals(here)) {
                double dx = client.player.getX() - w.x, dy = client.player.getY() - w.y, dz = client.player.getZ() - w.z;
                Draw.textShadow(c, (int) Math.sqrt(dx * dx + dy * dy + dz * dz) + "m", 350, y + 7, 0xFFC8CCDC);
            }
            if (y >= top - 4 && y + 20 <= BOTTOM) {
                int ey = y + 3;
                button(c, mx, my, PW - 118, ey, 30, 16, w.enabled ? "ON" : "OFF", w.enabled ? 0xFF2BAA5E : 0xFFC0394D, () -> w.enabled = !w.enabled);
                final int idx = i;
                button(c, mx, my, PW - 84, ey, 40, 16, "EDITAR", 0xFF2C3148, () -> openModal(idx));
                button(c, mx, my, PW - 40, ey, 20, 16, "x", 0xFF4A2630, () -> Config.data.waypoints.remove(w));
            }
        }
        c.disableScissor();
        if (list.isEmpty()) Draw.textShadow(c, "Todavia no tienes waypoints. Crea uno aqui o marca uno desde el juego con tus teclas.", 12, top + 6, 0xFF8A8FA3);
        else if (shownCount() == 0) Draw.textShadow(c, "No hay waypoints en esta dimension", 12, top + 6, 0xFF8A8FA3);
        scrollBar(c, PW - 10, top, BOTTOM, content);
        if (modal) modal(c);
        end(c);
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
            dim = Waypoints.dimension(client);
        }
    }

    private void setCurrent() {
        if (client.player == null) return;
        fields[1] = String.valueOf(client.player.getBlockX()); fields[2] = String.valueOf(client.player.getBlockY()); fields[3] = String.valueOf(client.player.getBlockZ());
    }

    private void modal(GuiGraphicsExtractor c) {
        c.fill(0, 0, PW, PH, 0xA0000000);
        hits.add(new Hit(0, 0, PW, PH, () -> { })); // tapa la lista de atras
        int x = 90, y = 28, w = 360, h = 244;
        Draw.round(c, x, y, w, h, 9, 0xFF161922);
        Draw.textShadow(c, editIndex >= 0 ? "Editar waypoint" : "Crear waypoint", x + 14, y + 12, -1);
        button(c, mx, my, x + w - 30, y + 8, 22, 16, "X", 0xFF4A2630, () -> modal = false);
        label(c, "Nombre", x + 14, y + 34);
        field(c, 0, x + 14, y + 46, w - 28);
        label(c, "Coordenadas", x + 14, y + 72);
        String[] ax = {"X", "Y", "Z"};
        for (int i = 0; i < 3; i++) { Draw.textShadow(c, ax[i], x + 14 + i * 90, y + 88, 0xFF8A8FA3); field(c, i + 1, x + 24 + i * 90, y + 84, 70); }
        button(c, mx, my, x + w - 124, y + 68, 110, 14, "Poner mi posicion", 0xFF2C3148, this::setCurrent);
        Draw.textShadow(c, "Dimension: " + (dim.isEmpty() ? "?" : dim.replace("minecraft:", "")), x + 14, y + 110, 0xFF6A6F80);
        label(c, "Color", x + 14, y + 128);
        for (int i = 0; i < Config.COLORS.length; i++) {
            final int ci = i;
            int sx = x + 14 + i * 20;
            Draw.round(c, sx, y + 141, 16, 16, 4, Config.COLORS[i]);
            if (i == color) Draw.border(c, sx - 2, y + 139, 20, 20, 0xFFFFFFFF);
            hits.add(new Hit(sx, y + 141, 16, 16, () -> color = ci));
        }
        {
            int sx = x + 14 + Config.COLORS.length * 20, cur = Config.pick(color);
            boolean own = color >= 0x1000000;
            if (own) Draw.round(c, sx, y + 141, 16, 16, 4, cur);
            else for (int k = 0; k < 8; k++) c.fill(sx + 2 * k, y + 141, sx + 2 * k + 2, y + 157, 0xFF000000 | ColorPickerScreen.hsv(k / 8f, 0.8f, 1));
            if (own) Draw.border(c, sx - 2, y + 139, 20, 20, 0xFFFFFFFF);
            hits.add(new Hit(sx, y + 141, 16, 16, () -> Bonth26.open(client, new ColorPickerScreen(this, "Color", cur, rgb -> color = Config.custom(rgb)))));
        }
        toggle(c, "Mostrar distancia", x + 14, y + 168, showDist, () -> showDist = !showDist);
        toggle(c, "Haz de luz", x + 190, y + 168, beam, () -> beam = !beam);
        button(c, mx, my, x + w - 190, y + h - 30, 84, 20, "CANCELAR", 0xFF2C3148, () -> modal = false);
        button(c, mx, my, x + w - 98, y + h - 30, 84, 20, editIndex >= 0 ? "GUARDAR" : "CREAR", 0xFF2BAA5E, this::save);
    }

    private void label(GuiGraphicsExtractor c, String s, int x, int y) { Draw.textShadow(c, s, x, y, 0xFFD0D3E0); }

    private void toggle(GuiGraphicsExtractor c, String label, int x, int y, boolean v, Runnable r) {
        button(c, mx, my, x, y, 34, 16, v ? "ON" : "OFF", v ? 0xFF2BAA5E : 0xFFC0394D, r);
        Draw.textShadow(c, label, x + 40, y + 4, 0xFFD0D3E0);
    }

    private void field(GuiGraphicsExtractor c, int i, int x, int y, int w) {
        boolean f = focus == i;
        Draw.round(c, x, y, w, 16, 5, f ? 0xFF1F2334 : 0xFF0E1018);
        if (f) Draw.border(c, x, y, w, 16, Config.color());
        String t = fields[i] + (f && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Draw.textShadow(c, Draw.trim(t, w - 8), x + 5, y + 4, -1);
        final int fi = i;
        hits.add(new Hit(x, y, w, 16, () -> focus = fi));
    }

    private void save() {
        try {
            String name = fields[0].trim().isEmpty() ? "Waypoint" : fields[0].trim();
            int x = Integer.parseInt(fields[1].trim()), y = Integer.parseInt(fields[2].trim()), z = Integer.parseInt(fields[3].trim());
            Config.Waypoint w;
            if (editIndex >= 0 && editIndex < Config.data.waypoints.size()) { w = Config.data.waypoints.get(editIndex); w.name = name; w.x = x; w.y = y; w.z = z; }
            else { w = new Config.Waypoint(name, dim.isEmpty() ? Waypoints.dimension(client) : dim, x, y, z); Config.data.waypoints.add(w); }
            w.color = color; w.showDist = showDist; w.beam = beam;
            Module.WAYPOINTS.state().enabled = true;
            modal = false;
            Config.save();
        } catch (NumberFormatException e) { say("Las coordenadas deben ser numeros enteros"); }
    }

    @Override
    public boolean bChar(char chr, int mods) {
        if (!modal || chr < 32) return false;
        if (focus == 0) { if (fields[0].length() < 24) fields[0] += chr; }
        else if ((Character.isDigit(chr) || (chr == '-' && fields[focus].isEmpty())) && fields[focus].length() < 9) fields[focus] += chr;
        return true;
    }

    @Override
    public boolean bKey(int key, int scan, int mods) {
        if (modal) {
            if (key == InputConstants.KEY_ESCAPE) { modal = false; return true; }
            if (key == InputConstants.KEY_BACKSPACE && !fields[focus].isEmpty()) fields[focus] = fields[focus].substring(0, fields[focus].length() - 1);
            else if (key == InputConstants.KEY_TAB) focus = (focus + 1) % 4;
            else if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) save();
            return true;
        }
        if (Compat.matches(Bonth.wpMenuKey, key, scan)) { close(); return true; }
        return false;
    }

    @Override public boolean bScroll(double mxs, double mys, double h, double v) { return modal || super.bScroll(mxs, mys, h, v); }
}
