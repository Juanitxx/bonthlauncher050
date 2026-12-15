package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Panel arriba a la derecha: tu perfil, tus amigos, grupos, solicitudes y chat (con un amigo o con un grupo). */
public class SocialScreen extends BScreen {
    private static final int W = 214;
    private final GuiScreen parent;
    private int tab, ticks, scroll; // tab: 0 amigos, 1 grupos, 2 solicitudes
    private String chat, group, pickFor;
    private boolean picking, sending;
    private final Set<String> picked = new LinkedHashSet<String>();
    private List<Social.Msg> msgs = new ArrayList<Social.Msg>();
    private final StringBuilder input = new StringBuilder();

    public SocialScreen(GuiScreen parent) { this.parent = parent; Social.refresh(); }

    @Override
    public void updateScreen() {
        ticks++;
        if (chat == null && group == null && ticks % 100 == 0) Social.refresh();
        if ((chat != null || group != null) && ticks % 60 == 0) loadChat();
    }

    private void reset() { chat = null; group = null; picking = false; pickFor = null; picked.clear(); input.setLength(0); scroll = 0; }
    private void openChat(String name) { reset(); chat = name; msgs = new ArrayList<Social.Msg>(); loadChat(); }
    private void openGroup(String id) { reset(); group = id; msgs = new ArrayList<Social.Msg>(); loadChat(); }
    private void loadChat() {
        final String who = chat, gid = group;
        Consumer<List<Social.Msg>> set = new Consumer<List<Social.Msg>>() { public void accept(List<Social.Msg> m) { if ((who != null && who.equals(chat)) || (gid != null && gid.equals(group))) msgs = m; } };
        if (who != null) Social.history(who, set); else if (gid != null) Social.groupHistory(gid, set);
    }
    private Social.Group findGroup(String id) { for (Social.Group g : Social.groups) if (g.id.equals(id)) return g; return null; }
    private Social.Friend friend(String name) { for (Social.Friend f : Social.friends) if (f.name.equalsIgnoreCase(name)) return f; return null; }
    private Consumer<JsonObject> sayResult(final String ok) { return new Consumer<JsonObject>() { public void accept(JsonObject o) { say(o.has("error") ? Social.nice(o.get("error").getAsString()) : ok); } }; }

    private void submit() {
        final String s = input.toString().trim();
        if (picking) {
            if (pickFor != null) return;
            if (picked.isEmpty()) { say("Elige al menos un amigo"); return; }
            JsonObject b = new JsonObject(); b.addProperty("name", s);
            JsonArray a = new JsonArray(); for (String n : picked) a.add(new com.google.gson.JsonPrimitive(n)); b.add("members", a);
            Social.group("group-create", b, new Consumer<JsonObject>() { public void accept(JsonObject o) { if (o.has("error")) say(Social.nice(o.get("error").getAsString())); else { say("Grupo creado"); openGroup(o.get("id").getAsString()); } } });
            return;
        }
        if (s.isEmpty()) return;
        if (chat != null || group != null) {
            if (sending) return;
            sending = true; input.setLength(0);
            final Runnable after = new Runnable() { public void run() { sending = false; if (!Social.error.isEmpty()) { say(Social.nice(Social.error)); input.append(s); } loadChat(); } };
            if (chat != null) Social.send(chat, s, after);
            else { JsonObject b = new JsonObject(); b.addProperty("id", group); b.addProperty("text", s); Social.group("group-send", b, new Consumer<JsonObject>() { public void accept(JsonObject o) { after.run(); } }); }
        } else if (tab == 2) {
            if (!s.matches("[A-Za-z0-9_]{3,16}")) { say("Nombre no valido"); return; }
            input.setLength(0);
            Social.act("request", s, new Consumer<JsonObject>() { public void accept(JsonObject o) {
                say(o.has("error") ? Social.nice(o.get("error").getAsString()) : o.has("accepted") && o.get("accepted").getAsBoolean() ? "Ahora son amigos" : Tr.t("Solicitud enviada a") + " " + s);
            } });
        }
    }

