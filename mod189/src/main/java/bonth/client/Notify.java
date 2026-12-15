package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Aviso pequeno abajo a la derecha cuando un amigo te escribe (desde el launcher o el juego) o te manda solicitud. Se apaga en Settings. */
public final class Notify {
    private static final class Toast { final String title, text; final long at; Toast(String t, String x) { title = t; text = x; at = System.currentTimeMillis(); } }
    private static final ArrayDeque<Toast> QUEUE = new ArrayDeque<Toast>();
    private static Map<String, Integer> lastUnread;
    private static Set<String> lastIncoming;
    private static Map<String, Integer> lastGroups;
    private static long lastSeen;
    private static int ticks;
    private Notify() {}

    public static void tick(Minecraft mc) {
        if (!Config.data.msgNotify || !Social.ready()) return;
        if (++ticks % 300 == 0) Social.refresh(); // cada 15 s
        if (Social.lastLoad == lastSeen) return;
        lastSeen = Social.lastLoad;
        Map<String, Integer> now = new HashMap<String, Integer>();
        for (Social.Friend f : Social.friends) now.put(f.name, f.unread);
        Set<String> inc = new HashSet<String>(Social.incoming);
        Map<String, Integer> gnow = new HashMap<String, Integer>();
        for (Social.Group g : Social.groups) gnow.put(g.id, g.unread);
        if (lastUnread != null) {
            boolean chatOpen = mc.currentScreen instanceof SocialScreen;
            for (Social.Friend f : Social.friends) {
                Integer before = lastUnread.get(f.name);
                if (!chatOpen && f.unread > (before == null ? 0 : before) && f.lastMsg != null && !f.lastMine) QUEUE.add(new Toast(Tr.t("Mensaje de") + " " + f.name, f.lastMsg));
            }
            for (Social.Group g : Social.groups) {
                Integer before = lastGroups == null ? null : lastGroups.get(g.id);
                if (!chatOpen && g.unread > (before == null ? 0 : before) && g.lastMsg != null && !g.lastMine) QUEUE.add(new Toast(Tr.t("Mensaje en") + " " + g.name, (g.lastFrom.isEmpty() ? "" : g.lastFrom + ": ") + g.lastMsg));
            }
            for (String n : inc) if (!lastIncoming.contains(n)) QUEUE.add(new Toast(Tr.t("Solicitud de amistad de") + " " + n, ""));
            while (QUEUE.size() > 3) QUEUE.poll();
        }
        lastUnread = now; lastIncoming = inc; lastGroups = gnow;
    }

    public static void render(ScaledResolution sr) {
        Toast t = QUEUE.peek();
        if (t == null) return;
        long age = System.currentTimeMillis() - t.at;
        if (age > 5000) { QUEUE.poll(); return; }
        int W = sr.getScaledWidth(), H = sr.getScaledHeight();
        String text = Draw.trim(t.text, 150);
        int w = Math.max(Draw.width(t.title), Draw.width(text)) + 16, h = text.isEmpty() ? 16 : 26;
        int slide = age < 200 ? (int) ((200 - age) / 200.0 * (w + 8)) : age > 4700 ? (int) ((age - 4700) / 300.0 * (w + 8)) : 0;
        int x = W - w - 6 + slide, y = H - h - 6;
        Draw.round(x, y, w, h, 5, 0xE0101016);
        Draw.fill(x, y + 4, x + 2, y + h - 4, Config.color());
        Draw.textShadow(t.title, x + 8, y + 4, -1);
        if (!text.isEmpty()) Draw.textShadow(text, x + 8, y + 14, 0xFFB0B4C4);
    }
}
