package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import java.util.ArrayList;
import java.util.List;

/**
 * Emotes: categorias a la izquierda, tus emotes en el centro (pasa el mouse y se mueve; clic = equipar o quitar; arrastra a un espacio;
 * clic derecho = vista grande) y la rueda de 8 espacios a la derecha.
 */
public class EmoteSlotsScreen extends PanelScreen {
    private static final int LX = 10, LW = 96, GX = 114, CARD_W = 90, CARD_H = 104, GAP = 6, COLS = 3, TOP = 36, BOTTOM = PH - 10;
    private static final int RX = 404, RW = 126, SLOT_W = 56;
    private static int SLOT_H = 52;
    private String cat = "", hoverId = "", big = "", pressId = "";
    private int sel = -1, pressSlot = -1, pressMode;
    private long hoverSince, bigSince;
    private int pressX, pressY;
    private boolean dragging;
    private final List<int[]> cardRects = new ArrayList<int[]>();
    private final List<String> cardIds = new ArrayList<String>();

    @Override protected float maxScale() { return 1.35f; }

    public EmoteSlotsScreen(GuiScreen parent) { super("EMOTES", parent); }

    private List<Closet.Emo> list() {
        List<Closet.Emo> out = new ArrayList<Closet.Emo>();
        for (Closet.Emo e : Closet.EMOTES) if (cat.isEmpty() || cat.equals(e.cat)) out.add(e);
        return out;
    }
    private int count(String id) { int n = 0; for (Closet.Emo e : Closet.EMOTES) if (id.equals(e.cat)) n++; return n; }
    private int slotOf(String id) { for (int i = 0; i < Closet.MAX; i++) if (Closet.SLOTS8[i].equals(id)) return i; return -1; }
    /** Con Bonth+ (16 espacios) la rueda va en 2 paginas de 8, igual que en el juego. */
    private static int page;
    private static int first() { return Closet.MAX > 8 ? Math.min(page, 1) * 8 : 0; }
    private static int shown() { return Math.min(8, Closet.MAX - first()); }
    private static int slotX(int i) { return RX + 4 + ((i - first()) % 2) * (SLOT_W + 4); }
    private static int slotY(int i) { return TOP + 14 + ((i - first()) / 2) * (SLOT_H + 4); }
    private int slotAt(int px, int py) { for (int i = first(); i < first() + shown(); i++) if (Draw.in(px, py, slotX(i), slotY(i), SLOT_W, SLOT_H)) return i; return -1; }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        Closet.reloadIfChanged();
        if (Closet.EMOTES.isEmpty()) {
            Draw.center("Abre el juego desde Bonth Client para ver tus emotes.", PW / 2, PH / 2 - 4, 0xFF8A8FA3);
            end();
            return;
        }
        int accent = Config.color();
        cardRects.clear(); cardIds.clear();
        int y = TOP;
        category("Todos", "", Closet.EMOTES.size(), y, accent); y += 17;
        for (Closet.Cat k : Closet.EMOTE_CATS) {
            int n = count(k.id);
            if (n == 0) continue;
            category(k.name, k.id, n, y, accent); y += 16;
        }

