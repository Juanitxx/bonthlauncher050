package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import java.util.List;

/** Emotes: todos tus emotes de una vez; al pasar el mouse el personaje (con tu skin) hace el emote, el clic abre la vista grande. A la derecha, los 8 espacios de la rueda. */
public class EmoteSlotsScreen extends PanelScreen {
    private static final int GX = 8, CARD_W = 92, CARD_H = 124, GAP = 6, COLS = 4, TOP = 40, BOTTOM = PH - 8;
    private int sel = -1;
    private String hoverId = "", big = "";
    private long hoverSince, bigSince;

    public EmoteSlotsScreen(Screen parent) { super("Emotes", "EMOTES", parent); }

    @Override
    public void render(DrawContext c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        Closet.reloadIfChanged();
        if (Closet.EMOTES.isEmpty()) {
            Draw.textShadow(c, "Abre el juego desde Bonth Launcher para ver tus emotes.", 20, 60, 0xFF8A8FA3);
            end(c);
            return;
        }
        String me = Accounts.current();
        List<Closet.Emo> list = Closet.EMOTES;
        int gTop = TOP - 8, rows = (list.size() + COLS - 1) / COLS, content = rows * (CARD_H + GAP);
        scroll = contentClamp(content, BOTTOM - gTop);
        scissor(c, GX, gTop, GX + COLS * (CARD_W + GAP), BOTTOM);
        String nowHover = "";
        for (int i = 0; i < list.size(); i++) {
            Closet.Emo e = list.get(i);
            int cx = GX + (i % COLS) * (CARD_W + GAP), cy = gTop + (i / COLS) * (CARD_H + GAP) - scroll;
            if (cy + CARD_H < gTop || cy > BOTTOM) continue;
            int at = slotOf(e.id());
            boolean hover = big.isEmpty() && Draw.in(mx, my, cx, Math.max(cy, gTop), CARD_W, CARD_H) && my < BOTTOM && my >= gTop;
            if (hover) nowHover = e.id();
            Draw.round(c, cx, cy, CARD_W, CARD_H, 7, at >= 0 ? 0xFF22304A : hover ? 0xFF222637 : 0xFF1A1D2A);
            if (at >= 0) Draw.border(c, cx, cy, CARD_W, CARD_H, Config.color());
            double t = hover && e.id().equals(hoverId) ? (System.currentTimeMillis() - hoverSince) / 1000.0 : 0;
            boolean shown3d = hover ? Skins.drawSheet(c, "sheet-emo-" + e.id(), 4, 3, Skins.emoteFrame(e.anim(), t), cx + 4, cy + 3, CARD_W - 8, 74) : Skins.drawThumb(c, "emo-" + e.id(), cx + 4, cy + 3, CARD_W - 8, 74);
            if (!shown3d && !Skins.drawThumb(c, "emo-" + e.id(), cx + 4, cy + 3, CARD_W - 8, 74) && !Skins.pose(c, me, cx + (CARD_W - 32) / 2, cy + 8, 2, hover ? e.anim() : null, t)) Icons.dance(c, cx + CARD_W / 2 - 12, cy + 24, 24, Config.color());
            if (at >= 0) Draw.textShadow(c, String.valueOf(at + 1), cx + 6, cy + 6, Config.color());
            String nm = client.textRenderer.trimToWidth(Tr.t(e.name()), CARD_W - 8);
            Draw.textShadow(c, nm, cx + (CARD_W - Draw.width(nm)) / 2, cy + 78, -1);
            boolean bh = hover && Draw.in(mx, my, cx + 6, cy + 100, CARD_W - 12, 16);
            Draw.round(c, cx + 6, cy + 100, CARD_W - 12, 16, 5, at >= 0 ? (bh ? 0xFFD04A5E : 0xFFC0394D) : (bh ? 0xFF35BB6C : 0xFF2BAA5E));
            String l = at >= 0 ? "QUITAR" : "EQUIPAR";
            Draw.textShadow(c, l, cx + (CARD_W - Draw.width(l)) / 2, cy + 104, -1);
            final String id = e.id();
            clipHit(cx, cy, CARD_W, CARD_H, gTop, BOTTOM, () -> { big = id; bigSince = System.currentTimeMillis(); });
            clipHit(cx + 6, cy + 100, CARD_W - 12, 16, gTop, BOTTOM, () -> { big = ""; if (at >= 0) Closet.setSlot(at, ""); else place(id); });
        }
        c.disableScissor();
        if (!nowHover.equals(hoverId)) { hoverId = nowHover; hoverSince = System.currentTimeMillis(); }
        scrollBar(c, GX + COLS * (CARD_W + GAP) - 2, gTop, BOTTOM, content);

        // Los 8 espacios de la rueda (2 columnas x 4 filas)
        int rx = 404, rw = 128;
        Draw.round(c, rx, TOP - 8, rw, BOTTOM - TOP + 8, 7, 0xFF14161F);
        Draw.center(c, "TU RUEDA", rx + rw / 2, TOP - 2, Config.color());
        for (int i = 0; i < 8; i++) {
            int sx = rx + 6 + (i % 2) * 59, sy = TOP + 12 + (i / 2) * 52;
            String id = Closet.SLOTS8[i];
            boolean on = i == sel, hv = Draw.in(mx, my, sx, sy, 55, 48);
            Draw.round(c, sx, sy, 55, 48, 6, on ? 0xFF2A3A5C : hv ? 0xFF222637 : 0xFF1A1D2A);
            if (on) Draw.border(c, sx, sy, 55, 48, Config.color());
            Draw.textShadow(c, String.valueOf(i + 1), sx + 4, sy + 4, 0xFF6A6F80);
            if (!id.isEmpty()) {
                String nm = id;
                for (Closet.Emo e : Closet.EMOTES) if (e.id().equals(id)) { nm = e.name(); break; }
                if (!Skins.drawThumb(c, "emo-" + id, sx + 12, sy + 2, 31, 33)) Icons.dance(c, sx + 17, sy + 8, 20, Config.color());
                String t = client.textRenderer.trimToWidth(Tr.t(nm), 51);
                Draw.textShadow(c, t, sx + (55 - Draw.width(t)) / 2, sy + 34, -1);
            } else Draw.center(c, "vacio", sx + 27, sy + 20, 0xFF4A4F60);
            final int si = i;
            hits.add(new Hit(sx, sy, 55, 48, () -> sel = sel == si ? -1 : si));
        }
        Draw.textShadow(c, "Clic derecho en un espacio", rx + 4, BOTTOM - 24, 0xFF6A6F80);
        Draw.textShadow(c, "lo vacia. Tecla B = rueda.", rx + 4, BOTTOM - 13, 0xFF6A6F80);
        if (!big.isEmpty()) bigPreview(c, me);
        end(c);
    }

