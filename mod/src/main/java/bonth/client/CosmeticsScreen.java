package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import java.util.ArrayList;
import java.util.List;

/** Cosmeticos como en un armario: categorias a la izquierda, tarjetas con vista previa, nombre abajo y boton de equipar; a la derecha tu personaje y lo que llevas. */
public class CosmeticsScreen extends PanelScreen {
    private static final int LX = 8, LW = 100, GX = 116, CARD_W = 88, CARD_H = 112, TOP = 40, BOTTOM = PH - 8;
    private int cat = -1; // -1 = todos
    private String search = "";
    private boolean searchFocus;

    public CosmeticsScreen(Screen parent) { super("Cosmeticos", "COSMETICOS", parent); }

    @Override
    public void render(DrawContext c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        Closet.reloadIfChanged();
        if (Closet.SLOTS.isEmpty()) {
            Draw.textShadow(c, "Abre el juego desde Bonth Launcher para ver tus cosmeticos.", 20, 60, 0xFF8A8FA3);
            end(c);
            return;
        }
        // Categorias
        int y = TOP;
        category(c, "Todos", -1, y); y += 20;
        for (int i = 0; i < Closet.SLOTS.size(); i++) { category(c, Closet.SLOTS.get(i).name(), i, y); y += 20; }

        // Buscador
        int sx = GX, sw = 280;
        Draw.round(c, sx, TOP - 8, sw, 14, 5, searchFocus ? 0xFF1A1D2A : 0xFF0E1018);
        Draw.textShadow(c, search.isEmpty() && !searchFocus ? "Buscar..." : search + (searchFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : ""), sx + 6, TOP - 5, search.isEmpty() ? 0xFF6A6F80 : -1);
        hits.add(new Hit(sx, TOP - 8, sw, 14, () -> searchFocus = true));

        List<Closet.Item> list = items();
        int gTop = TOP + 10, cols = 3, rows = (list.size() + cols - 1) / cols, content = rows * (CARD_H + 6);
        scroll = contentClamp(content, BOTTOM - gTop);
        scissor(c, GX, gTop, GX + 3 * (CARD_W + 8), BOTTOM);
        for (int i = 0; i < list.size(); i++) {
            Closet.Item it = list.get(i);
            int cx = GX + (i % cols) * (CARD_W + 8), cy = gTop + (i / cols) * (CARD_H + 6) - scroll;
            if (cy + CARD_H < gTop || cy > BOTTOM) continue;
            boolean on = it.id().equals(Closet.EQUIPPED.get(it.slot()));
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, gTop), CARD_W, CARD_H) && my < BOTTOM;
            Draw.round(c, cx, cy, CARD_W, CARD_H, 7, on ? 0xFF22304A : hover ? 0xFF222637 : 0xFF1A1D2A);
            if (on) Draw.border(c, cx, cy, CARD_W, CARD_H, Config.color());
            if (!Skins.drawThumb(c, it.id(), cx + 6, cy + 6, CARD_W - 12, 66)) {
                Draw.round(c, cx + 6, cy + 6, CARD_W - 12, 66, 5, 0xFF12141D);
                Draw.center(c, it.name().isEmpty() ? "?" : it.name().substring(0, 1).toUpperCase(), cx + CARD_W / 2, cy + 34, 0xFF55596E);
            }
            String nm = client.textRenderer.trimToWidth(Tr.t(it.name()), CARD_W - 8);
            Draw.textShadow(c, nm, cx + (CARD_W - Draw.width(nm)) / 2, cy + 77, -1);
            boolean bh = Draw.in(mx, my, cx + 6, cy + 91, CARD_W - 12, 15) && my >= gTop && my < BOTTOM;
            Draw.round(c, cx + 6, cy + 91, CARD_W - 12, 15, 5, on ? (bh ? 0xFFD04A5E : 0xFFC0394D) : (bh ? 0xFF35BB6C : 0xFF2BAA5E));
            String l = on ? "QUITAR" : "EQUIPAR";
            Draw.textShadow(c, l, cx + (CARD_W - Draw.width(l)) / 2, cy + 95, -1);
            final String slot = it.slot(), id = it.id();
            clipHit(cx, cy, CARD_W, CARD_H, gTop, BOTTOM, () -> Closet.equip(slot, on ? "" : id));
        }
        c.disableScissor();
        if (list.isEmpty()) Draw.textShadow(c, "Nada en esta categoria todavia.", GX, gTop + 6, 0xFF8A8FA3);
        scrollBar(c, GX + 3 * (CARD_W + 8) - 2, gTop, BOTTOM, content);

        // Tu equipo
        int rx = 404, rw = 128;
        Draw.round(c, rx, TOP - 8, rw, BOTTOM - TOP + 8, 7, 0xFF14161F);
        Draw.center(c, "TU EQUIPO", rx + rw / 2, TOP - 2, Config.color());
        String me = Accounts.current();
        // Tu outfit en 3D girando (lo dibuja el launcher con tu skin y lo que llevas puesto).
        if (!Skins.drawSheet(c, "sheet-outfit", 4, 3, (int) (System.currentTimeMillis() / 170), rx + 4, TOP + 6, rw - 8, 136)) {
            if (!Skins.figure(c, me, rx + rw / 2 - 32, TOP + 12, 4)) Draw.center(c, "Sin skin", rx + rw / 2, TOP + 60, 0xFF6A6F80);
        }
        int ly = TOP + 148;
        int shown = 0;
        for (Closet.Slot s : Closet.SLOTS) {
            String id = Closet.EQUIPPED.get(s.id());
            if (id == null || id.isEmpty() || ly > BOTTOM - 10) continue;
            String nm = id;
            for (Closet.Item it : Closet.ITEMS) if (it.id().equals(id)) { nm = it.name(); break; }
            Draw.textShadow(c, client.textRenderer.trimToWidth(Tr.t(s.name()) + ": " + Tr.t(nm), rw - 12), rx + 6, ly, 0xFFC8CCDC);
            ly += 11; shown++;
        }
        Draw.textShadow(c, "Look " + Looks.mine.cubeCount + " | render " + CosmeticsRender.drawn + " | emote " + Emotes.applied, rx + 4, BOTTOM - 10, 0xFF4A4F60);
        if (shown == 0) Draw.center(c, "Nada equipado", rx + rw / 2, TOP + 150, 0xFF6A6F80);
        end(c);
    }

    private void category(DrawContext c, String name, int idx, int y) {
        boolean on = cat == idx;
        button(c, mx, my, LX, y, LW, 17, name, on ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2E40, () -> { cat = idx; scroll = 0; });
    }

    private List<Closet.Item> items() {
        List<Closet.Item> out = new ArrayList<>();
        String slot = cat >= 0 && cat < Closet.SLOTS.size() ? Closet.SLOTS.get(cat).id() : null, q = search.toLowerCase();
        for (Closet.Item it : Closet.ITEMS) if ((slot == null || it.slot().equals(slot)) && (q.isEmpty() || it.name().toLowerCase().contains(q))) out.add(it);
        return out;
    }

    @Override
    public boolean bClick(double mxs, double mys, int btn) {
        searchFocus = false;
        boolean r = super.bClick(mxs, mys, btn);
        return r;
    }

    @Override public boolean bChar(char chr, int mods) {
        if (searchFocus && search.length() < 20 && chr >= 32) { search += chr; scroll = 0; return true; }
        return false;
    }

    @Override public boolean bKey(int key, int scan, int mods) {
        if (searchFocus) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; }
            else if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) searchFocus = false;
            return true;
        }
        return false;
    }
}
