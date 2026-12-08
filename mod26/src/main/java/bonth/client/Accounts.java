package bonth.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Cuentas que el launcher deja en bonth-accounts.json para poder cambiar sin cerrar el juego. */
public class Accounts {
    public record Acc(String name, String uuid, String token) {}
    public static final List<Acc> LIST = new ArrayList<>();

    public static void load() {
        List<Acc> fresh = new ArrayList<>();
        Path file = FabricLoader.getInstance().getGameDir().resolve("bonth-accounts.json");
        try {
            if (Files.exists(file)) {
                for (JsonElement e : JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("accounts")) {
                    var o = e.getAsJsonObject();
                    fresh.add(new Acc(o.get("name").getAsString(), o.get("uuid").getAsString(), o.get("token").getAsString()));
                }
            }
            LIST.clear(); LIST.addAll(fresh);
        } catch (Exception e) { System.err.println("[Bonth] No se pudieron leer las cuentas: " + e); }
    }

    public static String current() { return user(); }

    /** Nombre de la cuenta en uso (Minecraft.getUser().getName()). */
    private static String userCache = "";
    private static long userAt;
    /** Se consulta por reflexion como mucho una vez cada 2 s (Badge lo pide por cada jugador y cuadro). */
    public static String user() {
        long now = System.currentTimeMillis();
        if (now - userAt < 2000 && !userCache.isEmpty()) return userCache;
        Object u = R26.call(Minecraft.getInstance(), "getUser"); Object n = R26.call(u, "getName");
        userAt = now; userCache = n == null ? "" : n.toString();
        return userCache;
    }

    public static void switchTo(Acc a) {
        UUID id = UUID.fromString(a.uuid.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
        Compat.setSession(a.name, id, a.token);
        userAt = 0;
    }
}