    /** Vista grande del emote con tu skin, moviendose en bucle. */
    private void bigPreview(DrawContext c, String me) {
        Closet.Emo e = null;
        for (Closet.Emo x : Closet.EMOTES) if (x.id().equals(big)) e = x;
        if (e == null) { big = ""; return; }
        c.fill(0, 0, PW, PH, 0xB0000000);
        hits.add(new Hit(0, 0, PW, PH, () -> big = ""));
        int w = 240, h = 250, x = (PW - w) / 2, y = 28;
        Draw.round(c, x, y, w, h, 9, 0xFF161922);
        hits.add(new Hit(x, y, w, h, () -> { }));
        Draw.center(c, e.name(), PW / 2, y + 12, -1);
        double t = (System.currentTimeMillis() - bigSince) / 1000.0;
        if (!Skins.drawSheet(c, "sheet-emo-" + e.id(), 4, 3, Skins.emoteFrame(e.anim(), t), x + 10, y + 24, w - 20, 190)) {
            if (!Skins.pose(c, me, PW / 2 - 40, y + 34, 5, e.anim(), t)) Icons.dance(c, PW / 2 - 24, y + 80, 48, Config.color());
        }
        final Closet.Emo em = e;
        int at = slotOf(e.id());
        button(c, mx, my, x + 14, y + h - 32, 100, 20, at >= 0 ? "QUITAR" : "EQUIPAR", at >= 0 ? 0xFFC0394D : 0xFF2BAA5E, () -> { if (at >= 0) Closet.setSlot(at, ""); else place(em.id()); big = ""; });
        button(c, mx, my, x + w - 114, y + h - 32, 100, 20, "Cerrar", 0xFF2C3148, () -> big = "");
    }

    private int slotOf(String id) { for (int i = 0; i < 8; i++) if (Closet.SLOTS8[i].equals(id)) return i; return -1; }

    /** Pone el emote en el espacio elegido o, si no hay, en el primero libre. */
    private void place(String id) {
        int to = sel;
        if (to < 0) for (int i = 0; i < 8; i++) if (Closet.SLOTS8[i].isEmpty()) { to = i; break; }
        if (to < 0) { say("La rueda esta llena: elige un espacio y se reemplaza."); return; }
        Closet.setSlot(to, id);
        sel = -1;
        for (int i = 0; i < 8; i++) if (Closet.SLOTS8[i].isEmpty()) { sel = i; break; }
    }

    @Override
    public boolean bClick(double mxs, double mys, int btn) {
        if (btn == 1 && big.isEmpty()) {
            double px = (mxs - ox) / sc, py = (mys - oy) / sc;
            for (int i = 0; i < 8; i++) {
                int sx = 404 + 6 + (i % 2) * 59, sy = TOP + 12 + (i / 2) * 52;
                if (Draw.in(px, py, sx, sy, 55, 48)) { Closet.setSlot(i, ""); return true; }
            }
        }
        return super.bClick(mxs, mys, btn);
    }

    @Override public boolean bKey(int key, int scan, int mods) {
        if (!big.isEmpty() && key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) { big = ""; return true; }
        return false;
    }
}
