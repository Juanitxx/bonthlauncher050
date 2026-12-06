package bonth.client;

import net.minecraft.client.gui.DrawContext;

/** Rueda de emotes (tecla B): los que elegiste en Bonth Launcher. */
public class EmoteScreen extends BScreen {
    public EmoteScreen() { super("Emotes"); }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        hits.clear();
        c.fill(0, 0, width, height, 0x66000000);
        int n = Looks.mine.emotes.size(), cols = 2, rows = Math.max(1, (n + 1) / 2), w = 250, h = 54 + rows * 26 + 26;
        int x = (width - w) / 2, y = Math.max(8, (height - h) / 2);
        Draw.round(c, x, y, w, h, 10, 0xE6121218);
        Draw.logo(c, x + 10, y + 8, 18);
        Draw.textShadow(c, "EMOTES", x + 34, y + 13, Config.color());
        if (n == 0) Draw.textShadow(c, "Elige tus emotes en Bonth Launcher > Emotes.", x + 12, y + 36, 0xFFA0A0B0);
        for (int i = 0; i < n; i++) {
            Look.Emote e = Looks.mine.emotes.get(i);
            int bx = x + 8 + (i % cols) * 120, by = y + 34 + (i / cols) * 26;
            button(c, mx, my, bx, by, 114, 22, e.name(), Draw.alpha(Config.color(), 0xC0), () -> { Emotes.play(e); close(); });
        }
        int fy = y + h - 24;
        button(c, mx, my, x + 8, fy, 114, 18, "Parar emote", 0xFF3A2228, () -> { Emotes.stop(); close(); });
        button(c, mx, my, x + 128, fy, 114, 18, "Cerrar", 0xFF2A2A38, this::close);
    }

    public boolean bKey(int key, int scan, int mods) {
        if (Compat.matches(Bonth.emoteKey, key, scan)) { close(); return true; }
        return false;
    }

    @Override public boolean shouldPause() { return false; }
}
