package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

/** Menu principal de Bonth (reemplaza al de Minecraft), con el estilo de Lunar Client. */
public class BonthTitleScreen extends BScreen {
    private final long opened = System.currentTimeMillis();
    private int ticks, fails;

    public BonthTitleScreen() { super("Bonth Launcher"); }

    @Override protected void init() { Accounts.load(); Launcher.reloadFriends(true); }
    @Override public void tick() { if (++ticks % 100 == 0) Launcher.reloadFriends(true); }
    @Override public boolean shouldCloseOnEsc() { return false; }

    private void icon(DrawContext c, int mx, int my, int x, int y, Item item, String tip, Runnable r) {
        boolean hover = Draw.in(mx, my, x, y, 24, 24);
        Draw.round(c, x, y, 24, 24, 7, hover ? 0xE02A2A3A : 0xC0101016);
        Draw.item(c, item, x + 4, y + 4, 1f);
        if (hover) Draw.center(c, tip, x + 12, y - 12, -1);
        hits.add(new Hit(x, y, 24, 24, r));
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        try { paint(c, mx, my); fails = 0; }
        catch (Throwable e) {
            if (++fails < 30) return; // el menu de Bonth se mantiene aunque falle un cuadro suelto
            Bonth.titleFailed = true;
            System.err.println("[Bonth] Menu principal de Bonth desactivado: " + e);
            MinecraftClient.getInstance().setScreen(new net.minecraft.client.gui.screen.TitleScreen());
        }
    }

    private void paint(DrawContext c, int mx, int my) {
        MinecraftClient mc = MinecraftClient.getInstance();
        hits.clear();
        Draw.background(c, width, height);
        try { Draw.snow(c, width, height); } catch (Throwable ignored) { }
        int cx = width / 2, top = Math.max(8, height / 2 - 96);

        // Logo
        Draw.logo(c, cx - 32, top, 64);

        // Botones principales (estilo Lunar: columna ancha, esquinas redondeadas)
        int bw = 220, bx = cx - bw / 2, by = top + 76;
        button(c, mx, my, bx, by, bw, 24, "Un jugador", 0xE0141420, () -> mc.setScreen(new SelectWorldScreen(this)));
        button(c, mx, my, bx, by + 28, bw, 24, "Multijugador", 0xE0141420, () -> mc.setScreen(new MultiplayerScreen(this)));
        button(c, mx, my, bx, by + 56, bw, 24, "Mods  (Shift derecho)", Draw.alpha(Config.color(), 0xE0), () -> mc.setScreen(new ModMenuScreen(this)));
        button(c, mx, my, bx, by + 84, 108, 24, "Opciones", 0xE0141420, () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        button(c, mx, my, bx + 112, by + 84, 108, 24, "Salir", 0xE0141420, mc::scheduleStop);

        // Barra de iconos inferior
        int iy = height - 40, ix = cx - 42;
        icon(c, mx, my, ix, iy, Items.PLAYER_HEAD, "Cuentas", () -> mc.setScreen(new AccountScreen(this)));
        icon(c, mx, my, ix + 28, iy, Items.TOTEM_OF_UNDYING, "Amigos", () -> mc.setScreen(new FriendsScreen(this)));
        icon(c, mx, my, ix + 56, iy, Items.CRAFTING_TABLE, "Mods", () -> mc.setScreen(new ModMenuScreen(this)));

        // Cuenta (arriba a la izquierda)
        String name = Accounts.current();
        int aw = Draw.width(name) + 40;
        boolean ah = Draw.in(mx, my, 8, 8, aw, 22);
        Draw.round(c, 8, 8, aw, 22, 8, ah ? 0xE02A2A3A : 0xC0101016);
        Draw.round(c, 12, 11, 16, 16, 4, Config.color());
        Draw.textShadow(c, name.substring(0, 1).toUpperCase(), 17, 15, -1);
        Draw.textShadow(c, name + " v", 34, 15, -1);
        hits.add(new Hit(8, 8, aw, 22, () -> mc.setScreen(new AccountScreen(this))));

        // Amigos conectados (izquierda)
        int fy = height / 2 - 30, shown = 0;
        for (Launcher.Friend f : Launcher.FRIENDS) {
            if (!f.online() || shown >= 5) continue;
            c.fill(10, fy + 3, 15, fy + 8, 0xFF2FD072);
            Draw.textShadow(c, f.name(), 20, fy, 0xFFE8E8F0);
            fy += 12; shown++;
        }

        // Reproductor de musica (abajo a la derecha)
        int mw = 120, mxp = width - mw - 8, myp = height - 52;
        Draw.round(c, mxp, myp, mw, 32, 8, 0xC0101016);
        Draw.textShadow(c, "Bonth Ambient", mxp + 8, myp + 6, -1);
        boolean on = Config.data.music && Config.data.musicVolume > 0f;
        Draw.textShadow(c, on ? "ON" : "OFF", mxp + mw - 8 - Draw.width(on ? "ON" : "OFF"), myp + 6, on ? Config.color() : 0xFF8A8AA0);
        hits.add(new Hit(mxp + mw - 34, myp + 2, 32, 14, () -> { Config.data.music = !Config.data.music; if (Config.data.music && Config.data.musicVolume <= 0f) Config.data.musicVolume = 0.5f; if (!Config.data.music) MenuMusic.stop(); Config.save(); }));
        int sx = mxp + 8, sw = mw - 16, sy = myp + 22;
        c.fill(sx, sy, sx + sw, sy + 3, 0xFF3A3A4A);
        c.fill(sx, sy, sx + (int) (sw * Config.data.musicVolume), sy + 3, Config.color());
        hits.add(new Hit(sx - 2, sy - 4, sw + 4, 12, () -> setVolume(lastMx, sx, sw)));

        // Textos
        Draw.textShadow(c, "Bonth Launcher " + MinecraftClient.getInstance().getGameVersion() + " (v0.2.0)", 8, height - 14, 0xFFB0B0C0);
        String legal = "No afiliado con Mojang ni Microsoft.";
        Draw.textShadow(c, legal, width - Draw.width(legal) - 8, height - 14, 0xFF8A8AA0);
        drawMessage(c, cx, by + 116);

        // Entrada suave
        long ms = System.currentTimeMillis() - opened;
        if (ms < 700) c.fill(0, 0, width, height, Draw.alpha(0x000000, (int) (160 * (1 - ms / 700.0))));
    }

    private double lastMx;
    private boolean draggingVolume;

    private void setVolume(double mx, int sx, int sw) {
        Config.data.musicVolume = (float) Math.max(0, Math.min(1, (mx - sx) / sw));
        MenuMusic.applyVolume();
        if (Config.data.musicVolume > 0f) { Config.data.music = true; MenuMusic.start(); }
    }

    public boolean bClick(double mx, double my, int btn) {
        lastMx = mx;
        boolean used = super.bClick(mx, my, btn);
        int mw = 120, mxp = width - mw - 8, myp = height - 52;
        draggingVolume = btn == 0 && Draw.in(mx, my, mxp + 6, myp + 18, mw - 12, 12);
        return used;
    }

    public boolean bDrag(double mx, double my, int btn, double dx, double dy) {
        if (draggingVolume) { int mw = 120, mxp = width - mw - 8; setVolume(mx, mxp + 8, mw - 16); return true; }
        return false;
    }

    public boolean bRelease(double mx, double my, int btn) {
        if (draggingVolume) { draggingVolume = false; Config.save(); }
        return false;
    }
}
