package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import java.util.ArrayList;
import java.util.List;

/** Armario de cosmeticos: categorias a la izquierda, cuadricula en el centro (un clic equipa o quita) y tu personaje a la derecha. */
public class CosmeticsScreen extends PanelScreen {
    private static final int LX = 10, LW = 104, GX = 122, GW = 270, CARD_W = 86, CARD_H = 98, TOP = 36, BOTTOM = PH - 10, COLS = 3;
    private static final int RX = 402, RW = 128;
    private String cat = "", search = "", hoverSlot = "";
    private boolean searchFocus, dragView;
    private double spin, lastX;

    @Override protected float maxScale() { return 1.35f; }

    public CosmeticsScreen(GuiScreen parent) { super("COSMETICOS", parent); }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        Closet.reloadIfChanged();
        if (Closet.ITEMS.isEmpty()) {
            Draw.center("Abre el juego desde Bonth Client para ver tus cosmeticos.", PW / 2, PH / 2 - 4, 0xFF8A8FA3);
            end();
            return;
        }
        int accent = Config.color();
        // ---- Categorias ----
        Draw.round(LX - 4, TOP - 4, LW + 8, BOTTOM - TOP + 4, 8, 0xFF161618);
        Draw.scaledText(Tr.t("CATEGORIAS"), LX + 4, TOP + 1, 0.75f, 0xFF5E6379);
        int y = TOP + 11;
        category("Todo", "", Closet.ITEMS.size(), y, accent); y += 17;
        for (Closet.Cat k : Closet.CATS) {
            int n = count(k.id);
            if (n == 0) continue;
            category(k.name, k.id, n, y, accent); y += 16;
        }

