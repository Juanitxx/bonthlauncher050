package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;

/** Panel arriba a la derecha (desde el menu de Shift derecho): tu perfil, tus amigos, solicitudes y chat con amigos. */
public class SocialScreen extends BScreen {
    private static final int W = 214;
    private final Screen parent;
    private int tab; // 0 amigos, 1 solicitudes
    private String chat; // amigo con el que se esta chateando
    private List<Social.Msg> msgs = new ArrayList<>();
    private final StringBuilder input = new StringBuilder();
    private int ticks, scroll;
    private boolean sending;

    public SocialScreen(Screen parent) { super("Amigos"); this.parent = parent; Social.refresh(); }

    @Override public void tick() {
        ticks++;
        if (chat == null && ticks % 100 == 0) Social.refresh();
        if (chat != null && ticks % 60 == 0) loadChat();
    }

    private void openChat(String name) { chat = name; msgs = new ArrayList<>(); input.setLength(0); scroll = 0; loadChat(); }
    private void loadChat() { String who = chat; if (who != null) Social.history(who, m -> { if (who.equals(chat)) msgs = m; }); }

    private void submit() {
        String s = input.toString().trim();
        if (s.isEmpty()) return;
        if (chat != null) {
            if (sending) return;
            sending = true; input.setLength(0);
            String who = chat;
            Social.send(who, s, () -> { sending = false; if (!Social.error.isEmpty()) { say(Social.nice(Social.error)); input.append(s); } loadChat(); });
        } else if (tab == 1) {
            if (!s.matches("[A-Za-z0-9_]{3,16}")) { say("Nombre no valido"); return; }
            input.setLength(0);
            Social.act("request", s, o -> say(o.has("error") ? Social.nice(o.get("error").getAsString()) : o.has("accepted") && o.get("accepted").getAsBoolean() ? "Ahora son amigos" : Tr.t("Solicitud enviada a") + " " + s));
        }
    }

