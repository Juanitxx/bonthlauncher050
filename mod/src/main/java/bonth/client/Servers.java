package bonth.client;

import net.minecraft.client.MinecraftClient;

/** Servidores con reglas propias: en Hypixel el free look no esta permitido, asi que se apaga solo. */
public final class Servers {
    private Servers() {}
    public static String address(MinecraftClient mc) {
        try { return mc.getCurrentServerEntry() == null ? "" : mc.getCurrentServerEntry().address.toLowerCase(); } catch (Throwable t) { return ""; }
    }
    public static boolean hypixel(MinecraftClient mc) { String a = address(mc); return a.contains("hypixel.net") || a.contains("hypixel.io"); }
}
