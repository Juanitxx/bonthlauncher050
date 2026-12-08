package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;

/** Amigos de Bonth Client (la lista y el estado los maneja el launcher). */
public class FriendsScreen extends BScreen {
    private final Screen parent;
    private final StringBuilder input = new StringBuilder();
    private int ticks;

    public FriendsScreen(Screen parent) { super("Amigos"); this.parent = parent; Launcher.reloadFriends(true); }

    @Override
    public void tick() { if (++ticks % 40 == 0) Launcher.reloadFriends(true); }

    private void add() {
        String n = input.toString().trim();
        if (!n.matches("[A-Za-z0-9_]{3,16}")) { say("Nombre no valido"); return; }
        if (!Launcher.linked()) { say("Abre el juego desde Bonth Client."); return; }
        Launcher.request("addFriend", "name", n);
        input.setLength(0);
        say("Enviado al launcher");
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mx, int my, float delta) {
        hits.clear();
        Draw.background(c, width, height);
        c.fill(0, 0, width, height, 0x66000000);
        int rows = Math.max(1, Math.min(Launcher.FRIENDS.size(), 8)), w = 240, h = 100 + rows * 24, x = (width - w) / 2, y = Math.max(10, (height - h) / 2);
        Draw.round(c, x, y, w, h, 10, 0xE6121218);
        Draw.logo(c, x + 10, y + 8, 18);
        Draw.textShadow(c, "AMIGOS", x + 34, y + 13, Config.color());
        int ry = y + 34;
        if (Launcher.FRIENDS.isEmpty()) { Draw.textShadow(c, "Aun no tienes amigos agregados.", x + 12, ry + 6, 0xFFA0A0B0); ry += 24; }
        for (int i = 0; i < Math.min(8, Launcher.FRIENDS.size()); i++) {
            Launcher.Friend f = Launcher.FRIENDS.get(i);
            Draw.round(c, x + 8, ry, w - 40, 20, 6, 0xFF1A1A26);
            c.fill(x + 14, ry + 8, x + 20, ry + 14, f.online() ? 0xFF2FD072 : 0xFF555B6C);
            String st = f.online() ? (f.playing() != null ? "jugando " + f.playing() : "en linea") : (Launcher.presence ? "desconectado" : "");
            Draw.textShadow(c, f.name() + (st.isEmpty() ? "" : "  - " + st), x + 26, ry + 6, f.online() ? -1 : 0xFFA0A0B0);
            button(c, mx, my, x + w - 28, ry, 20, 20, "x", 0xFF3A2228, () -> Launcher.request("removeFriend", "name", f.name()));
            ry += 24;
        }
        int by = ry + 6;
        Draw.round(c, x + 8, by, w - 66, 18, 6, 0xFF0C0C12);
        Draw.textShadow(c, input.length() == 0 ? "Nombre de Minecraft" : input + ((ticks / 10) % 2 == 0 ? "_" : ""), x + 14, by + 5, input.length() == 0 ? 0xFF6A6A80 : -1);
        button(c, mx, my, x + w - 54, by, 46, 18, "Anadir", 0xFF2E4A8C, this::add);
        button(c, mx, my, x + 8, by + 24, w - 16, 18, "Volver", 0xFF2A2A38, this::close);
        if (!Launcher.presence) Draw.center(c, "Estado en linea: configura el servidor en el launcher", width / 2, y + h + 6, 0xFF8A8AA0);
        drawMessage(c, width / 2, y + h + 18);
    }

    public boolean bChar(char chr, int mods) {
        if (input.length() < 16 && (Character.isLetterOrDigit(chr) || chr == '_')) { input.append(chr); return true; }
        return false;
    }

    public boolean bKey(int key, int scan, int mods) {
        if (key == InputConstants.KEY_BACKSPACE && input.length() > 0) { input.deleteCharAt(input.length() - 1); return true; }
        if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) { add(); return true; }
        return false;
    }

    @Override public void close() { Bonth26.open(client, parent); }
}