        Draw.round(GX, TOP, GW, 16, 6, searchFocus ? 0xFF252527 : 0xFF1A1A1C);
        if (searchFocus) Draw.border(GX, TOP, GW, 16, Draw.alpha(accent, 0xA0));
        String hint = search.isEmpty() && !searchFocus ? Tr.t("Buscar...") : search + (searchFocus && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Draw.textShadow(hint, GX + 8, TOP + 4, search.isEmpty() ? 0xFF6A6F85 : -1);
        hits.add(new Hit(GX, TOP, GW, 16, () -> searchFocus = true));

        List<Closet.Item> list = items();
        int gTop = TOP + 24, rows = (list.size() + COLS - 1) / COLS, content = rows * (CARD_H + 6);
        scroll = contentClamp(content, BOTTOM - gTop);
        clip(GX, gTop, GX + GW, BOTTOM);
        String tip = null;
        for (int i = 0; i < list.size(); i++) {
            Closet.Item it = list.get(i);
            int cx = GX + (i % COLS) * (CARD_W + 6), cy = gTop + (i / COLS) * (CARD_H + 6) - scroll;
            if (cy + CARD_H < gTop || cy > BOTTOM) continue;
            final boolean on = it.id.equals(Closet.EQUIPPED.get(it.slot));
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, gTop), CARD_W, CARD_H) && my < BOTTOM && my >= gTop;
            // borde redondeado (no cuadrado): del color del cliente si lo llevas puesto, claro al pasar el raton
            if (on || hover) Draw.round(cx - 1, cy - 1, CARD_W + 2, CARD_H + 2, 9, on ? accent | 0xFF000000 : 0x40FFFFFF);
            Draw.round(cx, cy, CARD_W, CARD_H, 8, on ? 0xFF232325 : hover ? 0xFF262628 : 0xFF1B1B1D);
            Draw.round(cx + 5, cy + 5, CARD_W - 10, 76, 6, 0xFF121214);
            if (!Skins.drawThumb(it.id, cx + 7, cy + 7, CARD_W - 14, 72)) Draw.center(it.name.isEmpty() ? "?" : it.name.substring(0, 1).toUpperCase(), cx + CARD_W / 2, cy + 38, 0xFF565658);
            if (it.locked) {
                Draw.fill(cx + 5, cy + 5, cx + CARD_W - 5, cy + 81, 0x99000000);
                Draw.round(cx + CARD_W / 2 - 7, cy + 37, 14, 11, 3, 0xFFE0B84A);
                Draw.border(cx + CARD_W / 2 - 4, cy + 31, 8, 8, 0xFFE0B84A);
            }
            if (on) Draw.round(cx + CARD_W - 19, cy + 8, 12, 12, 6, 0xFF2BAA5E);
            oneLine(it.name, cx + CARD_W / 2, cy + 85, CARD_W - 8, on ? -1 : 0xFFD6D9E8);
            if (it.plus) { // icono de Bonth+ abajo a la derecha de la vista previa
                plusBadge(cx + CARD_W - 21, cy + 65);
                if (Draw.in(mx, my, cx + CARD_W - 21, cy + 65, 14, 14) && my >= gTop && my < BOTTOM) tip = Tr.t("Disponible con Bonth+");
            }
            final String slot = it.slot, id = it.id;
            final boolean lk = it.locked;
            clipHit(cx, cy, CARD_W, CARD_H, gTop, BOTTOM, () -> { if (lk) say("Exclusivo: reclama un codigo en el launcher."); else Closet.equip(slot, on ? "" : id); });
        }
        Draw.noScissor();
        if (tip != null) { int tw = Draw.width(tip) + 12; Draw.round(mx + 8, my - 16, tw, 14, 4, 0xF0202022); Draw.border(mx + 8, my - 16, tw, 14, 0xFF7E58C8); Draw.textShadow(tip, mx + 14, my - 13, 0xFFE9DDFF); }
        if (list.isEmpty()) Draw.textShadow("Nada por aqui todavia.", GX + 4, gTop + 6, 0xFF8A8FA3);
        scrollBar(GX + GW + 1, gTop, BOTTOM, content);

        // Tu personaje
        Draw.round(RX, TOP, RW, BOTTOM - TOP, 8, 0xFF161618);
        if (!Skins.drawSheet("sheet-outfit", 6, 4, (int) Math.floor(spin), RX + 6, TOP + 6, RW - 12, 138)
            && !Skins.head(Badge.self(), RX + RW / 2 - 24, TOP + 40, 48)) Draw.center("Sin vista previa", RX + RW / 2, TOP + 70, 0xFF6A6F80);
        hoverSlot = "";
        int sy = TOP + 150, n = Closet.SLOTS.size(), sw = 28, gap = 4, per = 4;
        for (int i = 0; i < n; i++) {
            Closet.Slot s = Closet.SLOTS.get(i);
            int sx = RX + 6 + (i % per) * (sw + gap) + (RW - 12 - per * sw - (per - 1) * gap) / 2, yy = sy + (i / per) * (sw + gap);
            String id = Closet.EQUIPPED.get(s.id);
            boolean has = id != null && !id.isEmpty(), hv = Draw.in(mx, my, sx, yy, sw, sw);
            Draw.round(sx, yy, sw, sw, 6, has ? 0xFF28282A : hv ? 0xFF252527 : 0xFF1C1C1E);
            if (has) { Draw.border(sx, yy, sw, sw, Draw.alpha(accent, 0xB0)); Skins.drawThumb(id, sx + 2, yy + 2, sw - 4, sw - 4); }
            // espacio vacio: sin letra (al pasar el raton sale el nombre abajo)
            if (hv) hoverSlot = Tr.t(s.name);
            final String sid = s.id;
            if (has) hits.add(new Hit(sx, yy, sw, sw, () -> Closet.equip(sid, "")));
        }
        int by = BOTTOM - 22;
        button(mx, my, RX + 8, by, RW - 16, 16, "QUITAR TODO", 0xFF3A2430, () -> { for (Closet.Slot s : Closet.SLOTS) if (Closet.EQUIPPED.containsKey(s.id)) Closet.equip(s.id, ""); });
        if (!hoverSlot.isEmpty()) Draw.center(hoverSlot, RX + RW / 2, by - 12, 0xFF9AA0B8);
        end();
    }

    private void category(String name, final String id, int n, int y, int accent) {
        boolean on = cat.equals(id), hv = Draw.in(mx, my, LX, y, LW, 15);
        // fila: fondo suave con el color del cliente si esta elegida, puntito a la izquierda y el numero en una pastilla
        if (on) { Draw.round(LX, y, LW, 15, 6, Draw.alpha(accent, 0x40)); Draw.round(LX, y + 3, 3, 9, 1, accent); }
        else if (hv) Draw.round(LX, y, LW, 15, 6, 0xFF202022);
        Draw.round(LX + 8, y + 6, 4, 4, 2, on ? accent : hv ? 0xFF6A7090 : 0xFF3D3D3F);
        Draw.textShadow(Draw.trim(name, LW - 42), LX + 16, y + 4, on ? -1 : hv ? 0xFFE0E3EF : 0xFFB4B9CE);
        String cnt = String.valueOf(n);
        int cw = Draw.width(cnt) + 8, px = LX + LW - 4 - cw;
        Draw.round(px, y + 2, cw, 11, 5, on ? Draw.alpha(accent, 0x90) : 0xFF222224);
        Draw.textShadow(cnt, px + 4, y + 4, on ? -1 : 0xFF7E849C);
        hits.add(new Hit(LX, y, LW, 15, () -> { cat = id; scroll = 0; }));
    }

    /** Nombre en una sola linea y un poco mas chico, para que se vea mas el cosmetico. */
    private void oneLine(String raw, int cx, int y, int maxW, int color) {
        float f = 0.85f;
        String s = Draw.trim(Tr.t(raw), (int) (maxW / f));
        int w = (int) (Draw.width(s) * f);
        Draw.scaledText(s, cx - w / 2, y, f, color);
    }

    /** Icono redondo de Bonth+ (la B con un + morado). */
    private void plusBadge(int x, int y) {
        // circulo morado con anillo, la B en el centro y un "+" pequeno en su propia bolita
        Draw.round(x - 1, y - 1, 16, 16, 8, 0xFF9B6BFF);
        Draw.round(x, y, 14, 14, 7, 0xFF19191B);
        Draw.logo(x + 3, y + 3, 8);
        Draw.round(x + 9, y - 2, 7, 7, 3, 0xFFB98CFF);
        Draw.fill(x + 12, y - 1, x + 13, y + 4, 0xFFFFFFFF); Draw.fill(x + 10, y + 1, x + 15, y + 2, 0xFFFFFFFF);
    }

    private void nameLines(String raw, int cx, int y, int maxW, int color) {
        String s = Tr.t(raw);
        if (Draw.width(s) <= maxW) { Draw.textShadow(s, cx - Draw.width(s) / 2, y + 5, color); return; }
        String a = s, b = "";
        for (int i = s.length() - 1; i > 0; i--) if (s.charAt(i) == ' ' && Draw.width(s.substring(0, i)) <= maxW) { a = s.substring(0, i); b = s.substring(i + 1); break; }
        b = Draw.trim(b, maxW);
        Draw.textShadow(a, cx - Draw.width(a) / 2, y, color);
        Draw.textShadow(b, cx - Draw.width(b) / 2, y + 10, color);
    }

    private int count(String catId) { int n = 0; for (Closet.Item it : Closet.ITEMS) if (it.cat.equals(catId)) n++; return n; }

    private List<Closet.Item> items() {
        List<Closet.Item> out = new ArrayList<Closet.Item>();
        String q = search.toLowerCase();
        for (Closet.Item it : Closet.ITEMS) if ((cat.isEmpty() || it.cat.equals(cat)) && (q.isEmpty() || Tr.t(it.name).toLowerCase().contains(q))) out.add(it);
        return out;
    }

    @Override
    protected boolean click(int px, int py, int btn) {
        if (btn == 0 && Draw.in(px, py, RX, TOP, RW, 146)) { dragView = true; lastX = px; searchFocus = false; return true; }
        searchFocus = false;
        return super.click(px, py, btn);
    }
    @Override protected void bDrag(int mxs, int mys, int btn) { if (dragView) { int x = px(mxs); spin += (x - lastX) * 0.2; lastX = x; } }
    @Override protected void bRelease(int mxs, int mys, int btn) { dragView = false; }

    @Override
    protected boolean bKey(char chr, int key) {
        if (searchFocus) {
            if (key == Keyboard.KEY_BACK && !search.isEmpty()) { search = search.substring(0, search.length() - 1); scroll = 0; }
            else if (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN) searchFocus = false;
            else if (search.length() < 24 && chr >= 32) { search += chr; scroll = 0; }
            return true;
        }
        return super.bKey(chr, key);
    }
}
