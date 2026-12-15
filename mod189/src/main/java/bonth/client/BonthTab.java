package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiIngame;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;

/** Lista de jugadores (TAB) de Minecraft con la B de Bonth antes del nombre de quienes usan Bonth Client. */
public class BonthTab extends GuiPlayerTabOverlay {
    private final Minecraft mc;

    public BonthTab(Minecraft mc, GuiIngame gui) { super(mc, gui); this.mc = mc; }

    private static boolean bonth(NetworkPlayerInfo info) { return info != null && Looks.usesBonth(info.getGameProfile().getName()); }

    @Override
    public String getPlayerName(NetworkPlayerInfo info) {
        String s = super.getPlayerName(info);
        if (info != null && Module.NICKHIDER.on() && info.getGameProfile().getName().equalsIgnoreCase(Badge.self())) s = Badge.hide(s);
        if (!bonth(info)) return s;
        return (Plus.months(info.getGameProfile().getName()) > 0 ? "     " : "   ") + s; // hueco para la B (y el + de Bonth+)
    }

    /** Minecraft llama a esto en cada fila con su posicion: ahi se dibuja la B, en el hueco que deja el nombre. */
    @Override
    protected void drawPing(int width, int x, int y, NetworkPlayerInfo info) {
        super.drawPing(width, x, y, info);
        if (!bonth(info)) return;
        boolean heads = mc.isIntegratedServerRunning() || (mc.getNetHandler() != null && mc.getNetHandler().getNetworkManager().getIsencrypted());
        int bx = x + (heads ? 9 : 0);
        Draw.image(Draw.BADGE, bx, y, 8, 8);
        int pm = Plus.months(info.getGameProfile().getName());
        if (pm > 0) mc.fontRendererObj.drawStringWithShadow("\u00a7l+", bx + 9, y, 0xFF000000 | Plus.color(pm));
    }

    private static boolean installed;

    /** Cambia la lista de Minecraft por esta (una vez, cuando ya existe el HUD del juego). */
    public static void install(Minecraft mc) {
        if (installed || mc.ingameGUI == null) return;
        installed = true;
        try {
            for (java.lang.reflect.Field f : GuiIngame.class.getDeclaredFields()) {
                if (f.getType() == GuiPlayerTabOverlay.class) { f.setAccessible(true); f.set(mc.ingameGUI, new BonthTab(mc, mc.ingameGUI)); }
            }
        } catch (Throwable t) { System.err.println("[Bonth] Could not install tab list: " + t); }
    }
}