        List<Closet.Emo> list = list();
        int gTop = TOP, rows = (list.size() + COLS - 1) / COLS, content = rows * (CARD_H + GAP);
        scroll = contentClamp(content, BOTTOM - gTop);
        clip(GX, gTop, GX + COLS * (CARD_W + GAP), BOTTOM);
        String nowHover = "";
        boolean free = big.isEmpty() && !dragging;
        for (int i = 0; i < list.size(); i++) {
            Closet.Emo e = list.get(i);
            int cx = GX + (i % COLS) * (CARD_W + GAP), cy = gTop + (i / COLS) * (CARD_H + GAP) - scroll;
            if (cy + CARD_H < gTop || cy > BOTTOM) continue;
            int at = slotOf(e.id);
            boolean hover = free && Draw.in(mx, my, cx, Math.max(cy, gTop), CARD_W, CARD_H) && my < BOTTOM && my >= gTop;
            if (hover) nowHover = e.id;
            if (at >= 0 || hover) Draw.round(cx - 1, cy - 1, CARD_W + 2, CARD_H + 2, 9, at >= 0 ? accent | 0xFF000000 : 0x40FFFFFF);
            Draw.round(cx, cy, CARD_W, CARD_H, 8, at >= 0 ? 0xFF232325 : hover ? 0xFF262628 : 0xFF1B1B1D);
            double t = hover && e.id.equals(hoverId) ? (System.currentTimeMillis() - hoverSince) / 1000.0 : 0;
            boolean shown = hover && Skins.drawSheet("sheet-emo-" + e.id, 4, 3, Skins.emoteFrame(e.anim, t), cx + 4, cy + 4, CARD_W - 8, 76);
            if (!shown && !Skins.drawThumb("emo-" + e.id, cx + 4, cy + 4, CARD_W - 8, 76)) Icons.dance(cx + CARD_W / 2 - 12, cy + 28, 24, accent);
            if (at >= 0) { Draw.round(cx + 5, cy + 5, 13, 13, 6, accent); Draw.textShadow(String.valueOf(at + 1), cx + 9, cy + 8, 0xFF121214); }
            if (e.locked) {
                Draw.round(cx + 2, cy + 2, CARD_W - 4, CARD_H - 4, 7, 0x990A0A0C);
                Draw.round(cx + CARD_W / 2 - 7, cy + 34, 14, 11, 3, 0xFFE0B84A);
                Draw.border(cx + CARD_W / 2 - 4, cy + 28, 8, 8, 0xFFE0B84A);
            }
            String nm = Draw.trim(e.name, CARD_W - 8);
            Draw.textShadow(nm, cx + (CARD_W - Draw.width(nm)) / 2, cy + 86, e.locked ? 0xFF8A8FA3 : -1);
            String bd = e.locked ? Tr.t("Bloqueado") : "gratis".equals(e.cat) ? Tr.t(catName(e.cat)) : ""; // solo los gratis dicen "Gratis"
            Draw.textShadow(bd, cx + (CARD_W - Draw.width(bd)) / 2, cy + 95, e.locked ? 0xFFE8B84A : 0xFF6A6F85);
            cardIds.add(e.id);
            cardRects.add(new int[]{cx, Math.max(cy, gTop), CARD_W, Math.min(cy + CARD_H, BOTTOM) - Math.max(cy, gTop)});
        }
        Draw.noScissor();
        if (!nowHover.equals(hoverId)) { hoverId = nowHover; hoverSince = System.currentTimeMillis(); }
        scrollBar(GX + COLS * (CARD_W + GAP) - 2, gTop, BOTTOM, content);

