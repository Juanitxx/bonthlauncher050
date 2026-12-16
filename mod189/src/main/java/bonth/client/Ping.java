package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;

/** Ping del HUD: el medido por Bonth (PingCore) y, mientras no haya, el del tab. */
public final class Ping {
    private Ping() {}
    private static String address() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.thePlayer == null || mc.getCurrentServerData() == null || mc.isSingleplayer() ? null : mc.getCurrentServerData().serverIP;
    }
    public static void tick(Minecraft mc) { if (Module.PING.on() || Module.PVPINFO.on()) PingCore.update(address()); }
    public static int ms() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return 0;
        String a = address();
        if (a == null) return 0;
        int m = PingCore.ms(a);
        if (m >= 0) return m;
        NetworkPlayerInfo e = mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        return e == null ? 0 : e.getResponseTime();
    }
}
