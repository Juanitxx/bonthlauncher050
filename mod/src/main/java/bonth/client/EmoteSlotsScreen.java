package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Items;
import java.util.ArrayList;
import java.util.List;

/** Emotes: todos tus emotes de una vez (filtro gratis / de pago) y los 8 espacios de la rueda, donde cada emote va al espacio que elijas. */
public class EmoteSlotsScreen extends PanelScreen {
    private static final int GX = 116, CARD_W = 84, CARD_H = 74, TOP = 40, BOTTOM = PH - 8;
    private int filter = 0, sel = -1; // 0 todos, 1 gratis, 2 de pago

    public EmoteSlotsScreen(Screen parent) { super("Emotes", "EMOTES", parent); }

    private static boolean paid(Closet.Emo e) { return false; } // por ahora todos los emotes de Bonth son gratis

    @Override
    public void render(DrawContext c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        Closet.reloadIfChanged();
        if (Closet.EMOTES.isEmpty()) {
            Draw.textShadow(c, "Abre el juego desde Bonth Launcher para ver tus emotes.", 20, 60, 0xFF8A8FA3);
            end(c);
            return;
        }
        String[] fl = {"TODOS", "GRATIS", "DE PAGO"};
        for (int i = 0; i < fl.length; i++) {
            final int fi = i;
            button(c, mx, my, 8, TOP + i * 20, 100, 17, fl[i], filter == i ? Draw.alpha(Config.color(), 0xE0) : 0xFF2A2E40, () -> { filter = fi; scroll = 0; });
        }
        Draw.textShadow(c, "Elige un espacio de la", 10, TOP + 76, 0xFF8A8FA3);
        Draw.textShadow(c, "derecha y pulsa un emote.", 10, TOP + 88, 0xFF8A8FA3);
        Draw.textShadow(c, "Clic derecho en un espacio", 10, TOP + 104, 0xFF8A8FA3);
        Draw.textShadow(c, "lo vacia. Tecla B = rueda.", 10, TOP + 116, 0xFF8A8FA3);

        List<Closet.Emo> list = new ArrayList<>();
        for (Closet.Emo e : Closet.EMOTES) if (filter == 0 || (filter == 1) != paid(e)) list.add(e);
        int gTop = TOP - 8, cols = 3, rows = (list.size() + cols - 1) / cols, content = rows * (CARD_H + 6);
        scroll = contentClamp(content, BOTTOM - gTop);
        scissor(c, GX, gTop, GX + cols * (CARD_W + 8), BOTTOM);
        for (int i = 0; i < list.size(); i++) {
            Closet.Emo e = list.get(i);
            int cx = GX + (i % cols) * (CARD_W + 8), cy = gTop + (i / cols) * (CARD_H + 6) - scroll;
            if (cy + CARD_H < gTop || cy > BOTTOM) continue;
            int at = slotOf(e.id());
            boolean hover = Draw.in(mx, my, cx, Math.max(cy, gTop), CARD_W, CARD_H) && my < BOTTOM;
            Draw.round(c, cx, cy, CARD_W, CARD_H, 7, at >= 0 ? 0xFF22304A : hover ? 0xFF222637 : 0xFF1A1D2A);
            if (at >= 0) Draw.border(c, cx, cy, CARD_W, CARD_H, Config.color());
            Draw.item(c, Items.NOTE_BLOCK, cx + CARD_W / 2 - 12, cy + 8, 1.5f);
            if (at >= 0) Draw.textShadow(c, String.valueOf(at + 1), cx + 6, cy + 6, Config.color());
            String nm = client.textRenderer.trimToWidth(e.name(), CARD_W - 8);
            Draw.textShadow(c, nm, cx + (CARD_W - Draw.width(nm)) / 2, cy + 38, -1);
            boolean bh = Draw.in(mx, my, cx + 6, cy + 54, CARD_W - 40, 14) && my >= gTop && my < BOTTOM;
            Draw.round(c, cx + 6, cy + 54, CARD_W - 40, 14, 5, at >= 0 ? (bh ? 0xFFD04A5E : 0xFFC0394D) : (bh ? 0xFF35BB6C : 0xFF2BAA5E));
            String l = at >= 0 ? "QUITAR" : "PONER";
            Draw.textShadow(c, l, cx + 6 + (CARD_W - 40 - Draw.width(l)) / 2, cy + 58, -1);
            final String id = e.id();
            clipHit(cx + 6, cy + 54, CARD_W - 40, 14, gTop, BOTTOM, () -> { if (at >= 0) Closet.setSlot(at, ""); else place(id); });
            Look.Emote le = Looks.mine.emote(id);
            if (le != null && client.player != null) {
                boolean ph = Draw.in(mx, my, cx + CARD_W - 32, cy + 54, 26, 14) && my >= gTop && my < BOTTOM;
                Draw.round(c, cx + CARD_W - 32, cy + 54, 26, 14, 5, ph ? 0xFF4B73D4 : 0xFF3B63C4);
                Draw.textShadow(c, "VER", cx + CARD_W - 32 + (26 - Draw.width("VER")) / 2, cy + 58, -1);
                clipHit(cx + CARD_W - 32, cy + 54, 26, 14, gTop, BOTTOM, () -> { Emotes.play(le); client.setScreen(null); });
            }
        }
        c.disableScissor();
        if (list.isEmpty()) Draw.textShadow(c, filter == 2 ? "Todavia no hay emotes de pago." : "Sin emotes.", GX, gTop + 10, 0xFF8A8FA3);
        scrollBar(c, GX + cols * (CARD_W + 8) - 2, gTop, BOTTOM, content);

        // Los 8 espacios de la rueda (2 columnas x 4 filas)
        int rx = 404, rw = 128;
        Draw.round(c, rx, TOP - 8, rw, BOTTOM - TOP + 8, 7, 0xFF14161F);
        Draw.center(c, "TU RUEDA", rx + rw / 2, TOP - 2, Config.color());
        for (int i = 0; i < 8; i++) {
            int sx = rx + 6 + (i % 2) * 59, sy = TOP + 12 + (i / 2) * 52;
            String id = Closet.SLOTS8[i];
            boolean on = i == sel, hover = Draw.in(mx, my, sx, sy, 55, 48);
            Draw.round(c, sx, sy, 55, 48, 6, on ? 0xFF2A3A5C : hover ? 0xFF222637 : 0xFF1A1D2A);
            if (on) Draw.border(c, sx, sy, 55, 48, Config.color());
            Draw.textShadow(c, String.valueOf(i + 1), sx + 4, sy + 4, 0xFF6A6F80);
            if (!id.isEmpty()) {
                String nm = id;
                for (Closet.Emo e : Closet.EMOTES) if (e.id().equals(id)) { nm = e.name(); break; }
                Draw.item(c, Items.NOTE_BLOCK, sx + 19, sy + 8, 1.0f);
                String t = client.textRenderer.trimToWidth(nm, 51);
                Draw.textShadow(c, t, sx + (55 - Draw.width(t)) / 2, sy + 34, -1);
            } else Draw.center(c, "vacio", sx + 27, sy + 20, 0xFF4A4F60);
            final int si = i;
            hits.add(new Hit(sx, sy, 55, 48, () -> sel = sel == si ? -1 : si));
        }
        end(c);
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
    protected boolean rightClick(double px, double py, int btn) { return true; }

    @Override
    public boolean bClick(double mxs, double mys, int btn) {
        if (btn == 1) {
            double px = (mxs - ox) / sc, py = (mys - oy) / sc;
            for (int i = 0; i < 8; i++) {
                int sx = 404 + 6 + (i % 2) * 59, sy = TOP + 12 + (i / 2) * 52;
                if (Draw.in(px, py, sx, sy, 55, 48)) { Closet.setSlot(i, ""); return true; }
            }
        }
        return super.bClick(mxs, mys, btn);
    }
}
