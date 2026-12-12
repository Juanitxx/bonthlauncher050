package bonth.client;

import net.minecraft.client.gui.GuiScreen;
import java.util.ArrayList;
import java.util.List;

/** Lista de los ultimos mensajes del chat: clic en uno para copiarlo, o copiar todo. */
public class ChatCopyScreen extends PanelScreen {
    private static final int TOP = 58, BOTTOM = PH - 8, ROW = 16;
    private boolean opened;

    public ChatCopyScreen(GuiScreen parent) { super("COPIAR CHAT", parent); }

    private List<String> lines() { synchronized (Capturas.CHAT) { return new ArrayList<String>(Capturas.CHAT); } }

    @Override
    public void drawScreen(int mxs, int mys, float pt) {
        begin(mxs, mys);
        final List<String> all = lines();
        Draw.textShadow("Haz clic en un mensaje para copiarlo", 12, 36, 0xFF8A8FA3);
        button(mx, my, PW - 214, 32, 100, 18, "COPIAR TODO", 0xFF2BAA5E, () -> {
            StringBuilder b = new StringBuilder();
            for (String s : all) { if (b.length() > 0) b.append('\n'); b.append(s); }
            GuiScreen.setClipboardString(b.toString()); say("Chat copiado");
        });
        button(mx, my, PW - 110, 32, 70, 18, "LIMPIAR", 0xFF4A2630, () -> { synchronized (Capturas.CHAT) { Capturas.CHAT.clear(); } say("Lista vacia"); });
        int content = all.size() * ROW;
        if (all.isEmpty()) Draw.textShadow("Todavia no hay mensajes", 12, TOP + 6, 0xFF6A6F80);
        if (!opened) { scroll = Math.max(0, content - (BOTTOM - TOP)); opened = true; }
        scroll = contentClamp(content, BOTTOM - TOP);
        clip(8, TOP, PW - 8, BOTTOM);
        for (int i = 0; i < all.size(); i++) {
            int y = TOP + i * ROW - scroll;
            if (y + ROW < TOP || y > BOTTOM) continue;
            final String s = all.get(i);
            boolean hover = Draw.in(mx, my, 12, y, PW - 24, ROW - 2) && my >= TOP && my < BOTTOM;
            Draw.round(12, y, PW - 24, ROW - 2, 4, hover ? 0xFF262A3A : 0xFF1A1D2A);
            Draw.textShadow(Draw.trim(s, PW - 40), 18, y + 3, 0xFFD6D9E6);
            clipHit(12, y, PW - 24, ROW - 2, TOP, BOTTOM, () -> { GuiScreen.setClipboardString(s); say("Mensaje copiado"); });
        }
        Draw.noScissor();
        scrollBar(PW - 6, TOP, BOTTOM, content);
        end();
    }
}
