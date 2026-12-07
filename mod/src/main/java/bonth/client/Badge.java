package bonth.client;

import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Insignia B para quienes estan en la lista de usuarios de Bonth. */
public class Badge {
    /** Pega aqui el enlace "Raw" de tu bonth-users.json (repositorio publico). */
    private static final String USERS_URL = "";
    private static final Set<String> USERS = ConcurrentHashMap.newKeySet();

    public static void load() {
        if (USERS_URL.isEmpty()) return;
        HttpClient.newHttpClient()
                .sendAsync(HttpRequest.newBuilder(URI.create(USERS_URL)).build(), HttpResponse.BodyHandlers.ofString())
                .thenAccept(r -> {
                    if (r.statusCode() != 200) return;
                    for (var e : JsonParser.parseString(r.body()).getAsJsonArray()) USERS.add(e.getAsString().toLowerCase());
                })
                .exceptionally(e -> { System.err.println("[Bonth] No se pudo leer la lista: " + e); return null; });
    }

    public static Text add(String name, Text original) {
        String self = MinecraftClient.getInstance().getSession().getUsername();
        if (Module.NICKHIDER.on() && name.equalsIgnoreCase(self)) return Text.literal("Jugador");
        Looks.Remote rm = Looks.REMOTE.get(name.toLowerCase());
        if (!name.equalsIgnoreCase(self) && !USERS.contains(name.toLowerCase()) && !(rm != null && rm.bonth)) return original;
        Text icon = Text.literal("\uE000").styled(s -> Compat.font(s, "bonthclient:badge").withColor(Formatting.WHITE));
        return Text.empty().append(icon).append(" ").append(original);
    }
}
