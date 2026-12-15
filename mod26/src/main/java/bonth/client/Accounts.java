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
        } catch (Exception e) { System.err.println("[Bonth] Could not read accounts: " + e); }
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

    /** Al cambiar de cuenta hay que rehacer las llaves del chat firmado (1.19+): si no, los servidores premium echan con
     *  "Invalid signature for profile public key" porque se mandaba la llave de la cuenta anterior. Todo por tipos (reflexion),
     *  para que sirva en todas las versiones. */
    public static void refreshKeys(Object mc, Object session, String token, Class<?> keysClass, java.nio.file.Path runDir) {
        try {
            Class<?> apiC = Class.forName("com.mojang.authlib.minecraft.UserApiService");
            Class<?> authC = Class.forName("com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService");
            Object api = apiC.getField("OFFLINE").get(null);
            java.lang.reflect.Field authF = field(mc.getClass(), authC);
            if (authF != null && token != null && token.length() > 20) {
                try { api = authC.getMethod("createUserApiService", String.class).invoke(authF.get(mc), token); } catch (Throwable t) { System.err.println("[Bonth] user api: " + t); }
            }
            java.lang.reflect.Method create = null;
            for (java.lang.reflect.Method m : keysClass.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && p.length == 3 && p[0] == apiC && p[2] == java.nio.file.Path.class && keysClass.isAssignableFrom(m.getReturnType())) create = m;
            }
            if (create == null) { System.err.println("[Bonth] profile keys: no create()"); return; }
            create.setAccessible(true);
            Object keys = create.invoke(null, api, session, runDir);
            java.lang.reflect.Field apiF = field(mc.getClass(), apiC), keysF = field(mc.getClass(), keysClass);
            if (apiF != null) apiF.set(mc, api);
            if (keysF != null) keysF.set(mc, keys);
        } catch (Throwable t) { System.err.println("[Bonth] profile keys: " + t); }
    }
    private static java.lang.reflect.Field field(Class<?> c, Class<?> type) {
        for (; c != null; c = c.getSuperclass())
            for (java.lang.reflect.Field f : c.getDeclaredFields())
                if (f.getType() == type && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); return f; }
        return null;
    }
}
