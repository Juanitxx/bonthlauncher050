package bonth.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Habla con el servidor de Bonth (el mismo de los amigos) para ver los cosmeticos y emotes de otros jugadores de Bonth. */
public class Cloud {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private static volatile boolean busy;
    private static int ticks, reload;

    public static void sendEmote(String id) {
        if (Looks.url.isEmpty() || Looks.token.isEmpty()) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        try {
            HTTP.sendAsync(HttpRequest.newBuilder(URI.create(Looks.url + "/emote")).timeout(Duration.ofSeconds(5)).header("Content-Type", "application/json").header("Authorization", "Bearer " + Looks.token)
                .POST(HttpRequest.BodyPublishers.ofString(o.toString())).build(), HttpResponse.BodyHandlers.discarding());
        } catch (Exception ignored) {}
    }

    /** Cada ~2 segundos pregunta por los jugadores que tengo cerca. */
    public static void tick(MinecraftClient mc) {
        if (++reload % 200 == 0) Looks.reloadIfChanged();
        if (Looks.url.isEmpty() || mc.world == null || mc.player == null || busy || ++ticks % 40 != 0) return;
        List<String> names = new ArrayList<>(), have = new ArrayList<>();
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        // Cada ~10 s tambien se pregunta por todos los de la lista de jugadores (para ponerles la B aunque esten lejos).
        if (ticks % 200 == 0 && mc.getNetworkHandler() != null) {
            for (net.minecraft.client.network.PlayerListEntry e : mc.getNetworkHandler().getPlayerList()) {
                String n = Compat.profileName(e);
                if (n != null && n.matches("[A-Za-z0-9_]{3,16}") && !n.equalsIgnoreCase(mc.player.getName().getString()) && names.size() < 200 && seen.add(n)) names.add(n);
            }
        }
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            String n = p.getName().getString();
            if (!n.matches("[A-Za-z0-9_]{3,16}") || names.size() >= 200) continue;
            if (seen.add(n)) names.add(n);
            Looks.Remote r = Looks.REMOTE.get(n.toLowerCase());
            if (r != null && r.look != null) have.add(n.toLowerCase() + ":" + r.version);
        }
        // Tu propio nombre tambien (cada ~10 s): asi el servidor dice si tienes Bonth+ aunque el launcher no lo haya pasado
        if (ticks % 200 == 0) { try { String me = mc.getSession().getUsername(); if (me != null && me.matches("[A-Za-z0-9_]{3,16}") && seen.add(me)) names.add(me); } catch (Throwable t) { } }
        if (names.isEmpty()) return;
        busy = true;
        try {
            URI uri = URI.create(Looks.url + "/players?names=" + String.join(",", names) + "&have=" + String.join(",", have));
            HTTP.sendAsync(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5)).GET().build(), HttpResponse.BodyHandlers.ofString())
                .thenAccept(r -> { try { if (r.statusCode() == 200) handle(r.body(), names); } finally { busy = false; } })
                .exceptionally(e -> { busy = false; return null; });
        } catch (Exception e) { busy = false; }
    }

    private static void handle(String body, List<String> asked) {
        try {
            JsonObject players = JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("players");
            long now = System.currentTimeMillis();
            for (String n : asked) {
                String key = n.toLowerCase(Locale.ROOT);
                JsonElement pe = players.get(key);
                Looks.Remote r = Looks.REMOTE.computeIfAbsent(key, k -> new Looks.Remote());
                if (pe == null || !pe.isJsonObject()) { r.emoteId = null; r.bonth = false; r.plus = 0; continue; }
                JsonObject p = pe.getAsJsonObject();
                r.bonth = true;
                r.plus = p.has("plus") ? p.get("plus").getAsInt() : 0;
                if (p.has("look") && p.get("look").isJsonObject()) { Look nl = Look.parse(p.getAsJsonObject("look")); nl.parts(); r.look = nl; r.version = p.get("v").getAsInt(); }
                JsonElement em = p.get("emote");
                if (em != null && em.isJsonObject()) { String eid = em.getAsJsonObject().get("id").getAsString(); int vi = eid.indexOf('~'); r.emoteVar = 0; if (vi > 0) { try { r.emoteVar = Integer.parseInt(eid.substring(vi + 1)); } catch (Exception ignored) {} eid = eid.substring(0, vi); } r.emoteId = eid; r.emoteStart = now - em.getAsJsonObject().get("age").getAsLong(); }
                else r.emoteId = null;
            }
        } catch (Exception e) { System.err.println("[Bonth] Invalid server response: " + e); }
    }
}
