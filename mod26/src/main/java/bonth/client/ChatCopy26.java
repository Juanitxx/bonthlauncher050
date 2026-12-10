package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Lista de los ultimos mensajes del chat: clic en uno para copiarlo, o copiar todo. Lee el chat por reflexion (los nombres cambian entre 26.x). */
public class ChatCopy26 extends Screen {
    private static final int ROW = 16;
    private final List<String> lines = new ArrayList<>();
    private int scroll = -1;
    private String msg = "";
    private long msgUntil;

    public ChatCopy26() { super(Component.literal("Copiar chat")); read(); }

    private void read() {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object gui = R26.field(mc, "gui");
            Object chat = R26.call(gui, "getChat");
            if (chat == null) chat = R26.field(gui, "chat");
            Object list = R26.field(chat, "allMessages");
            if (list instanceof List<?> l) for (Object m : l) {
                Object content = R26.call(m, "content");
                Object str = content == null ? null : V264.str(content);
                if (str != null) lines.add(0, str.toString()); // allMessages guarda el mas nuevo primero
            }
        } catch (Throwable t) { }
    }

    private int px() { return Math.max(4, (width - Math.min(520, width - 8)) / 2); }
    private int pw() { return Math.min(520, width - 8); }
    private int py() { return Math.max(4, (height - Math.min(290, height - 8)) / 2); }
    private int ph() { return Math.min(290, height - 8); }
    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private int top() { return py() + 52; }
    private int bottom() { return py() + ph() - 8; }

    public void extractRenderState(GuiGraphicsExtractor g) { int[] m = V264.mouse(); extractRenderState(g, m[0], m[1], 0f); }
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xC00B0D12);
        int x = px(), y = py(), w = pw(), h = ph();
        g.fill(x, y, x + w, y + h, 0xF0161922);
        g.text(font, Tr26.t("COPIAR CHAT"), x + 12, y + 10, 0xFFFF3B3B);
        g.text(font, Tr26.t("Haz clic en un mensaje para copiarlo"), x + 12, y + 30, 0xFF8A8FA3);
        boolean hov = in(mx, my, x + w - 112, y + 6, 100, 18);
        g.fill(x + w - 112, y + 6, x + w - 12, y + 24, hov ? 0xFF35C06C : 0xFF2FA55B);
        String all = Tr26.t("COPIAR TODO");
        g.text(font, all, x + w - 62 - font.width(all) / 2, y + 12, 0xFFFFFFFF);
        int top = top(), bottom = bottom(), view = bottom - top, content = lines.size() * ROW;
        if (scroll < 0) scroll = Math.max(0, content - view);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, content - view)));
        if (lines.isEmpty()) g.text(font, Tr26.t(R26.field(Minecraft.getInstance(), "gui") == null ? "No se pudo leer el chat en esta version." : "Todavia no hay mensajes"), x + 12, top + 6, 0xFF6A6F80);
        for (int i = 0; i < lines.size(); i++) {
            int ry = top + i * ROW - scroll;
            if (ry < top || ry + ROW > bottom + 2) continue;
            boolean over = in(mx, my, x + 12, ry, w - 24, ROW - 2);
            g.fill(x + 12, ry, x + w - 12, ry + ROW - 2, over ? 0xFF262A3A : 0xFF1A1D2A);
            String s = lines.get(i);
            while (font.width(s) > w - 40 && s.length() > 4) s = s.substring(0, s.length() - 2);
            g.text(font, s, x + 18, ry + 4, 0xFFD6D9E6);
        }
        if (!msg.isEmpty() && System.currentTimeMillis() < msgUntil) g.text(font, Tr26.t(msg), x + 12, y + h - 12, 0xFFFFD166);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int x = px(), y = py(), w = pw();
        Minecraft mc = Minecraft.getInstance();
        if (in(mx, my, x + w - 112, y + 6, 100, 18)) { R26.clipboard(mc, String.join("\n", lines)); msg = "Chat copiado"; msgUntil = System.currentTimeMillis() + 3000; return true; }
        for (int i = 0; i < lines.size(); i++) {
            int ry = top() + i * ROW - scroll;
            if (ry < top() || ry + ROW > bottom() + 2) continue;
            if (in(mx, my, x + 12, ry, w - 24, ROW - 2)) { R26.clipboard(mc, lines.get(i)); msg = "Mensaje copiado"; msgUntil = System.currentTimeMillis() + 3000; return true; }
        }
        return false;
    }

    public boolean mouseScrolled(double mx, double my, double sx, double sy) { scroll = Math.max(0, scroll - (int) (sy * ROW * 2)); return true; }
}
