package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;

/** Ping del HUD: el medido por Bonth (PingCore) y, mientras no haya, el del tab. */
public final class Ping {
    private Ping() {}
    private static String address() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player == null || mc.getCurrentServerEntry() == null || mc.isInSingleplayer() ? null : mc.getCurrentServerEntry().address;
    }
    public static void tick(MinecraftClient mc) { if (Module.PING.on() || Module.PVPINFO.on()) PingCore.update(address()); }
    public static int ms() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return 0;
        String a = address();
        if (a == null) return 0;
        int m = PingCore.ms(a);
        if (m >= 0) return m;
        PlayerListEntry e = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return e == null ? 0 : e.getLatency();
    }
}