    private static List<String> wrap(String s, int max) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : s.split(" ")) {
            while (Draw.width(w) > max && w.length() > 1) { // palabra muy larga: se parte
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
        Draw.round(c, x, y, W, H, 8, 0xEC101016);
        c.fill(x + 8, y + 1, x + W - 8, y + 2, Draw.alpha(Config.color(), 0xFF));
        button(c, mx, my, x + W - 24, y + 6, 18, 16, "X", 0xFF4A2630, this::close);
        int top;
        if (chat == null) {
            // ---- perfil ----
            String me = Looks.myName.isEmpty() ? "Tu perfil" : Looks.myName;
            if (!Skins.head(c, me, x + 10, y + 8, 22)) c.fill(x + 10, y + 8, x + 32, y + 30, 0xFF2A2E40);
            Draw.textShadow(c, me, x + 38, y + 9, -1);
            Draw.textShadow(c, Social.loaded ? Social.online + Tr.t(" amigos en linea") : "Cargando...", x + 38, y + 20, 0xFF9AA0B4);
            button(c, mx, my, x + 8, y + 36, 96, 16, "Cosmeticos", 0xFF2A2E40, () -> Bonth26.open(client, new CosmeticsScreen(this)));
            button(c, mx, my, x + 110, y + 36, 96, 16, "Emotes", 0xFF2A2E40, () -> Bonth26.open(client, new EmoteSlotsScreen(this)));
            // ---- pestanas ----
            int n = Social.incoming.size();
            button(c, mx, my, x + 8, y + 58, 96, 16, Tr.t("Amigos") + " (" + Social.friends.size() + ")", tab == 0 ? Draw.alpha(Config.color(), 0xE0) : 0xFF22252F, () -> { tab = 0; scroll = 0; input.setLength(0); });
            button(c, mx, my, x + 110, y + 58, 96, 16, n > 0 ? Tr.t("Solicitudes") + " (" + n + ")" : "Solicitudes", tab == 1 ? Draw.alpha(Config.color(), 0xE0) : n > 0 ? 0xFF6A2A32 : 0xFF22252F, () -> { tab = 1; scroll = 0; input.setLength(0); });
            top = y + 80;
        } else {
            button(c, mx, my, x + 8, y + 7, 18, 16, "<", 0xFF2A2E40, () -> { chat = null; input.setLength(0); Social.refresh(); });
            if (!Skins.head(c, chat, x + 30, y + 6, 18)) c.fill(x + 30, y + 6, x + 48, y + 24, 0xFF2A2E40);
            Social.Friend f = Social.friends.stream().filter(z -> z.name().equalsIgnoreCase(chat)).findFirst().orElse(null);
            Draw.textShadow(c, chat, x + 54, y + 6, -1);
            Draw.textShadow(c, f != null && f.online() ? (f.playing() != null ? Tr.t("Jugando") + " " + f.playing() : "En linea") : "Desconectado", x + 54, y + 16, f != null && f.online() ? 0xFF2FD072 : 0xFF8A90A4);
            top = y + 30;
            c.fill(x + 8, top - 2, x + W - 8, top - 1, 0x33FFFFFF);
        }
        boolean hasInput = chat != null || tab == 1;
        int bottom = y + H - (hasInput ? 30 : 8);
        c.enableScissor(x + 4, top, x + W - 4, bottom);
        if (chat != null) chatView(c, x, top, bottom);
        else if (tab == 0) friendList(c, mx, my, x, top, bottom);
        else requests(c, mx, my, x, top, bottom);
        c.disableScissor();
        if (hasInput) {
            int iy = y + H - 24;
            Draw.round(c, x + 8, iy, W - 62, 18, 6, 0xFF0B0B10);
            String ph = chat != null ? Tr.t("Mensaje para") + " " + chat : "Nombre de Minecraft";
            String shown = input.length() == 0 ? ph : Draw.trim(input.toString(), W - 76) + ((ticks / 10) % 2 == 0 ? "_" : "");
            Draw.textShadow(c, shown, x + 13, iy + 5, input.length() == 0 ? 0xFF5E6276 : -1);
            button(c, mx, my, x + W - 50, iy, 42, 18, chat != null ? "Enviar" : "Anadir", Draw.alpha(Config.color(), 0xE0), this::submit);
        }
        String m = !message.isEmpty() && System.currentTimeMillis() < messageUntil ? message : !Social.error.isEmpty() ? Social.nice(Social.error) : "";
        if (!m.isEmpty()) Draw.center(c, Draw.trim(m, W - 12), x + W / 2, y + H + 3, 0xFFFFD166);
    }

    private void friendList(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        List<Social.Friend> fs = Social.friends;
        if (fs.isEmpty()) {
            Draw.logo(c, x + W / 2 - 16, top + 18, 32);
            for (String l : wrap(Social.loaded ? "Aun no tienes amigos. Agregalos en Solicitudes." : "Cargando amigos...", W - 30)) { Draw.center(c, l, x + W / 2, top + 58, 0xFF8A90A4); top += 11; }
            return;
        }
        int rowH = 26, content = fs.size() * rowH;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
        int ry = top - scroll;
        for (Social.Friend f : fs) {
            if (ry + rowH > top && ry < bottom) {
                boolean hov = Draw.in(mx, my, x + 6, ry, W - 12, rowH - 2) && my >= top && my < bottom;
                Draw.round(c, x + 6, ry, W - 12, rowH - 2, 6, hov ? 0xFF22263A : 0xFF171A24);
                if (!Skins.head(c, f.name(), x + 11, ry + 4, 16)) c.fill(x + 11, ry + 4, x + 27, ry + 20, 0xFF2A2E40);
                c.fill(x + 23, ry + 16, x + 29, ry + 22, 0xFF101016);
                c.fill(x + 24, ry + 17, x + 28, ry + 21, f.online() ? 0xFF2FD072 : 0xFF555B6C);
                Draw.textShadow(c, f.name(), x + 33, ry + 4, f.online() ? -1 : 0xFFB0B4C4);
                String sub = f.lastMsg() != null ? (f.lastMine() ? Tr.t("Tu:") + " " : "") + f.lastMsg() : f.online() ? (f.playing() != null ? Tr.t("Jugando") + " " + f.playing() : "En linea") : f.last() > 0 ? Tr.t("Visto") + " " + Social.ago(f.last()) : "Desconectado";
                Draw.text(c, Draw.trim(sub, W - 70), x + 33, ry + 14, 0xFF7E8498);
                if (f.unread() > 0) { String u = f.unread() > 9 ? "9+" : String.valueOf(f.unread()); int bw = Math.max(12, Draw.width(u) + 6); Draw.round(c, x + W - 14 - bw, ry + 6, bw, 12, 6, Draw.alpha(Config.color(), 0xFF)); Draw.center(c, u, x + W - 14 - bw / 2, ry + 8, -1); }
                String n = f.name();
                if (ry >= top - 4) hits.add(new Hit(x + 6, Math.max(ry, top), W - 12, Math.min(rowH - 2, bottom - Math.max(ry, top)), () -> openChat(n)));
            }
            ry += rowH;
        }
    }

    private void requests(GuiGraphicsExtractor c, int mx, int my, int x, int top, int bottom) {
        int ry = top - scroll;
        Draw.textShadow(c, Tr.t("RECIBIDAS") + " (" + Social.incoming.size() + ")", x + 10, ry + 2, 0xFF8A90A4); ry += 14;
        if (Social.incoming.isEmpty()) { Draw.text(c, "No tienes solicitudes nuevas.", x + 12, ry + 2, 0xFF5E6276); ry += 14; }
        for (String n : Social.incoming) {
            Draw.round(c, x + 6, ry, W - 12, 22, 6, 0xFF171A24);
            if (!Skins.head(c, n, x + 11, ry + 3, 16)) c.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2A2E40);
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
            Draw.round(c, x + 6, ry, W - 12, 22, 6, 0xFF171A24);
            if (!Skins.head(c, n, x + 11, ry + 3, 16)) c.fill(x + 11, ry + 3, x + 27, ry + 19, 0xFF2A2E40);
            Draw.textShadow(c, Draw.trim(n, W - 110), x + 33, ry + 7, 0xFFB0B4C4);
            if (ry >= top && ry + 22 <= bottom) button(c, mx, my, x + W - 66, ry + 3, 56, 16, "Cancelar", 0xFF2A2E40, () -> Social.act("cancel", n, null));
            ry += 26;
        }
        ry += 4;
        for (String l : wrap("Escribe abajo el nombre de un jugador que use Bonth Client para enviarle solicitud.", W - 24)) { Draw.text(c, l, x + 12, ry, 0xFF5E6276); ry += 10; }
        int content = ry + scroll - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - (bottom - top))));
    }

    private void chatView(GuiGraphicsExtractor c, int x, int top, int bottom) {
        int max = W - 60;
        // se dibuja de abajo hacia arriba (lo ultimo abajo)
        int yy = bottom - 4 + scroll;
        if (msgs.isEmpty()) { Draw.center(c, Tr.t("Saluda a") + " " + chat + "!", x + W / 2, top + 20, 0xFF8A90A4); return; }
        for (int i = msgs.size() - 1; i >= 0; i--) {
            Social.Msg m = msgs.get(i);
            List<String> lines = wrap(m.text(), max);
            int bw = 0; for (String l : lines) bw = Math.max(bw, Draw.width(l));
            int bh = lines.size() * 10 + 6; bw += 10;
            yy -= bh;
            if (yy + bh < top) break;
            int bx = m.mine() ? x + W - 10 - bw : x + 10;
            if (yy < bottom) {
                Draw.round(c, bx, yy, bw, bh, 5, m.mine() ? Draw.alpha(Config.color(), 0xD8) : 0xFF22263A);
                int ly = yy + 4; for (String l : lines) { Draw.text(c, l, bx + 5, ly, -1); ly += 10; }
            }
            yy -= 4;
        }
    }

    @Override public boolean bScroll(double mx, double my, double h, double v) { scroll = Math.max(0, scroll + (int) (chat != null ? v * 14 : -v * 14)); return true; }

    public boolean bChar(char chr, int mods) {
        if (chat == null && tab != 1) return false;
        int lim = chat != null ? 200 : 16;
        if (input.length() < lim && chr >= 32 && chr != 127 && (chat != null || Character.isLetterOrDigit(chr) || chr == '_')) { input.append(chr); return true; }
        return false;
    }

    public boolean bKey(int key, int scan, int mods) {
        if (key == InputConstants.KEY_BACKSPACE && input.length() > 0) { input.deleteCharAt(input.length() - 1); return true; }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) { submit(); return true; }
        if (key == InputConstants.KEY_ESCAPE && chat != null) { chat = null; input.setLength(0); return true; }
        return false;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public void close() { Bonth26.open(client, parent); }
}
