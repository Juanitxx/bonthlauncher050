package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Amigos y mensajes de Bonth Client dentro del juego: habla con el servidor (/social/*) con la sesion que deja el launcher. */
public final class Social {
    public static final class Friend {
        public final String name, playing, lastMsg; public final boolean online, lastMine; public final long last; public final int unread;
        Friend(String name, boolean online, String playing, long last, int unread, String lastMsg, boolean lastMine) { this.name = name; this.online = online; this.playing = playing; this.last = last; this.unread = unread; this.lastMsg = lastMsg; this.lastMine = lastMine; }
    }
    public static final class Msg {
        public final String text, from; public final long at; public final boolean mine, system;
        Msg(String t, long a, boolean m) { this(t, a, m, "", false); }
        Msg(String t, long a, boolean m, String f, boolean s) { text = t; at = a; mine = m; from = f == null ? "" : f; system = s; }
    }
    /** Grupo de chat. */
    public static final class Group {
        public final String id, name, owner, lastMsg, lastFrom; public final List<String> members; public final int unread; public final boolean lastMine; public final long lastAt;
        Group(String id, String name, String owner, List<String> members, int unread, String lastMsg, String lastFrom, boolean lastMine, long lastAt) { this.id = id; this.name = name == null ? "" : name; this.owner = owner; this.members = members; this.unread = unread; this.lastMsg = lastMsg; this.lastFrom = lastFrom == null ? "" : lastFrom; this.lastMine = lastMine; this.lastAt = lastAt; }
    }
    public static volatile List<Group> groups = new ArrayList<Group>();

    public static volatile List<Friend> friends = new ArrayList<Friend>();
    public static volatile List<String> incoming = new ArrayList<String>(), outgoing = new ArrayList<String>();
    public static volatile int online;
    public static volatile boolean loaded, busy;
    public static volatile String error = "";
    public static volatile long lastLoad;
    private Social() {}

    public static boolean ready() { return !Looks.url.isEmpty() && !Looks.token.isEmpty(); }

    private static void call(final String act, final JsonObject body, final Consumer<JsonObject> ok) {
        if (!ready()) { error = "Abre el juego desde Bonth Client para usar amigos."; return; }
        Http.POOL.submit(new Runnable() { public void run() {
            JsonObject o;
            try {
                Object[] r = Http.send("POST", Looks.url + "/social/" + act, body == null ? "{}" : body.toString(), Looks.token);
                try { o = new JsonParser().parse((String) r[1]).getAsJsonObject(); } catch (Exception e) { o = new JsonObject(); o.addProperty("error", "respuesta invalida"); }
                if ((Integer) r[0] == 401) o.addProperty("error", "La sesion vencio: vuelve a abrir el juego desde el launcher.");
            } catch (Exception e) { o = new JsonObject(); o.addProperty("error", "Sin conexion con el servidor"); }
            final JsonObject res = o;
            Minecraft.getMinecraft().addScheduledTask(new Runnable() { public void run() {
                error = res.has("error") ? res.get("error").getAsString() : "";
                if (ok != null) ok.accept(res);
            } });
        } });
    }

    private static JsonObject body(String k, String v) { JsonObject o = new JsonObject(); o.addProperty(k, v); return o; }
    private static String str(JsonObject o, String k) { JsonElement e = o.get(k); return e == null || e.isJsonNull() ? null : e.getAsString(); }
    private static List<String> names(JsonObject o, String k) {
        List<String> out = new ArrayList<String>();
        if (o.has(k) && o.get(k).isJsonArray()) for (JsonElement e : o.getAsJsonArray(k)) out.add(e.getAsString());
        return out;
    }

    public static void refresh() {
        if (busy) return;
        busy = true;
        call("list", null, new Consumer<JsonObject>() { public void accept(JsonObject o) {
            busy = false; lastLoad = System.currentTimeMillis();
            if (o.has("error")) return;
            List<Friend> fs = new ArrayList<Friend>();
            int on = 0;
            if (o.has("friends") && o.get("friends").isJsonArray()) for (JsonElement e : o.getAsJsonArray("friends")) {
                JsonObject f = e.getAsJsonObject();
                JsonObject lm = f.has("lastMsg") && f.get("lastMsg").isJsonObject() ? f.getAsJsonObject("lastMsg") : null;
                Friend fr = new Friend(str(f, "name"), f.has("online") && f.get("online").getAsBoolean(), str(f, "playing"),
                    f.has("last") && !f.get("last").isJsonNull() ? f.get("last").getAsLong() : 0, f.has("unread") ? f.get("unread").getAsInt() : 0,
                    lm == null ? null : str(lm, "text"), lm != null && lm.has("mine") && lm.get("mine").getAsBoolean());
                if (fr.online) on++;
                fs.add(fr);
            }
            Collections.sort(fs, new Comparator<Friend>() { public int compare(Friend a, Friend b) { return a.online != b.online ? (a.online ? -1 : 1) : a.name.compareToIgnoreCase(b.name); } });
            friends = fs; incoming = names(o, "incoming"); outgoing = names(o, "outgoing");
            List<Group> gs = new ArrayList<Group>();
            if (o.has("groups") && o.get("groups").isJsonArray()) for (JsonElement e : o.getAsJsonArray("groups")) {
                JsonObject g = e.getAsJsonObject();
                JsonObject lm = g.has("lastMsg") && g.get("lastMsg").isJsonObject() ? g.getAsJsonObject("lastMsg") : null;
                gs.add(new Group(str(g, "id"), str(g, "name"), str(g, "owner"), names(g, "members"), g.has("unread") ? g.get("unread").getAsInt() : 0,
                    lm == null ? null : str(lm, "text"), lm == null ? "" : str(lm, "from"), lm != null && lm.has("mine") && lm.get("mine").getAsBoolean(), lm != null && lm.has("at") ? lm.get("at").getAsLong() : 0));
            }
            Collections.sort(gs, new Comparator<Group>() { public int compare(Group a, Group b) { return Long.compare(b.lastAt, a.lastAt); } });
            groups = gs;
            online = o.has("online") ? o.get("online").getAsInt() : on;
            loaded = true;
        } });
        Http.POOL.submit(new Runnable() { public void run() { try { Thread.sleep(9000); } catch (InterruptedException ignored) {} busy = false; } });
    }

    public static void history(String name, final Consumer<List<Msg>> done) {
        call("history", body("name", name), new Consumer<JsonObject>() { public void accept(JsonObject o) {
            List<Msg> out = new ArrayList<Msg>();
            if (o.has("messages") && o.get("messages").isJsonArray()) for (JsonElement e : (JsonArray) o.get("messages")) {
                JsonObject m = e.getAsJsonObject();
                out.add(new Msg(str(m, "text"), m.has("at") ? m.get("at").getAsLong() : 0, m.has("mine") && m.get("mine").getAsBoolean()));
            }
            done.accept(out);
        } });
    }

    public static void send(String name, String text, final Runnable done) {
        JsonObject b = body("name", name); b.addProperty("text", text);
        call("send", b, new Consumer<JsonObject>() { public void accept(JsonObject o) { if (done != null) done.run(); } });
    }

    public static void act(String act, String name, final Consumer<JsonObject> done) {
        call(act, body("name", name), new Consumer<JsonObject>() { public void accept(JsonObject o) { refresh(); if (done != null) done.accept(o); } });
    }

    public static int unread() { int n = incoming.size(); for (Friend f : friends) n += f.unread; for (Group g : groups) n += g.unread; return n; }

    public static void groupHistory(String id, final Consumer<List<Msg>> done) {
        call("group-history", body("id", id), new Consumer<JsonObject>() { public void accept(JsonObject o) {
            List<Msg> out = new ArrayList<Msg>();
            if (o.has("messages") && o.get("messages").isJsonArray()) for (JsonElement e : (JsonArray) o.get("messages")) {
                JsonObject m = e.getAsJsonObject();
                out.add(new Msg(str(m, "text"), m.has("at") ? m.get("at").getAsLong() : 0, m.has("mine") && m.get("mine").getAsBoolean(), str(m, "from"), m.has("system") && m.get("system").getAsBoolean()));
            }
            done.accept(out);
        } });
    }

    /** group-create / group-send / group-add / group-leave / group-rename. */
    public static void group(String act, JsonObject b, final Consumer<JsonObject> done) {
        call(act, b, new Consumer<JsonObject>() { public void accept(JsonObject o) { refresh(); if (done != null) done.accept(o); } });
    }

    public static String ago(long at) {
        if (at <= 0) return "";
        long m = Math.max(1, (System.currentTimeMillis() - at) / 60000);
        String h = Tr.t("hace");
        return (m < 60 ? h + " " + m + " min" : m < 1440 ? h + " " + (m / 60) + " h" : h + " " + (m / 1440) + " d").trim();
    }

    public static String nice(String e) {
        if (e == null) return "";
        if (e.equals("no usa Bonth Client")) return "Ese jugador no usa Bonth Client todavia.";
        if (e.equals("ya son amigos")) return "Ya son amigos.";
        if (e.equals("nombre invalido")) return "Nombre no valido.";
        if (e.equals("vas muy rapido") || e.equals("demasiado rapido")) return "Vas muy rapido, espera un momento.";
        return e;
    }
}
