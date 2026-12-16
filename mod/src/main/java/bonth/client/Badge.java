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
                .exceptionally(e -> { System.err.println("[Bonth] Could not read list: " + e); return null; });
    }

    /** Nombre falso que se muestra en vez del tuyo (Nick Hider). Si no escribiste uno, sale "Jugador" / "Player" / "Jogador" segun el idioma. */
    public static String nick() {
        String n = Config.data.nick == null ? "" : Config.data.nick.trim();
        if (n.isEmpty() || n.equals("Jugador") || n.equals("Player") || n.equals("Jogador")) return new String[]{"Jugador", "Player", "Jogador"}[Math.max(0, Math.min(2, Tr.lang()))];
        return n;
    }

    /** Busca sin crear textos nuevos (antes se pasaban a minusculas los dos en cada llamada). */
    private static boolean containsIgnoreCase(String s, String what) {
        int n = what.length();
        for (int i = 0, last = s.length() - n; i <= last; i++) if (s.regionMatches(true, i, what, 0, n)) return true;
        return false;
    }

    private static String patFor;
    private static java.util.regex.Pattern pat;
    /** El patron del nombre propio se compila una sola vez (hide se llama por cada mensaje y cada jugador de la lista, en cada cuadro). */
    private static java.util.regex.Pattern pattern(String self) {
        if (!self.equals(patFor)) { pat = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(self), java.util.regex.Pattern.CASE_INSENSITIVE); patFor = self; }
        return pat;
    }

    /** Cambia tu nombre real por el falso dentro de cualquier texto (chat, tab, mensajes), conservando colores y clics. */
    public static Text hide(Text t) {
        if (t == null || !Module.NICKHIDER.on()) return t;
        String self = MinecraftClient.getInstance().getSession().getUsername();
        if (self == null || self.isEmpty() || !containsIgnoreCase(t.getString(), self)) return t;
        java.util.regex.Pattern p = pattern(self);
        String fake = java.util.regex.Matcher.quoteReplacement(nick());
        net.minecraft.text.MutableText out = Text.literal("");
        t.visit((style, s) -> { out.append(Text.literal(p.matcher(s).replaceAll(fake)).setStyle(style)); return java.util.Optional.empty(); }, net.minecraft.text.Style.EMPTY);
        return out;
    }

    public static Text add(String name, Text original) {
        String self = MinecraftClient.getInstance().getSession().getUsername();
        if (Module.NICKHIDER.on() && name.equalsIgnoreCase(self)) return Text.literal(nick());
        // Primero lo barato (con mucha gente esto se llama miles de veces por segundo): si no es de Bonth, no se toca el texto
        String low = name.toLowerCase();
        Looks.Remote rm = Looks.REMOTE.get(low);
        if (!name.equalsIgnoreCase(self) && !USERS.contains(low) && !(rm != null && rm.bonth)) return original;
        if (original != null) { String os = original.getString(); if (os.startsWith("\uE000") || os.startsWith("\uE002")) return original; }
        // Bonth+: el + va pegado arriba a la derecha del circulo (lo corta), del color de su mes: es un solo logo
        int pm = Plus.months(name);
        net.minecraft.text.MutableText out = Text.empty();
        if (pm > 0) {
            final int col = Plus.color(pm);
            out.append(Text.literal("\uE002").styled(s -> Compat.font(s, "bonthclient:badge").withColor(col)));
            out.append(Text.literal("\uE003").styled(s -> Compat.font(s, "bonthclient:badge")));
            out.append(Text.literal("\uE001").styled(s -> Compat.font(s, "bonthclient:badge").withColor(Formatting.WHITE)));
        } else out.append(Text.literal("\uE000").styled(s -> Compat.font(s, "bonthclient:badge").withColor(Formatting.WHITE)));
        return out.append(" ").append(original);
    }
}