        // Rueda
        Draw.round(RX, TOP - 8, RW, BOTTOM - TOP + 8, 8, 0xFF151517);
        Draw.center(Closet.MAX > 8 ? Tr.t("TU RUEDA") + "  " + (Math.min(page, 1) + 1) + "/2" : "TU RUEDA", RX + RW / 2, TOP - 3, 0xFFE6E8F0);
        if (page > 0 && Closet.MAX <= 8) page = 0;
        SLOT_H = 52;
        boolean compact = false;
        if (Closet.MAX > 8) {
            // flechas de pagina (al arrastrar un emote encima tambien cambian de pagina)
            int py = BOTTOM - 16;
            boolean l = Draw.in(mx, my, RX + 6, py, 26, 14), r = Draw.in(mx, my, RX + RW - 32, py, 26, 14);
            if (dragging && (l && page == 1 || r && page == 0)) page = 1 - page;
            pageBtn(RX + 6, py, "<", page == 1, l, accent, () -> page = 0);
            pageBtn(RX + RW - 32, py, ">", page == 0, r, accent, () -> page = 1);
            for (int k = 0; k < 2; k++) Draw.round(RX + RW / 2 - 7 + k * 9, py + 5, 5, 5, 2, k == page ? accent | 0xFF000000 : 0xFF3D3D3F);
        }
        int over = dragging ? slotAt(mx, my) : -1;
        for (int i = first(); i < first() + shown(); i++) {
            int sx = slotX(i), sy = slotY(i);
            String id = Closet.SLOTS8[i];
            boolean on = i == sel, hv = Draw.in(mx, my, sx, sy, SLOT_W, SLOT_H) && free;
            boolean lifted = dragging && pressMode == 2 && pressSlot == i;
            Draw.round(sx, sy, SLOT_W, SLOT_H, 7, i == over ? Draw.alpha(accent, 0x55) : on ? 0xFF363638 : hv ? 0xFF252527 : 0xFF1D1D1F);
            if (on || i == over) Draw.border(sx, sy, SLOT_W, SLOT_H, accent);
            if (!compact) Draw.textShadow(String.valueOf(i + 1), sx + 4, sy + 4, 0xFF6A6F80);
            if (compact) {
                if (!id.isEmpty() && !lifted) {
                    Closet.Emo e = Closet.emote(id);
                    if (!Skins.drawThumb("emo-" + id, sx + 2, sy + 2, 22, 22)) Icons.dance(sx + 5, sy + 5, 16, accent);
                    Draw.textShadow(Draw.trim(e == null ? id : e.name, SLOT_W - 28), sx + 26, sy + 9, -1);
                } else if (id.isEmpty()) Draw.textShadow(String.valueOf(i + 1), sx + SLOT_W / 2 - 3, sy + 9, 0xFF3D3D3F);
                continue;
            }
            if (!id.isEmpty() && !lifted) {
                Closet.Emo e = Closet.emote(id);
                if (!Skins.drawThumb("emo-" + id, sx + 11, sy + 3, 34, 34)) Icons.dance(sx + 17, sy + 8, 22, accent);
                String tt = Draw.trim(e == null ? id : e.name, SLOT_W - 4);
                Draw.textShadow(tt, sx + (SLOT_W - Draw.width(tt)) / 2, sy + 40, -1);
            } else if (id.isEmpty()) Icons.dance(sx + SLOT_W / 2 - 9, sy + 14, 18, 0xFF3D3D3F);
        }
        if (!big.isEmpty()) bigPreview();
        if (dragging && !pressId.isEmpty()) {
            Draw.round(mx - 24, my - 24, 48, 48, 8, 0xCC2A2A2C);
            Draw.border(mx - 24, my - 24, 48, 48, accent);
            if (!Skins.drawThumb("emo-" + pressId, mx - 22, my - 22, 44, 44)) Icons.dance(mx - 12, my - 12, 24, accent);
        }
        end();
    }

    private String catName(String id) { for (Closet.Cat k : Closet.EMOTE_CATS) if (k.id.equals(id)) return k.name; return id; }

    private void pageBtn(int x, int y, String lbl, boolean on, boolean hv, int accent, Runnable a) {
        Draw.round(x, y, 26, 14, 5, on ? (hv ? Draw.alpha(accent, 0xC0) : 0xFF2A2A2C) : 0xFF1C1C1E);
        Draw.center(lbl, x + 13, y + 3, on ? -1 : 0xFF4C4C4E);
        if (on) hits.add(new Hit(x, y, 26, 14, a));
    }

    private void category(String name, final String id, int n, int y, int accent) {
        boolean on = cat.equals(id), hv = Draw.in(mx, my, LX, y, LW, 15);
        if (on) Draw.round(LX, y, LW, 15, 6, Draw.alpha(accent, 0x55));
        else if (hv) Draw.round(LX, y, LW, 15, 6, 0xFF202022);
        if (on) Draw.fill(LX + 1, y + 3, LX + 3, y + 12, accent);
        Draw.textShadow(Draw.trim(name, LW - 30), LX + 8, y + 4, on ? -1 : 0xFFB4B9CE);
        String cnt = String.valueOf(n);
        Draw.textShadow(cnt, LX + LW - 6 - Draw.width(cnt), y + 4, on ? 0xFFD8DBEA : 0xFF5E6379);
        hits.add(new Hit(LX, y, LW, 15, () -> { cat = id; scroll = 0; }));
    }

    private void bigPreview() {
        final Closet.Emo e = Closet.emote(big);
        if (e == null) { big = ""; return; }
        Draw.fill(0, 0, PW, PH, 0xB0000000);
        hits.add(new Hit(0, 0, PW, PH, () -> big = ""));
        int w = 240, h = 250, x = (PW - w) / 2, y = 28;
        Draw.round(x, y, w, h, 9, 0xFF18181A);
        hits.add(new Hit(x, y, w, h, () -> { }));
        Draw.center(e.name, PW / 2, y + 12, -1);
        double t = (System.currentTimeMillis() - bigSince) / 1000.0;
        if (!Skins.drawSheet("sheet-emo-" + e.id, 4, 3, Skins.emoteFrame(e.anim, t), x + 10, y + 24, w - 20, 190)
            && !Skins.drawThumb("emo-" + e.id, x + 10, y + 24, w - 20, 190)) Icons.dance(PW / 2 - 24, y + 80, 48, Config.color());
        int at = slotOf(e.id);
        if (!e.locked) button(mx, my, x + 14, y + h - 32, 100, 20, at >= 0 ? "QUITAR" : "EQUIPAR", at >= 0 ? 0xFFC0394D : 0xFF2BAA5E, () -> { toggle(e); big = ""; });
        button(mx, my, x + w - 114, y + h - 32, 100, 20, "Cerrar", 0xFF303032, () -> big = "");
    }

    private void toggle(Closet.Emo e) {
        if (e.locked) { say("Exclusivo: reclama un codigo en el launcher."); return; }
        int at = slotOf(e.id);
        if (at >= 0) { Closet.setSlot(at, ""); return; }
        int to = sel;
        if (to < 0) for (int i = 0; i < Closet.MAX; i++) if (Closet.SLOTS8[i].isEmpty()) { to = i; break; }
        if (to < 0) { say("La rueda esta llena: elige un espacio y se reemplaza."); return; }
        Closet.setSlot(to, e.id);
        sel = -1;
        for (int i = 0; i < Closet.MAX; i++) if (Closet.SLOTS8[i].isEmpty()) { sel = i; break; }
    }

    @Override
    protected boolean click(int px, int py, int btn) {
        if (!big.isEmpty()) return super.click(px, py, btn);
        dragging = false; pressMode = 0; pressId = ""; pressSlot = -1;
        int s = slotAt(px, py);
        if (s >= 0) {
            if (btn == 1) { Closet.setSlot(s, ""); return true; }
            if (btn == 0) { pressMode = 2; pressSlot = s; pressId = Closet.SLOTS8[s]; pressX = px; pressY = py; return true; }
        }
        if (px >= GX && px < GX + COLS * (CARD_W + GAP) && py >= TOP && py < BOTTOM) {
            for (int i = 0; i < cardRects.size(); i++) {
                int[] r = cardRects.get(i);
                if (!Draw.in(px, py, r[0], r[1], r[2], r[3])) continue;
                if (btn == 1) { big = cardIds.get(i); bigSince = System.currentTimeMillis(); return true; }
                if (btn == 0) { pressMode = 1; pressId = cardIds.get(i); pressX = px; pressY = py; return true; }
            }
        }
        return super.click(px, py, btn);
    }

    @Override
    protected void bDrag(int mxs, int mys, int btn) {
        if (pressMode == 0 || btn != 0) return;
        int cx = px(mxs), cy = py(mys);
        if (!dragging && Math.hypot(cx - pressX, cy - pressY) > 4 && !pressId.isEmpty()) {
            Closet.Emo e = Closet.emote(pressId);
            if (e != null && !e.locked) dragging = true;
        }
    }

    @Override
    protected void bRelease(int mxs, int mys, int btn) {
        if (pressMode == 0 || btn != 0) return;
        int px = px(mxs), py = py(mys);
        int mode = pressMode, from = pressSlot;
        String id = pressId;
        boolean was = dragging;
        pressMode = 0; dragging = false; pressId = ""; pressSlot = -1;
        if (was) {
            int to = slotAt(px, py);
            if (mode == 1 && to >= 0) { Closet.setSlot(to, id); sel = -1; }
            else if (mode == 2) {
                if (to >= 0 && to != from) { String other = Closet.SLOTS8[to]; Closet.setSlot(to, id); Closet.setSlot(from, other); }
                else if (to < 0) Closet.setSlot(from, "");
            }
            return;
        }
        if (mode == 1) { Closet.Emo e = Closet.emote(id); if (e != null) toggle(e); }
        else if (mode == 2) sel = sel == from ? -1 : from;
    }

    @Override
    protected boolean bKey(char c, int key) {
        if (!big.isEmpty() && key == Keyboard.KEY_ESCAPE) { big = ""; return true; }
        return super.bKey(c, key);
    }
}
