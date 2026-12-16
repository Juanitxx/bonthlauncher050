package bonth.client;

import net.minecraft.client.Minecraft;

/** Servidores con reglas propias: en Hypixel el free look no esta permitido, asi que se apaga solo. */
public final class Servers {
    private Servers() {}
    public static String address(Minecraft mc) {
        try { Object ip = R26.field(mc.getCurrentServer(), "ip"); return ip == null ? "" : String.valueOf(ip).toLowerCase(); } catch (Throwable t) { return ""; }
    }
    public static boolean hypixel(Minecraft mc) { String a = address(mc); return a.contains("hypixel.net") || a.contains("hypixel.io"); }

    private static String lastStatus;
    private static int statusTick;
    /** Para Discord: el launcher lee bonth-status.json y muestra "Jugando <servidor>". Solo se escribe si cambia. */
    public static void status(Minecraft mc) {
        if (++statusTick % 40 != 1) return;
        String a = mc.level == null ? "" : address(mc).replaceAll("[\\\\\"]", "");
        boolean single = mc.level != null && Boolean.TRUE.equals(R26.call(mc, "hasSingleplayerServer"));
        String json = "{\"server\":\"" + a + "\",\"single\":" + single + ",\"menu\":" + (mc.level == null) + "}";
        if (json.equals(lastStatus)) return;
        lastStatus = json;
        try { java.nio.file.Files.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("bonth-status.json"), json); } catch (Throwable ignored) { }
    }
}
