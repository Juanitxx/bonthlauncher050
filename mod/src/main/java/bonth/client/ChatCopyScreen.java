package bonth.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** Lista de los ultimos mensajes del chat: clic en uno para copiarlo, o copiar todo. */
public class ChatCopyScreen extends PanelScreen {
    private static final int TOP = 58, BOTTOM = PH - 8, ROW = 16;

    public ChatCopyScreen(Screen parent) { super("Copiar chat", "COPIAR CHAT", parent); }

    private List<String> lines() {
        synchronized (Capturas.CHAT) { return new ArrayList<>(Capturas.CHAT); }
    }

    @Override
    public void render(DrawContext c, int mxs, int mys, float delta) {
        begin(c, mxs, mys);
        List<String> all = lines();
        Draw.textShadow(c, "Haz clic en un mensaje para copiarlo", 12, 36, 0xFF8A8FA3);
        button(c, mx, my, PW - 214, 32, 100, 18, "COPIAR TODO", 0xFF2BAA5E, () -> { client.keyboard.setClipboard(String.join("\n", all)); say("Chat copiado"); });
        button(c, mx, my, PW - 110, 32, 70, 18, "LIMPIAR", 0xFF4A2630, () -> { synchronized (Capturas.CHAT) { Capturas.CHAT.clear(); } say("Lista vacia"); });
        int content = all.size() * ROW;
        if (all.isEmpty()) Draw.textShadow(c, "Todavia no hay mensajes", 12, TOP + 6, 0xFF6A6F80);
        // los mas nuevos abajo; al abrir se ve el final
        if (!opened) { scroll = Math.max(0, content - (BOTTOM - TOP)); opened = true; }
        scroll = contentClamp(content, BOTTOM - TOP);
        scissor(c, 8, TOP, PW - 8, BOTTOM);
        for (int i = 0; i < all.size(); i++) {
            int y = TOP + i * ROW - scroll;
            if (y + ROW < TOP || y > BOTTOM) continue;
            String s = all.get(i);
            boolean hover = Draw.in(mx, my, 12, y, PW - 24, ROW - 2) && my >= TOP && my < BOTTOM;
            Draw.round(c, 12, y, PW - 24, ROW - 2, 4, hover ? 0xFF262A3A : 0xFF1A1D2A);
            Draw.textShadow(c, client.textRenderer.trimToWidth(s, PW - 40), 18, y + 3, 0xFFD6D9E6);
            clipHit(12, y, PW - 24, ROW - 2, TOP, BOTTOM, () -> { client.keyboard.setClipboard(s); say("Mensaje copiado"); });
        }
        c.disableScissor();
        scrollBar(c, PW - 6, TOP, BOTTOM, content);
        end(c);
    }

    private boolean opened;
}
