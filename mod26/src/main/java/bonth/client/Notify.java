package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Aviso pequeno abajo a la derecha cuando un amigo te escribe (desde el launcher o el juego) o te manda solicitud. Se apaga en Settings. */
public class Notify {
    private record Toast(String title, String text, long at) {}
    private static final ArrayDeque<Toast> QUEUE = new ArrayDeque<>();
    private static Map<String, Integer> lastUnread;
    private static Set<String> lastIncoming;
    private static Map<String, Integer> lastGroups;
    private static long lastSeen;
    private static int ticks;

    public static void tick(Minecraft mc) {
        if (!Config.data.msgNotify || !Social.ready()) return;
        if (++ticks % 300 == 0) Social.refresh(); // cada 15 s
        if (Social.lastLoad == lastSeen) return;
        lastSeen = Social.lastLoad;
        Map<String, Integer> now = new HashMap<>();
        for (Social.Friend f : Social.friends) now.put(f.name(), f.unread());
        Set<String> inc = new HashSet<>(Social.incoming);
        Map<String, Integer> gnow = new HashMap<>();
        for (Social.Group g : Social.groups) gnow.put(g.id(), g.unread());
        if (lastUnread != null) {
            boolean chatOpen = Bonth26.screen(mc) instanceof SocialScreen;
            for (Social.Friend f : Social.friends) {
                int before = lastUnread.getOrDefault(f.name(), 0);
                if (!chatOpen && f.unread() > before && f.lastMsg() != null && !f.lastMine()) QUEUE.add(new Toast(Tr.t("Mensaje de") + " " + f.name(), f.lastMsg(), System.currentTimeMillis()));
            }
            for (Social.Group g : Social.groups) {
                int before = lastGroups == null ? 0 : lastGroups.getOrDefault(g.id(), 0);
                if (!chatOpen && g.unread() > before && g.lastMsg() != null && !g.lastMine()) QUEUE.add(new Toast(Tr.t("Mensaje en") + " " + g.name(), (g.lastFrom().isEmpty() ? "" : g.lastFrom() + ": ") + g.lastMsg(), System.currentTimeMillis()));
            }
            for (String n : inc) if (!lastIncoming.contains(n)) QUEUE.add(new Toast(Tr.t("Solicitud de amistad de") + " " + n, "", System.currentTimeMillis()));
            while (QUEUE.size() > 3) QUEUE.poll();
        }
        lastUnread = now; lastIncoming = inc; lastGroups = gnow;
    }

    public static void render(GuiGraphicsExtractor c, int W, int H) {
        Toast t = QUEUE.peek();
        if (t == null) return;
        long age = System.currentTimeMillis() - t.at();
        if (age > 5000) { QUEUE.poll(); return; }
        String text = Draw.trim(t.text(), 150);
        int w = Math.max(Draw.width(t.title()), Draw.width(text)) + 16, h = text.isEmpty() ? 16 : 26;
        int slide = age < 200 ? (int) ((200 - age) / 200.0 * (w + 8)) : age > 4700 ? (int) ((age - 4700) / 300.0 * (w + 8)) : 0;
        int x = W - w - 6 + slide, y = H - h - 6;
        Draw.round(c, x, y, w, h, 5, 0xE0101016);
        c.fill(x, y + 4, x + 2, y + h - 4, Config.color());
        Draw.textShadow(c, t.title(), x + 8, y + 4, -1);
        if (!text.isEmpty()) Draw.textShadow(c, text, x + 8, y + 14, 0xFFB0B4C4);
    }
}
