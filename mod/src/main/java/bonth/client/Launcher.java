package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Comunicacion con Bonth Launcher mediante archivos en la carpeta del juego. */
public class Launcher {
    public record Friend(String name, boolean online, String playing) {}
    public static final List<Friend> FRIENDS = new ArrayList<>();
    public static boolean presence;
    private static long lastRead;

    private static Path file(String name) { return FabricLoader.getInstance().getGameDir().resolve(name); }

    /** Lee bonth-friends.json (lo escribe el launcher); como mucho cada 3 segundos. */
    public static void reloadFriends(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - lastRead < 3000) return;
        lastRead = now;
        try {
            Path f = file("bonth-friends.json");
            if (!Files.exists(f)) return;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            List<Friend> list = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("list")) {
                JsonObject u = e.getAsJsonObject();
                String playing = u.has("playing") && !u.get("playing").isJsonNull() ? u.get("playing").getAsString() : null;
                list.add(new Friend(u.get("name").getAsString(), u.get("online").getAsBoolean(), playing));
            }
            FRIENDS.clear(); FRIENDS.addAll(list);
            presence = o.has("presence") && o.get("presence").getAsBoolean();
        } catch (Exception e) { System.err.println("[Bonth] No se pudieron leer los amigos: " + e); }
    }

    /** Pide algo al launcher (agregar cuenta, agregar amigo...). Solo funciona si el juego se abrio desde Bonth Launcher. */
    public static void request(JsonObject req) {
        try {
            Path f = file("bonth-request.json");
            JsonArray arr = Files.exists(f) ? JsonParser.parseString(Files.readString(f)).getAsJsonArray() : new JsonArray();
            arr.add(req);
            Files.writeString(f, arr.toString());
        } catch (Exception e) { System.err.println("[Bonth] No se pudo enviar el pedido: " + e); }
    }

    public static void request(String type, String key, String value) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        if (key != null) o.addProperty(key, value);
        request(o);
    }

    public static boolean linked() { return Files.exists(file("bonth-accounts.json")); }
}
