package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;

/** Pedidos al launcher (equipar, rueda de emotes...) mediante bonth-request.json en la carpeta del juego. */
public final class Launcher {
    private Launcher() {}
    public static void request(JsonObject req) {
        try {
            File f = Files2.game("bonth-request.json");
            JsonArray arr = f.exists() ? new JsonParser().parse(Files2.read(f)).getAsJsonArray() : new JsonArray();
            arr.add(req);
            Files2.write(f, arr.toString());
        } catch (Exception e) { System.err.println("[Bonth] Could not send request: " + e); }
    }

    public static void request(String type, String key, String value) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        if (key != null) o.addProperty(key, value);
        request(o);
    }
}
