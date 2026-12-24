package bonth.client;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Panel arriba a la derecha: tu perfil, tus amigos, grupos, solicitudes y chat (con un amigo o con un grupo). */
public class SocialScreen extends BScreen {
    private static final int W = 214;
    private final Screen parent;
    private int tab; // 0 amigos, 1 grupos, 2 solicitudes
    private String chat;  // amigo con el que se esta chateando
    private String group; // id del grupo abierto
    private boolean picking; private String pickFor; // elegir amigos: para crear un grupo (pickFor null) o agregar a uno
    private final Set<String> picked = new LinkedHashSet<>();
    private List<Social.Msg> msgs = new ArrayList<>();
    private final StringBuilder input = new StringBuilder();
    private int ticks, scroll;
    private boolean sending;

    public SocialScreen(Screen parent) { super("Amigos"); this.parent = parent; Social.refresh(); }

    @Override public void tick() {
        ticks++;
        if (chat == null && group == null && ticks % 100 == 0) Social.refresh();
        if ((chat != null || group != null) && ticks % 60 == 0) loadChat();
    }

    private void reset() { chat = null; group = null; picking = false; pickFor = null; picked.clear(); input.setLength(0); scroll = 0; }
    private void openChat(String name) { reset(); chat = name; msgs = new ArrayList<>(); loadChat(); }
    private void openGroup(String id) { reset(); group = id; msgs = new ArrayList<>(); loadChat(); }
    private void loadChat() {
        String who = chat, gid = group;
        if (who != null) Social.history(who, m -> { if (who.equals(chat)) msgs = m; });
        else if (gid != null) Social.groupHistory(gid, m -> { if (gid.equals(group)) msgs = m; });
    }
    private Social.Group currentGroup() { for (Social.Group g : Social.groups) if (g.id().equals(group)) return g; return null; }

    private void submit() {
        String s = input.toString().trim();
        if (picking) {
            if (pickFor != null) return;
            if (picked.isEmpty()) { say("Elige al menos un amigo"); return; }
            JsonObject b = new JsonObject(); b.addProperty("name", s);
            com.google.gson.JsonArray a = new com.google.gson.JsonArray(); for (String n : picked) a.add(n); b.add("members", a);
            Social.group("group-create", b, o -> { if (o.has("error")) say(Social.nice(o.get("error").getAsString())); else { say("Grupo creado"); openGroup(o.get("id").getAsString()); } });
            return;
        }
        if (s.isEmpty()) return;
        if (chat != null || group != null) {
            if (sending) return;
            sending = true; input.setLength(0);
            Runnable after = () -> { sending = false; if (!Social.error.isEmpty()) { say(Social.nice(Social.error)); input.append(s); } loadChat(); };
            if (chat != null) Social.send(chat, s, after);
            else { JsonObject b = new JsonObject(); b.addProperty("id", group); b.addProperty("text", s); Social.group("group-send", b, o -> after.run()); }
        } else if (tab == 2) {
            if (!s.matches("[A-Za-z0-9_]{3,16}")) { say("Nombre no valido"); return; }
            input.setLength(0);
            Social.act("request", s, o -> say(o.has("error") ? Social.nice(o.get("error").getAsString()) : o.has("accepted") && o.get("accepted").getAsBoolean() ? "Ahora son amigos" : Tr.t("Solicitud enviada a") + " " + s));
        }
    }

