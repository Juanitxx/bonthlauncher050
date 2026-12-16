package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiUtilRenderComponents;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.List;

/** Chat de 1.8.9 con Chat infinito: igual que el de Minecraft, pero sin borrar los mensajes viejos al pasar de 100. */
public class BonthChat extends GuiNewChat {
    private final Minecraft mc;
    private List<ChatLine> lines, drawn;
    private Field fScroll, fScrolled;

    public BonthChat(Minecraft mc) {
        super(mc);
        this.mc = mc;
        try {
            int lists = 0;
            for (Field f : GuiNewChat.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                if (f.getType() == List.class) {
                    // orden en Minecraft: mensajes enviados, lineas del chat, lineas dibujadas
                    if (lists == 1) lines = cast(f.get(this)); else if (lists == 2) drawn = cast(f.get(this));
                    lists++;
                } else if (f.getType() == int.class && fScroll == null) fScroll = f;
                else if (f.getType() == boolean.class && fScrolled == null) fScrolled = f;
            }
        } catch (Throwable t) { lines = null; }
    }

    @SuppressWarnings("unchecked")
    private static List<ChatLine> cast(Object o) { return (List<ChatLine>) o; }

    private static boolean infinite() { return Module.CHAT.on() && Module.CHAT.flag("infinite"); }

    @Override
    public void printChatMessageWithOptionalDeletion(IChatComponent msg, int id) {
        if (!infinite() || lines == null || drawn == null) { super.printChatMessageWithOptionalDeletion(msg, id); return; }
        add(msg, id, mc.ingameGUI.getUpdateCounter(), false);
        System.out.println("[CHAT] " + msg.getUnformattedText());
    }

    @Override
    public void refreshChat() {
        if (!infinite() || lines == null || drawn == null) { super.refreshChat(); return; }
        drawn.clear();
        resetScroll();
        for (int i = lines.size() - 1; i >= 0; i--) { ChatLine l = lines.get(i); add(l.getChatComponent(), l.getChatLineID(), l.getUpdatedCounter(), true); }
    }

    private void add(IChatComponent msg, int id, int counter, boolean displayOnly) {
        if (id != 0) deleteChatLine(id);
        int w = MathHelper.floor_float((float) getChatWidth() / getChatScale());
        List<IChatComponent> split = GuiUtilRenderComponents.splitText(msg, w, mc.fontRendererObj, false, false);
        boolean open = getChatOpen();
        for (IChatComponent c : split) {
            try { if (open && fScroll != null && fScroll.getInt(this) > 0) { if (fScrolled != null) fScrolled.setBoolean(this, true); scroll(1); } } catch (Throwable ignored) { }
            drawn.add(0, new ChatLine(counter, c, id));
        }
        while (drawn.size() > 100000) drawn.remove(drawn.size() - 1);
        if (!displayOnly) {
            lines.add(0, new ChatLine(counter, msg, id));
            while (lines.size() > 100000) lines.remove(lines.size() - 1);
        }
    }

    private static boolean installed;
    /** Cambia el chat de Minecraft por este (una vez). */
    public static void install(Minecraft mc) {
        if (installed || mc.ingameGUI == null) return;
        installed = true;
        try {
            for (Field f : GuiIngame.class.getDeclaredFields()) {
                if (f.getType() != GuiNewChat.class || Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Field mods = Field.class.getDeclaredField("modifiers");
                mods.setAccessible(true);
                mods.setInt(f, f.getModifiers() & ~Modifier.FINAL);
                f.set(mc.ingameGUI, new BonthChat(mc));
            }
        } catch (Throwable t) { System.err.println("[Bonth] Could not install chat: " + t); }
    }
}