    private static List<String> wrap(String s, int max) {
        List<String> out = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        for (String w : Tr.t(s).split(" ")) {
            while (Draw.width(w) > max && w.length() > 1) {
                int n = w.length(); while (n > 1 && Draw.width(w.substring(0, n)) > max) n--;
                if (line.length() > 0) { out.add(line.toString()); line.setLength(0); }
                out.add(w.substring(0, n)); w = w.substring(n);
            }
            String t = line.length() == 0 ? w : line + " " + w;
            if (Draw.width(t) > max && line.length() > 0) { out.add(line.toString()); line.setLength(0); line.append(w); }
            else { line.setLength(0); line.append(t); }
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        hits.clear();
        if (mc.theWorld == null) Draw.background(width, height); else Draw.fill(0, 0, width, height, 0x55000000);
        int H = Math.min(height - 12, 330), x = width - W - 6, y = 6;
        Draw.round(x, y, W, H, 8, 0xEC101016);
        Draw.fill(x + 8, y + 1, x + W - 8, y + 2, Config.color());
        button(mx, my, x + W - 24, y + 6, 18, 16, "X", 0xFF4A2630, () -> mc.displayGuiScreen(parent));
        int top;
        final String gid = group;
        if (picking) {
            button(mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2A2E40, () -> { String g = pickFor; reset(); if (g != null) openGroup(g); else tab = 1; });
            Draw.textShadow(pickFor != null ? "Agregar al grupo" : "Nuevo grupo", x + 32, y + 11, -1);
            top = y + 30;
        } else if (chat == null && group == null) {
            String me = Looks.myName.isEmpty() ? Accounts.current() : Looks.myName;
            if (!Skins.head(me, x + 10, y + 8, 22)) Draw.fill(x + 10, y + 8, x + 32, y + 30, 0xFF2A2E40);
            Draw.textShadow(me, x + 38, y + 9, -1);
            Draw.textShadow(Social.loaded ? Social.online + Tr.t(" amigos en linea") : Tr.t("Cargando..."), x + 38, y + 20, 0xFF9AA0B4);
            button(mx, my, x + 8, y + 36, 96, 16, "Cosmeticos", 0xFF2A2E40, () -> mc.displayGuiScreen(new CosmeticsScreen(this)));
            button(mx, my, x + 110, y + 36, 96, 16, "Emotes", 0xFF2A2E40, () -> mc.displayGuiScreen(new EmoteSlotsScreen(this)));
            int n = Social.incoming.size(), gu = 0;
            for (Social.Group g : Social.groups) gu += g.unread;
            int on = Draw.alpha(Config.color(), 0xE0);
            button(mx, my, x + 8, y + 58, 64, 16, Tr.t("Amigos") + " " + Social.friends.size(), tab == 0 ? on : 0xFF22252F, () -> { tab = 0; scroll = 0; input.setLength(0); });
            button(mx, my, x + 75, y + 58, 64, 16, Tr.t("Grupos") + (gu > 0 ? " (" + gu + ")" : ""), tab == 1 ? on : gu > 0 ? 0xFF6A2A32 : 0xFF22252F, () -> { tab = 1; scroll = 0; input.setLength(0); });
            button(mx, my, x + 142, y + 58, 64, 16, n > 0 ? Tr.t("Solicitudes") + " " + n : "Solicitudes", tab == 2 ? on : n > 0 ? 0xFF6A2A32 : 0xFF22252F, () -> { tab = 2; scroll = 0; input.setLength(0); });
            top = y + 80;
        } else if (chat != null) {
            button(mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2A2E40, () -> { reset(); Social.refresh(); });
            if (!Skins.head(chat, x + 30, y + 6, 18)) Draw.fill(x + 30, y + 6, x + 48, y + 24, 0xFF2A2E40);
            Social.Friend f = friend(chat);
            Draw.textShadow(chat, x + 54, y + 6, -1);
            Draw.textShadow(f != null && f.online ? (f.playing != null ? Tr.t("Jugando") + " " + f.playing : Tr.t("En linea")) : Tr.t("Desconectado"), x + 54, y + 16, f != null && f.online ? 0xFF2FD072 : 0xFF8A90A4);
            top = y + 30;
            Draw.fill(x + 8, top - 2, x + W - 8, top - 1, 0x33FFFFFF);
        } else {
            Social.Group g = findGroup(group);
            button(mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2A2E40, () -> { reset(); tab = 1; Social.refresh(); });
            Draw.textShadow(Draw.trim(g == null ? "Grupo" : g.name, W - 120), x + 32, y + 6, -1);
            Draw.textShadow(g == null ? "" : g.members.size() + " " + Tr.t("miembros"), x + 32, y + 16, 0xFF8A90A4);
            button(mx, my, x + W - 82, y + 6, 18, 16, "+", 0xFF2A2E40, () -> { reset(); picking = true; pickFor = gid; });
            button(mx, my, x + W - 60, y + 6, 34, 16, "Salir", 0xFF4A2630, () -> { JsonObject b = new JsonObject(); b.addProperty("id", gid); Social.group("group-leave", b, sayResult("Saliste del grupo")); reset(); tab = 1; });
            top = y + 30;
            Draw.fill(x + 8, top - 2, x + W - 8, top - 1, 0x33FFFFFF);
        }
        boolean create = picking && pickFor == null;
        boolean hasInput = chat != null || group != null || (tab == 2 && !picking) || create;
        int bottom = y + H - (hasInput ? 30 : 8);
        Draw.scissor(x + 4, top, x + W - 4, bottom);
        if (picking) pickList(mx, my, x, top, bottom);
        else if (chat != null || group != null) chatView(x, top, bottom);
        else if (tab == 0) friendList(mx, my, x, top, bottom);
        else if (tab == 1) groupList(mx, my, x, top, bottom);
        else requests(mx, my, x, top, bottom);
        Draw.noScissor();
        if (hasInput) {
            int iy = y + H - 24;
            Draw.round(x + 8, iy, W - 62, 18, 6, 0xFF0B0B10);
            String ph = create ? Tr.t("Nombre del grupo") : chat != null ? Tr.t("Mensaje para") + " " + chat : group != null ? Tr.t("Mensaje al grupo") : Tr.t("Nombre de Minecraft");
            String shown = input.length() == 0 ? ph : Draw.trim(input.toString(), W - 76) + ((ticks / 10) % 2 == 0 ? "_" : "");
            Draw.textShadow(shown, x + 13, iy + 5, input.length() == 0 ? 0xFF5E6276 : -1);
            button(mx, my, x + W - 50, iy, 42, 18, create ? "Crear" : (chat != null || group != null) ? "Enviar" : "Anadir", Draw.alpha(Config.color(), 0xE0), () -> submit());
        }
        String m = !message.isEmpty() && System.currentTimeMillis() < messageUntil ? message : !Social.error.isEmpty() ? Social.nice(Social.error) : "";
        if (!m.isEmpty()) Draw.center(Draw.trim(m, W - 12), x + W / 2, y + H + 3, 0xFFFFD166);
    }

    private void unread(int x, int ry, int n) {
        String u = n > 9 ? "9+" : String.valueOf(n); int bw = Math.max(12, Draw.width(u) + 6);
        Draw.round(x + W - 14 - bw, ry + 6, bw, 12, 6, Config.color()); Draw.center(u, x + W - 14 - bw / 2, ry + 8, -1);
    }

    private void friendList(int mx, int my, int x, int top, int bottom) {
        List<Social.Friend> fs = Social.friends;
        if (fs.isEmpty()) {
            Draw.logo(x + W / 2 - 16, top + 18, 32);
            for (String l : wrap(Social.loaded ? "Aun no tienes amigos. Agregalos en Solicitudes." : "Cargando amigos...", W - 30)) { Draw.center(l, x + W / 2, top + 58, 0xFF8A90A4); top += 11; }
            return;
        }
        int rowH = 26, content = fs.size() * rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
        int ry = top - scroll;
        for (Social.Friend f : fs) {
            if (ry + rowH > top && ry < bottom) {
                boolean hov = Draw.in(mx, my, x + 6, ry, W - 12, rowH - 2) && my >= top && my < bottom;
                Draw.round(x + 6, ry, W - 12, rowH - 2, 6, hov ? 0xFF22263A : 0xFF171A24);
                if (!Skins.head(f.name, x + 11, ry + 4, 16)) Draw.fill(x + 11, ry + 4, x + 27, ry + 20, 0xFF2A2E40);
                Draw.fill(x + 23, ry + 16, x + 29, ry + 22, 0xFF101016);
                Draw.fill(x + 24, ry + 17, x + 28, ry + 21, f.online ? 0xFF2FD072 : 0xFF555B6C);
                Draw.textShadow(f.name, x + 33, ry + 4, f.online ? -1 : 0xFFB0B4C4);
                String sub = f.lastMsg != null ? (f.lastMine ? Tr.t("Tu:") + " " : "") + f.lastMsg : f.online ? (f.playing != null ? Tr.t("Jugando") + " " + f.playing : Tr.t("En linea")) : f.last > 0 ? Tr.t("Visto") + " " + Social.ago(f.last) : Tr.t("Desconectado");
                Draw.text(Draw.trim(sub, W - 70), x + 33, ry + 14, 0xFF7E8498);
                if (f.unread > 0) unread(x, ry, f.unread);
                final String n = f.name;
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> openChat(n)));
            }
            ry += rowH;
        }
    }

    private void groupList(int mx, int my, int x, int top, int bottom) {
        int ry = top - scroll;
        if (ry + 18 > top) button(mx, my, x + 8, ry, W - 16, 18, "+ Nuevo grupo", Draw.alpha(Config.color(), 0xE0), () -> { reset(); tab = 1; picking = true; });
        ry += 24;
        List<Social.Group> gs = Social.groups;
        if (gs.isEmpty()) { for (String l : wrap("Crea un grupo para hablar con varios amigos a la vez.", W - 30)) { Draw.center(l, x + W / 2, ry + 10, 0xFF8A90A4); ry += 11; } return; }
        int rowH = 26;
        for (Social.Group g : gs) {
            if (ry + rowH > top && ry < bottom) {
                boolean hov = Draw.in(mx, my, x + 6, ry, W - 12, rowH - 2) && my >= top && my < bottom;
                Draw.round(x + 6, ry, W - 12, rowH - 2, 6, hov ? 0xFF22263A : 0xFF171A24);
                Draw.round(x + 11, ry + 4, 16, 16, 5, Draw.alpha(Config.color(), 0xC0));
                Draw.center(g.name.isEmpty() ? "G" : g.name.substring(0, 1).toUpperCase(), x + 19, ry + 8, -1);
                Draw.textShadow(Draw.trim(g.name, W - 80), x + 33, ry + 4, -1);
                String sub = g.lastMsg != null ? (g.lastMine ? Tr.t("Tu:") + " " : g.lastFrom.isEmpty() ? "" : g.lastFrom + ": ") + g.lastMsg : g.members.size() + " " + Tr.t("miembros");
                Draw.text(Draw.trim(sub, W - 70), x + 33, ry + 14, 0xFF7E8498);
                if (g.unread > 0) unread(x, ry, g.unread);
                final String id = g.id;
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> openGroup(id)));
            }
            ry += rowH;
        }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void pickList(int mx, int my, int x, int top, int bottom) {
        Social.Group g = pickFor == null ? null : findGroup(pickFor);
        int ry = top - scroll, rowH = 22;
        Draw.text(pickFor == null ? "Elige amigos y ponle nombre al grupo" : "Clic en un amigo para agregarlo", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        for (Social.Friend f : Social.friends) {
            boolean inGroup = false;
            if (g != null) for (String n : g.members) if (n.equalsIgnoreCase(f.name)) inGroup = true;
            if (inGroup) continue;
            if (ry + rowH > top && ry < bottom) {
                boolean sel = picked.contains(f.name);
                Draw.round(x + 6, ry, W - 12, rowH - 2, 6, sel ? 0xFF1F2B44 : 0xFF171A24);
                if (!Skins.head(f.name, x + 11, ry + 3, 14)) Draw.fill(x + 11, ry + 3, x + 25, ry + 17, 0xFF2A2E40);
                Draw.textShadow(f.name, x + 31, ry + 6, -1);
                if (pickFor == null) { Draw.round(x + W - 26, ry + 4, 12, 12, 3, sel ? Config.color() : 0xFF2A2E40); if (sel) Draw.center("x", x + W - 20, ry + 6, -1); }
                final String n = f.name, gp = pickFor;
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> {
                    if (gp == null) { if (!picked.remove(n)) picked.add(n); }
                    else { JsonObject b = new JsonObject(); b.addProperty("id", gp); b.addProperty("name", n); Social.group("group-add", b, sayResult(Tr.t("Agregado:") + " " + n)); }
                }));
            }
            ry += rowH;
        }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void requests(int mx, int my, int x, int top, int bottom) {
        int ry = top - scroll;
        Draw.textShadow(Tr.t("RECIBIDAS") + " (" + Social.incoming.size() + ")", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        if (Social.incoming.isEmpty()) { Draw.text("No tienes solicitudes nuevas.", x + 12, ry + 2, 0xFF5E6276); ry += 14; }
        for (final String n : Social.incoming) {
            Draw.round(x + 6, ry, W - 12, 22, 6, 0xFF171A24);
            if (!Skins.head(n, x + 11, ry + 3, 16)) Draw.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2A2E40);
            Draw.textShadow(Draw.trim(n, W - 110), x + 33, ry + 7, -1);
            if (ry >= top && ry + 22 <= bottom) {
                button(mx, my, x + W - 70, ry + 3, 30, 16, "Si", 0xFF1F6B3E, () -> Social.act("accept", n, sayResult(Tr.t("Ahora son amigos") + ": " + n)));
                button(mx, my, x + W - 36, ry + 3, 26, 16, "No", 0xFF4A2630, () -> Social.act("decline", n, null));
            }
            ry += 26;
        }
        ry += 4;
        Draw.textShadow(Tr.t("ENVIADAS") + " (" + Social.outgoing.size() + ")", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        if (Social.outgoing.isEmpty()) { Draw.text("No has enviado solicitudes.", x + 12, ry + 2, 0xFF5E6276); ry += 14; }
        for (final String n : Social.outgoing) {
            Draw.round(x + 6, ry, W - 12, 22, 6, 0xFF171A24);
            if (!Skins.head(n, x + 11, ry + 3, 16)) Draw.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2A2E40);
            Draw.textShadow(Draw.trim(n, W - 110), x + 33, ry + 7, 0xFFB0B4C4);
            if (ry >= top && ry + 22 <= bottom) button(mx, my, x + W - 66, ry + 3, 56, 16, "Cancelar", 0xFF2A2E40, () -> Social.act("cancel", n, null));
            ry += 26;
        }
        ry += 4;
        for (String l : wrap("Escribe abajo el nombre de un jugador que use Bonth Client para enviarle solicitud.", W - 24)) { Draw.text(l, x + 12, ry, 0xFF5E6276); ry += 10; }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void chatView(int x, int top, int bottom) {
        int max = W - 60, yy = bottom - 4 + scroll;
        if (msgs.isEmpty()) { Draw.center(chat != null ? Tr.t("Saluda a") + " " + chat + "!" : Tr.t("Saluda al grupo!"), x + W / 2, top + 20, 0xFF8A90A4); return; }
        for (int i = msgs.size() - 1; i >= 0; i--) {
            Social.Msg m = msgs.get(i);
            if (m.system) {
                yy -= 12;
                if (yy < top - 12) break;
                if (yy < bottom) Draw.center(Draw.trim(m.text, W - 20), x + W / 2, yy + 2, 0xFF6A6F85);
                yy -= 2;
                continue;
            }
            List<String> lines = wrap(m.text == null ? "" : m.text, max);
            boolean showFrom = group != null && !m.mine && !m.from.isEmpty();
            int bw = showFrom ? Draw.width(m.from) : 0; for (String l : lines) bw = Math.max(bw, Draw.width(l));
            int bh = lines.size() * 10 + 6 + (showFrom ? 10 : 0); bw += 10;
            yy -= bh;
            if (yy + bh < top) break;
            int bx = m.mine ? x + W - 10 - bw : x + 10;
            if (yy < bottom) {
                Draw.round(bx, yy, bw, bh, 5, m.mine ? Draw.alpha(Config.color(), 0xD8) : 0xFF22263A);
                int ly = yy + 4;
                if (showFrom) { Draw.font().drawString(m.from, bx + 5, ly, 0xFF8EC5FF); ly += 10; }
                for (String l : lines) { Draw.font().drawString(l, bx + 5, ly, -1); ly += 10; }
            }
            yy -= 4;
        }
    }

    @Override protected void bScroll(int mx, int my, int dir) { scroll = Math.max(0, scroll + ((chat != null || group != null) ? dir * 14 : -dir * 14)); }

    @Override
    protected boolean bKey(char chr, int key) {
        boolean create = picking && pickFor == null;
        if (key == Keyboard.KEY_BACK) { if (input.length() > 0) input.deleteCharAt(input.length() - 1); return true; }
        if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_NUMPADENTER) { submit(); return true; }
        if (key == Keyboard.KEY_ESCAPE) { if (chat != null || group != null || picking) reset(); else mc.displayGuiScreen(parent); return true; }
        if (chat == null && group == null && tab != 2 && !create) return false;
        if (picking && !create) return false;
        int lim = chat != null || group != null ? 200 : create ? 32 : 16;
        if (input.length() < lim && chr >= 32 && chr != 127 && (chat != null || group != null || create || Character.isLetterOrDigit(chr) || chr == '_')) input.append(chr);
        return true;
    }
}
