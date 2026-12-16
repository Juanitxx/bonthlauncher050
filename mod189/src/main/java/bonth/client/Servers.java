package bonth.client;

import net.minecraft.client.Minecraft;

/** Servidores con reglas propias: en Hypixel el free look no esta permitido, asi que se apaga solo. */
public final class Servers {
    private Servers() {}
    public static String address(Minecraft mc) {
        try { return mc.getCurrentServerData() == null ? "" : mc.getCurrentServerData().serverIP.toLowerCase(); } catch (Throwable t) { return ""; }
    }
    public static boolean hypixel(Minecraft mc) { String a = address(mc); return a.contains("hypixel.net") || a.contains("hypixel.io"); }

    private static String lastStatus;
    private static int statusTick;
    /** Para Discord: el launcher lee bonth-status.json y muestra "Jugando <servidor>". Solo se escribe si cambia. */
    public static void status(Minecraft mc) {
        if (++statusTick % 40 != 1) return;
        String a = mc.theWorld == null ? "" : address(mc).replaceAll("[\\\\\"]", "");
        boolean single = mc.theWorld != null && mc.isSingleplayer();
        String json = "{\"server\":\"" + a + "\",\"single\":" + single + ",\"menu\":" + (mc.theWorld == null) + "}";
        if (json.equals(lastStatus)) return;
        lastStatus = json;
        try { java.nio.file.Files.write(new java.io.File(mc.mcDataDir, "bonth-status.json").toPath(), json.getBytes(java.nio.charset.StandardCharsets.UTF_8)); } catch (Throwable ignored) { }
    }
}
