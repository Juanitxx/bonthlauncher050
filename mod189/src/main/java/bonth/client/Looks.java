package bonth.client;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import java.io.File;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Mi look (bonth-look.json, lo escribe el launcher) y el de los demas jugadores de Bonth (llega por el servidor). */
public class Looks {
    public static class Remote {
        public volatile Look look;
        public volatile boolean bonth;
        /** Meses de Bonth+ (0 = no tiene). */
        public volatile int plus;
        public volatile int version;
        public volatile String emoteId;
        /** Variante del emote que le toco (Rock Paper Scissors: 0 piedra, 1 papel, 2 tijeras). */
        public volatile int emoteVar;
        public volatile long emoteStart;
    }

    public static volatile Look mine = new Look();
    public static String myName = "";
    /** Mis meses de Bonth+ (lo escribe el launcher en bonth-look.json; 0 = no tengo). */
    public static volatile int myPlus;
    public static String url = "";
    public static String token = "";
    private static long loadedAt;
    public static final Map<String, Remote> REMOTE = new ConcurrentHashMap<String, Remote>();
    private static volatile boolean loading;

    private static File file() { return Files2.game("bonth-look.json"); }

    public static void loadMine() {
        File f = file();
        try {
            if (!f.exists()) return;
            loadedAt = f.lastModified();
            JsonObject o = Config.json(f);
            if (o == null) return;
            myName = o.has("name") && !o.get("name").isJsonNull() ? o.get("name").getAsString() : "";
            myPlus = o.has("plus") && o.get("plus").isJsonPrimitive() ? o.get("plus").getAsInt() : 0;
            String u = o.has("url") && !o.get("url").isJsonNull() ? o.get("url").getAsString().trim() : "";
            url = u.startsWith("http://") || u.startsWith("https://") ? u.replaceAll("/+$", "") : "";
            token = o.has("token") && !o.get("token").isJsonNull() ? o.get("token").getAsString() : "";
            Look l = Look.parse(o.getAsJsonObject("look"));
            l.parts();
            mine = l;
        } catch (Exception e) { System.err.println("[Bonth] Could not read bonth-look.json: " + e); }
    }

    /** Si el launcher reescribio el archivo (equipaste algo), se vuelve a leer en otro hilo. */
    public static void reloadIfChanged() {
        File f = file();
        if (f.exists() && f.lastModified() != loadedAt && !loading) {
            loading = true;
            Thread t = new Thread(new Runnable() { public void run() { try { loadMine(); } finally { loading = false; } } }, "Bonth-look");
            t.setDaemon(true);
            t.start();
        }
    }

    public static boolean isMe(AbstractClientPlayer p) { return p == Minecraft.getMinecraft().thePlayer; }

    /** Lo que se dibuja en este jugador, respetando los ajustes (accesorios propios / de otros). */
    public static Look accessories(AbstractClientPlayer p) {
        boolean me = isMe(p);
        if (me ? !Config.data.ownAcc : !Config.data.othersAcc) return null;
        return forPlayer(p);
    }

    public static Look forPlayer(AbstractClientPlayer p) {
        if (isMe(p)) return mine;
        Remote r = REMOTE.get(p.getName().toLowerCase());
        return r == null ? null : r.look;
    }

    /** Usa Bonth (para la B al lado del nombre y en el tab). */
    public static boolean usesBonth(String name) {
        if (name == null) return false;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.getSession() != null && name.equalsIgnoreCase(mc.getSession().getUsername())) return true;
        Remote r = REMOTE.get(name.toLowerCase());
        return r != null && r.bonth;
    }
}