    private static List<String> wrap(String s, int max) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : s.split(" ")) {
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
    protected void bRender(GuiGraphicsExtractor c, int mx, int my, float delta) {
        hits.clear();
        if (client.level == null) Draw.background(c, width, height); else c.fill(0, 0, width, height, 0x55000000);
        int H = Math.min(height - 12, 330), x = width - W - 6, y = 6;
        Draw.round(c, x, y, W, H, 8, 0xEC101012);
        c.fill(x + 8, y + 1, x + W - 8, y + 2, Draw.alpha(Config.color(), 0xFF));
        button(c, mx, my, x + W - 24, y + 6, 18, 16, "X", 0xFF4A2630, this::close);
        int top;
        if (picking) {
            button(c, mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2D2D2F, () -> { String g = pickFor; reset(); if (g != null) openGroup(g); else tab = 1; });
            Draw.textShadow(c, pickFor != null ? "Agregar al grupo" : "Nuevo grupo", x + 32, y + 11, -1);
            top = y + 30;
        } else if (chat == null && group == null) {
            String me = Looks.myName.isEmpty() ? "Tu perfil" : Looks.myName;
            if (!Skins.head(c, me, x + 10, y + 8, 22)) c.fill(x + 10, y + 8, x + 32, y + 30, 0xFF2D2D2F);
            Draw.textShadow(c, me, x + 38, y + 9, -1);
            Draw.textShadow(c, Social.loaded ? Social.online + Tr.t(" amigos en linea") : "Cargando...", x + 38, y + 20, 0xFF9AA0B4);
            button(c, mx, my, x + 8, y + 36, 96, 16, "Cosmeticos", 0xFF2D2D2F, () -> Bonth26.open(client, new CosmeticsScreen(this)));
            button(c, mx, my, x + 110, y + 36, 96, 16, "Emotes", 0xFF2D2D2F, () -> Bonth26.open(client, new EmoteSlotsScreen(this)));
            int n = Social.incoming.size(), gu = 0;
            for (Social.Group g : Social.groups) gu += g.unread();
            int on = Draw.alpha(Config.color(), 0xE0);
            button(c, mx, my, x + 8, y + 58, 64, 16, Tr.t("Amigos") + " " + Social.friends.size(), tab == 0 ? on : 0xFF232325, () -> { tab = 0; scroll = 0; input.setLength(0); });
            button(c, mx, my, x + 75, y + 58, 64, 16, Tr.t("Grupos") + (gu > 0 ? " (" + gu + ")" : ""), tab == 1 ? on : gu > 0 ? 0xFF6A2A32 : 0xFF232325, () -> { tab = 1; scroll = 0; input.setLength(0); });
            button(c, mx, my, x + 142, y + 58, 64, 16, n > 0 ? Tr.t("Solicitudes") + " " + n : "Solicitudes", tab == 2 ? on : n > 0 ? 0xFF6A2A32 : 0xFF232325, () -> { tab = 2; scroll = 0; input.setLength(0); });
            top = y + 80;
        } else if (chat != null) {
            button(c, mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2D2D2F, () -> { reset(); Social.refresh(); });
            if (!Skins.head(c, chat, x + 30, y + 6, 18)) c.fill(x + 30, y + 6, x + 48, y + 24, 0xFF2D2D2F);
            Social.Friend f = Social.friends.stream().filter(z -> z.name().equalsIgnoreCase(chat)).findFirst().orElse(null);
            Draw.textShadow(c, chat, x + 54, y + 6, -1);
            Draw.textShadow(c, f != null && f.online() ? (f.playing() != null ? Tr.t("Jugando") + " " + f.playing() : "En linea") : "Desconectado", x + 54, y + 16, f != null && f.online() ? 0xFF2FD072 : 0xFF8A90A4);
            top = y + 30;
            c.fill(x + 8, top - 2, x + W - 8, top - 1, 0x33FFFFFF);
        } else {
            Social.Group g = currentGroup();
            button(c, mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2D2D2F, () -> { reset(); tab = 1; Social.refresh(); });
            Draw.textShadow(c, Draw.trim(g == null ? "Grupo" : g.name(), W - 120), x + 32, y + 6, -1);
            Draw.textShadow(c, g == null ? "" : g.members().size() + " " + Tr.t("miembros"), x + 32, y + 16, 0xFF8A90A4);
            String gid = group;
            button(c, mx, my, x + W - 82, y + 6, 18, 16, "+", 0xFF2D2D2F, () -> { reset(); picking = true; pickFor = gid; });
            button(c, mx, my, x + W - 60, y + 6, 34, 16, "Salir", 0xFF4A2630, () -> { JsonObject b = new JsonObject(); b.addProperty("id", gid); Social.group("group-leave", b, o -> say("Saliste del grupo")); reset(); tab = 1; });
            top = y + 30;
            c.fill(x + 8, top - 2, x + W - 8, top - 1, 0x33FFFFFF);
        }
        boolean hasInput = chat != null || group != null || (tab == 2 && !picking) || (picking && pickFor == null);
        int bottom = y + H - (hasInput ? 30 : 8);
        c.enableScissor(x + 4, top, x + W - 4, bottom);
        if (picking) pickList(c, mx, my, x, top, bottom);
        else if (chat != null || group != null) chatView(c, x, top, bottom);
        else if (tab == 0) friendList(c, mx, my, x, top, bottom);
        else if (tab == 1) groupList(c, mx, my, x, top, bottom);
        else requests(c, mx, my, x, top, bottom);
        c.disableScissor();
        if (hasInput) {
            int iy = y + H - 24;
            boolean create = picking && pickFor == null;
            Draw.round(c, x + 8, iy, W - 62, 18, 6, 0xFF0B0B0D);
            String ph = create ? Tr.t("Nombre del grupo") : chat != null ? Tr.t("Mensaje para") + " " + chat : group != null ? Tr.t("Mensaje al grupo") : "Nombre de Minecraft";
            String shown = input.length() == 0 ? Tr.t(ph) : Draw.trim(input.toString(), W - 76) + ((ticks / 10) % 2 == 0 ? "_" : "");
            Draw.textShadow(c, shown, x + 13, iy + 5, input.length() == 0 ? 0xFF5E6276 : -1);
            button(c, mx, my, x + W - 50, iy, 42, 18, create ? "Crear" : (chat != null || group != null) ? "Enviar" : "Anadir", Draw.alpha(Config.color(), 0xE0), this::submit);
        }
        String m = !message.isEmpty() && System.currentTimeMillis() < messageUntil ? message : !Social.error.isEmpty() ? Social.nice(Social.error) : "";
        if (!m.isEmpty()) Draw.center(c, Draw.trim(Tr.t(m), W - 12), x + W / 2, y + H + 3, 0xFFFFD166);
    }

    private void friendList(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        List<Social.Friend> fs = Social.friends;
        if (fs.isEmpty()) {
            Draw.logo(c, x + W / 2 - 16, top + 18, 32);
            for (String l : wrap(Tr.t(Social.loaded ? "Aun no tienes amigos. Agregalos en Solicitudes." : "Cargando amigos..."), W - 30)) { Draw.center(c, l, x + W / 2, top + 58, 0xFF8A90A4); top += 11; }
            return;
        }
        int rowH = 26, content = fs.size() * rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
        int ry = top - scroll;
        for (Social.Friend f : fs) {
            if (ry + rowH > top && ry < bottom) {
                boolean hov = Draw.in(mx, my, x + 6, ry, W - 12, rowH - 2) && my >= top && my < bottom;
                Draw.round(c, x + 6, ry, W - 12, rowH - 2, 6, hov ? 0xFF252527 : 0xFF19191B);
                if (!Skins.head(c, f.name(), x + 11, ry + 4, 16)) c.fill(x + 11, ry + 4, x + 27, ry + 20, 0xFF2D2D2F);
                c.fill(x + 23, ry + 16, x + 29, ry + 22, 0xFF101012);
                c.fill(x + 24, ry + 17, x + 28, ry + 21, f.online() ? 0xFF2FD072 : 0xFF565658);
                Draw.textShadow(c, f.name(), x + 33, ry + 4, f.online() ? -1 : 0xFFB0B4C4);
                String sub = f.lastMsg() != null ? (f.lastMine() ? Tr.t("Tu:") + " " : "") + f.lastMsg() : f.online() ? (f.playing() != null ? Tr.t("Jugando") + " " + f.playing() : Tr.t("En linea")) : f.last() > 0 ? Tr.t("Visto") + " " + Social.ago(f.last()) : Tr.t("Desconectado");
                Draw.text(c, Draw.trim(sub, W - 70), x + 33, ry + 14, 0xFF7E8498);
                if (f.unread() > 0) unreadBubble(c, x, ry, f.unread());
                String n = f.name();
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> openChat(n)));
            }
            ry += rowH;
        }
    }

    private void unreadBubble(GuiGraphicsExtractor c, int x, int ry, int unread) {
        String u = unread > 9 ? "9+" : String.valueOf(unread); int bw = Math.max(12, Draw.width(u) + 6);
        Draw.round(c, x + W - 14 - bw, ry + 6, bw, 12, 6, Draw.alpha(Config.color(), 0xFF)); Draw.center(c, u, x + W - 14 - bw / 2, ry + 8, -1);
    }

    private void groupList(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        int ry = top - scroll;
        if (ry + 18 > top) button(c, mx, my, x + 8, ry, W - 16, 18, "+ Nuevo grupo", Draw.alpha(Config.color(), 0xE0), () -> { reset(); tab = 1; picking = true; });
        ry += 24;
        List<Social.Group> gs = Social.groups;
        if (gs.isEmpty()) { for (String l : wrap(Tr.t("Crea un grupo para hablar con varios amigos a la vez."), W - 30)) { Draw.center(c, l, x + W / 2, ry + 10, 0xFF8A90A4); ry += 11; } return; }
        int rowH = 26;
        for (Social.Group g : gs) {
            if (ry + rowH > top && ry < bottom) {
                boolean hov = Draw.in(mx, my, x + 6, ry, W - 12, rowH - 2) && my >= top && my < bottom;
                Draw.round(c, x + 6, ry, W - 12, rowH - 2, 6, hov ? 0xFF252527 : 0xFF19191B);
                Draw.round(c, x + 11, ry + 4, 16, 16, 5, Draw.alpha(Config.color(), 0xC0));
                Draw.center(c, g.name().isEmpty() ? "G" : g.name().substring(0, 1).toUpperCase(), x + 19, ry + 8, -1);
                Draw.textShadow(c, Draw.trim(g.name(), W - 80), x + 33, ry + 4, -1);
                String sub = g.lastMsg() != null ? (g.lastMine() ? Tr.t("Tu:") + " " : g.lastFrom().isEmpty() ? "" : g.lastFrom() + ": ") + g.lastMsg() : g.members().size() + " " + Tr.t("miembros");
                Draw.text(c, Draw.trim(sub, W - 70), x + 33, ry + 14, 0xFF7E8498);
                if (g.unread() > 0) unreadBubble(c, x, ry, g.unread());
                String id = g.id();
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> openGroup(id)));
            }
            ry += rowH;
        }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    /** Elegir amigos (para un grupo nuevo, o para agregarlos al grupo abierto). */
    private void pickList(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        Social.Group g = pickFor == null ? null : Social.groups.stream().filter(z -> z.id().equals(pickFor)).findFirst().orElse(null);
        int ry = top - scroll, rowH = 22;
        Draw.text(c, pickFor == null ? Tr.t("Elige amigos y ponle nombre al grupo") : Tr.t("Clic en un amigo para agregarlo"), x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        for (Social.Friend f : Social.friends) {
            boolean inGroup = g != null && g.members().stream().anyMatch(n -> n.equalsIgnoreCase(f.name()));
            if (inGroup) continue;
            if (ry + rowH > top && ry < bottom) {
                boolean sel = picked.contains(f.name());
                Draw.round(c, x + 6, ry, W - 12, rowH - 2, 6, sel ? 0xFF28282A : 0xFF19191B);
                if (!Skins.head(c, f.name(), x + 11, ry + 3, 14)) c.fill(x + 11, ry + 3, x + 25, ry + 17, 0xFF2D2D2F);
                Draw.textShadow(c, f.name(), x + 31, ry + 6, -1);
                if (pickFor == null) { Draw.round(c, x + W - 26, ry + 4, 12, 12, 3, sel ? Draw.alpha(Config.color(), 0xFF) : 0xFF2D2D2F); if (sel) Draw.center(c, "✓", x + W - 20, ry + 6, -1); }
                String n = f.name(), gid = pickFor;
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> {
                    if (gid == null) { if (!picked.remove(n)) picked.add(n); }
                    else { JsonObject b = new JsonObject(); b.addProperty("id", gid); b.addProperty("name", n); Social.group("group-add", b, o -> say(o.has("error") ? Social.nice(o.get("error").getAsString()) : Tr.t("Agregado:") + " " + n)); }
                }));
            }
            ry += rowH;
        }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void requests(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        int ry = top - scroll;
        Draw.textShadow(c, Tr.t("RECIBIDAS") + " (" + Social.incoming.size() + ")", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        if (Social.incoming.isEmpty()) { Draw.text(c, "No tienes solicitudes nuevas.", x + 12, ry + 2, 0xFF5E6276); ry += 14; }
        for (String n : Social.incoming) {
            Draw.round(c, x + 6, ry, W - 12, 22, 6, 0xFF19191B);
            if (!Skins.head(c, n, x + 11, ry + 3, 16)) c.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2D2D2F);
            Draw.textShadow(c, Draw.trim(n, W - 110), x + 33, ry + 7, -1);
            if (ry >= top && ry + 22 <= bottom) {
                button(c, mx, my, x + W - 70, ry + 3, 30, 16, "Si", 0xFF1F6B3E, () -> Social.act("accept", n, o -> say(Tr.t("Ahora son amigos") + ": " + n)));
                button(c, mx, my, x + W - 36, ry + 3, 26, 16, "No", 0xFF4A2630, () -> Social.act("decline", n, null));
            }
            ry += 26;
        }
        ry += 4;
        Draw.textShadow(c, Tr.t("ENVIADAS") + " (" + Social.outgoing.size() + ")", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        if (Social.outgoing.isEmpty()) { Draw.text(c, "No has enviado solicitudes.", x + 12, ry + 2, 0xFF5E6276); ry += 14; }
        for (String n : Social.outgoing) {
            Draw.round(c, x + 6, ry, W - 12, 22, 6, 0xFF19191B);
            if (!Skins.head(c, n, x + 11, ry + 3, 16)) c.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2D2D2F);
            Draw.textShadow(c, Draw.trim(n, W - 110), x + 33, ry + 7, 0xFFB0B4C4);
            if (ry >= top && ry + 22 <= bottom) button(c, mx, my, x + W - 66, ry + 3, 56, 16, "Cancelar", 0xFF2D2D2F, () -> Social.act("cancel", n, null));
            ry += 26;
        }
        ry += 4;
        for (String l : wrap(Tr.t("Escribe abajo el nombre de un jugador que use Bonth Client para enviarle solicitud."), W - 24)) { Draw.text(c, l, x + 12, ry, 0xFF5E6276); ry += 10; }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void chatView(GuiGraphicsExtractor c, int x, int top, int bottom) {
        int max = W - 60;
        int yy = bottom - 4 + scroll;
        if (msgs.isEmpty()) { Draw.center(c, chat != null ? Tr.t("Saluda a") + " " + chat + "!" : Tr.t("Saluda al grupo!"), x + W / 2, top + 20, 0xFF8A90A4); return; }
        for (int i = msgs.size() - 1; i >= 0; i--) {
            Social.Msg m = msgs.get(i);
            if (m.system()) {
                yy -= 12;
                if (yy < top - 12) break;
                if (yy < bottom) Draw.center(c, Draw.trim(m.text(), W - 20), x + W / 2, yy + 2, 0xFF6A6F85);
                yy -= 2;
                continue;
            }
            List<String> lines = wrap(m.text(), max);
            boolean showFrom = group != null && !m.mine() && !m.from().isEmpty();
            int bw = showFrom ? Draw.width(m.from()) : 0; for (String l : lines) bw = Math.max(bw, Draw.width(l));
            int bh = lines.size() * 10 + 6 + (showFrom ? 10 : 0); bw += 10;
            yy -= bh;
            if (yy + bh < top) break;
            int bx = m.mine() ? x + W - 10 - bw : x + 10;
            if (yy < bottom) {
                Draw.round(c, bx, yy, bw, bh, 5, m.mine() ? Draw.alpha(Config.color(), 0xD8) : 0xFF252527);
                int ly = yy + 4;
                if (showFrom) { Draw.text(c, m.from(), bx + 5, ly, 0xFF8EC5FF); ly += 10; }
                for (String l : lines) { Draw.text(c, l, bx + 5, ly, -1); ly += 10; }
            }
            yy -= 4;
        }
    }

    @Override public boolean bScroll(double mx, double my, double h, double v) { scroll = Math.max(0, scroll + (int) ((chat != null || group != null) ? v * 14 : -v * 14)); return true; }

    public boolean bChar(char chr, int mods) {
        boolean create = picking && pickFor == null;
        if (chat == null && group == null && tab != 2 && !create) return false;
        if (picking && !create) return false;
        int lim = chat != null || group != null ? 200 : create ? 32 : 16;
        if (input.length() < lim && chr >= 32 && chr != 127 && (chat != null || group != null || create || Character.isLetterOrDigit(chr) || chr == '_')) { input.append(chr); return true; }
        return false;
    }

    public boolean bKey(int key, int scan, int mods) {
        if (key == InputConstants.KEY_BACKSPACE && input.length() > 0) { input.deleteCharAt(input.length() - 1); return true; }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) { submit(); return true; }
        if (key == InputConstants.KEY_ESCAPE && (chat != null || group != null || picking)) { reset(); return true; }
        return false;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void close() { Bonth26.open(client, parent); }
}
