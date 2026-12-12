package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Menu principal de Bonth (reemplaza al de Minecraft), con el estilo de Lunar Client. */
public class BonthTitleScreen extends BScreen {
    private final long opened = System.currentTimeMillis();
    private int ticks, fails;

    public BonthTitleScreen() { super("Bonth Client"); }

    @Override protected void init() { Accounts.load(); Closet.reloadIfChanged(); }
    @Override public boolean shouldCloseOnEsc() { return false; }

    private void icon(GuiGraphicsExtractor c, int mx, int my, int x, int y, Item item, String tip, Runnable r) {
        boolean hover = Draw.in(mx, my, x, y, 24, 24);
        Draw.round(c, x, y, 24, 24, 7, hover ? 0xE02A2A3A : 0xC0101016);
        Draw.item(c, item, x + 4, y + 4, 1f);
        if (hover) Draw.center(c, tip, x + 12, y - 12, -1);
        hits.add(new Hit(x, y, 24, 24, r));
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mx, int my, float delta) {
        try { paint(c, mx, my); fails = 0; }
        catch (Throwable e) {
            if (++fails < 30) return; // el menu de Bonth se mantiene aunque falle un cuadro suelto
            Bonth.titleFailed = true;
            System.err.println("[Bonth] Bonth main menu disabled: " + e);
            go(Minecraft.getInstance(), R26.make(new String[]{"net.minecraft.client.gui.screens.TitleScreen"}));
        }
    }

    private void paint(GuiGraphicsExtractor c, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        hits.clear();
        Draw.background(c, width, height);
        try { Draw.snow(c, width, height); } catch (Throwable ignored) { }
        int cx = width / 2, top = Math.max(8, height / 2 - 96);

        // Logo
        Draw.logo(c, cx - 32, top, 64);

        // Botones principales (columna ancha, esquinas redondeadas)
        int bw = 236, bx = cx - bw / 2, by = top + 76;
        button(c, mx, my, bx, by, bw, 26, "Un jugador", 0xE0141420, () -> go(mc, R26.make(new String[]{"net.minecraft.client.gui.screens.worldselection.SelectWorldScreen"}, this)));
        button(c, mx, my, bx, by + 30, bw, 26, "Multijugador", 0xE0141420, () -> go(mc, R26.make(new String[]{"net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen"}, this)));
        button(c, mx, my, bx, by + 60, bw, 26, "Mods", Draw.alpha(Config.color(), 0xE0), () -> go(mc, new ModMenuScreen(this)));
        button(c, mx, my, bx, by + 90, 116, 22, "Cosmeticos", 0xE0141420, () -> go(mc, new CosmeticsScreen(this)));
        button(c, mx, my, bx + 120, by + 90, 116, 22, "Emotes", 0xE0141420, () -> go(mc, new EmoteSlotsScreen(this)));
        button(c, mx, my, bx, by + 116, 116, 22, "Opciones", 0xE0141420, () -> go(mc, R26.make(new String[]{"net.minecraft.client.gui.screens.options.OptionsScreen", "net.minecraft.client.gui.screens.OptionsScreen"}, this, mc.options)));
        button(c, mx, my, bx + 120, by + 116, 116, 22, "Salir", 0xE0141420, () -> R26.call(mc, "stop"));

        // Cuenta (arriba a la izquierda): cabeza, nombre y "Cambiar cuenta"
        String name = Accounts.current();
        int aw = Math.max(120, Draw.width(name) + 52);
        boolean ah = Draw.in(mx, my, 8, 8, aw, 34);
        Draw.round(c, 8, 8, aw, 34, 8, ah ? 0xE02A2A3A : 0xC0101016);
        if (!Skins.head(c, name, 13, 13, 24)) {
            Draw.round(c, 13, 13, 24, 24, 5, Config.color());
            Draw.textShadow(c, name.substring(0, 1).toUpperCase(), 23, 21, -1);
        }
        Draw.textShadow(c, name, 44, 14, -1);
        Draw.textShadow(c, "Cambiar cuenta", 44, 27, ah ? Config.color() : 0xFF8A8AA0);
        hits.add(new Hit(8, 8, aw, 34, () -> go(mc, new AccountScreen(this))));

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
        Draw.textShadow(c, "Bonth Client " + gameVersion() + " (v0.2.0)", 8, height - 14, 0xFFB0B0C0);
        String legal = "No afiliado con Mojang ni Microsoft.";
        Draw.textShadow(c, legal, width - Draw.width(legal) - 8, height - 14, 0xFF8A8AA0);
        drawMessage(c, cx, by + 146);

        Notify.render(c, width, height);
        // Entrada suave
        long ms = System.currentTimeMillis() - opened;
        if (ms < 700) c.fill(0, 0, width, height, Draw.alpha(0x000000, (int) (160 * (1 - ms / 700.0))));
    }

    private static void go(Minecraft mc, net.minecraft.client.gui.screens.Screen s) { if (s != null) Bonth26.open(mc, s); }
    private static String gameVersion() { Object v = R26.call(Minecraft.getInstance(), "getLaunchedVersion"); return v == null ? "26.x" : v.toString(); }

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
