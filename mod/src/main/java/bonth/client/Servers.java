package bonth.client;

import net.minecraft.client.MinecraftClient;

/** Servidores con reglas propias: en Hypixel el free look no esta permitido, asi que se apaga solo. */
public final class Servers {
    private Servers() {}
    public static String address(MinecraftClient mc) {
        try { return mc.getCurrentServerEntry() == null ? "" : mc.getCurrentServerEntry().address.toLowerCase(); } catch (Throwable t) { return ""; }
    }
    public static boolean hypixel(MinecraftClient mc) { String a = address(mc); return a.contains("hypixel.net") || a.contains("hypixel.io"); }

    private static String lastStatus;
    private static int statusTick;
    /** Para Discord: el launcher lee bonth-status.json y muestra "Jugando <servidor>". Solo se escribe si cambia. */
    public static void status(MinecraftClient mc) {
        if (++statusTick % 40 != 1) return;
        String a = mc.world == null ? "" : address(mc).replaceAll("[\\\\\"]", "");
        boolean single = mc.world != null && mc.isInSingleplayer();
        String json = "{\"server\":\"" + a + "\",\"single\":" + single + ",\"menu\":" + (mc.world == null) + "}";
        if (json.equals(lastStatus)) return;
        lastStatus = json;
        try { java.nio.file.Files.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("bonth-status.json"), json); } catch (Throwable ignored) { }
    }
}
