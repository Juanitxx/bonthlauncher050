package bonth.client;

import net.minecraft.client.Minecraft;

/** Ping del HUD: el medido por Bonth (PingCore) y, mientras no haya, el del tab. */
public final class Ping {
    private Ping() {}
    private static String address() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getCurrentServer() == null) return null;
        Object ip = R26.field(mc.getCurrentServer(), "ip");
        return ip == null ? null : String.valueOf(ip);
    }
    public static void tick(Minecraft mc) { if (Module.PING.on() || Module.PVPINFO.on()) PingCore.update(address()); }
    public static int ms() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 0;
        String a = address();
        if (a == null) return 0;
        int m = PingCore.ms(a);
        if (m >= 0) return m;
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }
}
