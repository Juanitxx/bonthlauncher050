package bonth.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mi look (bonth-look.json, lo escribe el launcher) y el de los demas jugadores de Bonth (llega por el servidor). */
public class Looks {
    public static class Remote {
        public volatile Look look;
        /** Usa Bonth (lo dice el servidor): muestra la B en la lista de jugadores y sobre el nombre. */
        public volatile boolean bonth;
        public volatile int version;
        public volatile String emoteId;
        public volatile long emoteStart;
    }

    public static Look mine = new Look();
    public static String myName = "";
    public static String url = "";
    public static String token = "";
    private static long loadedAt;
    private static final Map<java.util.UUID, String> KEYS = new ConcurrentHashMap<>();
    public static final Map<String, Remote> REMOTE = new ConcurrentHashMap<>();

    public static void loadMine() {
        Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-look.json");
        try {
            if (!Files.exists(f)) return;
            loadedAt = Files.getLastModifiedTime(f).toMillis();
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            myName = o.has("name") && !o.get("name").isJsonNull() ? o.get("name").getAsString() : "";
            String u = o.has("url") && !o.get("url").isJsonNull() ? o.get("url").getAsString().trim() : "";
            url = u.startsWith("http://") || u.startsWith("https://") ? u.replaceAll("/+$", "") : "";
            token = o.has("token") && !o.get("token").isJsonNull() ? o.get("token").getAsString() : "";
            mine = Look.parse(o.getAsJsonObject("look"));
        } catch (Exception e) { System.err.println("[Bonth] No se pudo leer bonth-look.json: " + e); }
    }

    /** El launcher termina de iniciar sesion en el servidor despues de abrir el juego: si el archivo cambio, se vuelve a leer. */
    public static void reloadIfChanged() {
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-look.json");
            if (Files.exists(f) && Files.getLastModifiedTime(f).toMillis() != loadedAt) loadMine();
        } catch (Exception ignored) {}
    }

    /** Lo que se dibuja en este jugador, respetando las opciones de Ajustes (accesorios propios / de otros). */
    public static Look accessories(AbstractClientPlayerEntity p) {
        boolean me = p == MinecraftClient.getInstance().player;
        if (me ? !Config.data.ownAcc : !Config.data.othersAcc) return null;
        return forPlayer(p);
    }

    public static Look forPlayer(AbstractClientPlayerEntity p) {
        if (p == MinecraftClient.getInstance().player) return mine;
        String key = KEYS.get(p.getUuid());
        if (key == null) { key = p.getName().getString().toLowerCase(); if (KEYS.size() > 600) KEYS.clear(); KEYS.put(p.getUuid(), key); }
        Remote r = REMOTE.get(key);
        return r == null ? null : r.look;
    }
}
