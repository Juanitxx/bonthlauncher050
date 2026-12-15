package bonth.client;

import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiSelectWorld;

/** Menu principal de Bonth para 1.8.9 (reemplaza al de Minecraft/Forge), igual que en las otras versiones. */
public class BonthTitleScreen extends BScreen {
    private final long opened = System.currentTimeMillis();
    private int fails, lastMx;
    private boolean draggingVolume;
    public static boolean failed;

    @Override public void initGui() { Accounts.load(); Closet.reloadIfChanged(); }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        lastMx = mx;
        try { paint(mx, my); fails = 0; }
        catch (Throwable e) {
            if (++fails < 30) return;
            failed = true;
            System.err.println("[Bonth] Bonth main menu disabled: " + e);
            mc.displayGuiScreen(new net.minecraft.client.gui.GuiMainMenu());
        }
    }

    private void paint(int mx, int my) {
        hits.clear();
        Draw.background(width, height);
        Draw.snow(width, height);
        int cx = width / 2, top = Math.max(8, height / 2 - 96);
        Draw.logo(cx - 32, top, 64);
        int bw = 236, bx = cx - bw / 2, by = top + 76;
        button(mx, my, bx, by, bw, 26, "Un jugador", 0xE0141420, () -> mc.displayGuiScreen(new GuiSelectWorld(this)));
        button(mx, my, bx, by + 30, bw, 26, "Multijugador", 0xE0141420, () -> mc.displayGuiScreen(new GuiMultiplayer(this)));
        button(mx, my, bx, by + 60, bw, 26, "Mods", Draw.alpha(Config.color(), 0xE0), () -> mc.displayGuiScreen(new ModMenuScreen(this)));
        button(mx, my, bx, by + 90, 116, 22, "Cosmeticos", 0xE0141420, () -> mc.displayGuiScreen(new CosmeticsScreen(this)));
        button(mx, my, bx + 120, by + 90, 116, 22, "Emotes", 0xE0141420, () -> mc.displayGuiScreen(new EmoteSlotsScreen(this)));
        button(mx, my, bx, by + 116, 116, 22, "Opciones", 0xE0141420, () -> mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings)));
        button(mx, my, bx + 120, by + 116, 116, 22, "Salir", 0xE0141420, () -> mc.shutdown());

        // Cuenta (arriba a la izquierda): cabeza, nombre y "Cambiar cuenta"
        String name = Accounts.current();
        int aw = Math.max(120, Draw.width(name) + 52);
        boolean ah = Draw.in(mx, my, 8, 8, aw, 34);
        Draw.round(8, 8, aw, 34, 8, ah ? 0xE02A2A3A : 0xC0101016);
        if (!Skins.head(name, 13, 13, 24)) {
            Draw.round(13, 13, 24, 24, 5, Config.color());
            Draw.textShadow(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(), 23, 21, -1);
        }
        Draw.textShadow(name, 44, 14, -1);
        Draw.textShadow("Cambiar cuenta", 44, 27, ah ? Config.color() : 0xFF8A8AA0);
        hits.add(new Hit(8, 8, aw, 34, () -> mc.displayGuiScreen(new AccountScreen(this))));

        // Reproductor de musica (abajo a la derecha)
        int mw = 120, mxp = width - mw - 8, myp = height - 52;
        Draw.round(mxp, myp, mw, 32, 8, 0xC0101016);
        Draw.textShadow("Bonth Ambient", mxp + 8, myp + 6, -1);
        boolean on = Config.data.music && Config.data.musicVolume > 0f;
        String st = on ? "ON" : "OFF";
        Draw.textShadow(st, mxp + mw - 8 - Draw.width(st), myp + 6, on ? Config.color() : 0xFF8A8AA0);
        hits.add(new Hit(mxp + mw - 34, myp + 2, 32, 14, () -> {
            Config.data.music = !Config.data.music;
            if (Config.data.music && Config.data.musicVolume <= 0f) Config.data.musicVolume = 0.5f;
            if (!Config.data.music) MenuMusic.stop(); else MenuMusic.start();
            Config.save();
        }));
        int sx = mxp + 8, sw = mw - 16, sy = myp + 22;
        Draw.fill(sx, sy, sx + sw, sy + 3, 0xFF3A3A4A);
        Draw.fill(sx, sy, sx + (int) (sw * Config.data.musicVolume), sy + 3, Config.color());
        Draw.round(sx + (int) (sw * Config.data.musicVolume) - 2, sy - 2, 5, 7, 2, 0xFFFFFFFF);

        Draw.textShadow("Bonth Client 1.8.9 (v0.2.0)", 8, height - 14, 0xFFB0B0C0);
        String legal = Tr.t("No afiliado con Mojang ni Microsoft.");
        Draw.textShadow(legal, width - Draw.width(legal) - 8, height - 14, 0xFF8A8AA0);
        if (!message.isEmpty() && System.currentTimeMillis() < messageUntil) Draw.center(message, cx, by + 146, 0xFFFFD166);

        long ms = System.currentTimeMillis() - opened;
        if (ms < 700) Draw.fill(0, 0, width, height, Draw.alpha(0x000000, (int) (160 * (1 - ms / 700.0))));
    }

    private void setVolume(int mx) {
        int mw = 120, sx = width - mw, sw = mw - 16;
        Config.data.musicVolume = Math.max(0f, Math.min(1f, (mx - sx) / (float) sw));
        Config.data.music = Config.data.musicVolume > 0f;
        if (Config.data.music) MenuMusic.start(); else MenuMusic.stop();
        MenuMusic.applyVolume();
    }

    @Override
    protected boolean bClick(int mx, int my, int btn) {
        int mw = 120, mxp = width - mw - 8, myp = height - 52;
        if (btn == 0 && Draw.in(mx, my, mxp + 6, myp + 18, mw - 12, 12)) { draggingVolume = true; setVolume(mx); return true; }
        return super.bClick(mx, my, btn);
    }
    @Override protected void bDrag(int mx, int my, int btn) { if (draggingVolume) setVolume(mx); }
    @Override protected void bRelease(int mx, int my, int btn) { if (draggingVolume) { draggingVolume = false; Config.save(); } }
    @Override protected boolean bKey(char c, int key) { return true; } // ESC no cierra el menu principal
}
