package bonth.client;

import net.minecraft.client.Minecraft;

/** Servidores con reglas propias: en Hypixel el free look no esta permitido, asi que se apaga solo. */
public final class Servers {
    private Servers() {}
    public static String address(Minecraft mc) {
        try { return mc.getCurrentServerData() == null ? "" : mc.getCurrentServerData().serverIP.toLowerCase(); } catch (Throwable t) { return ""; }
    }
    public static boolean hypixel(Minecraft mc) { String a = address(mc); return a.contains("hypixel.net") || a.contains("hypixel.io"); }
}
