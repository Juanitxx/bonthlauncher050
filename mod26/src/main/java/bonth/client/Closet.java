package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lo que tiene tu cuenta: cosmeticos y emotes disponibles (bonth-closet.json, lo escribe Bonth Client). Equipar desde el juego se pide al launcher. */
public class Closet {
    public record Slot(String id, String name) {}
    public record Item(String id, String slot, String name, String cat, boolean locked, boolean plus) {}
    public record Cat(String id, String name, String slot) {}
    public static final List<Cat> CATS = new ArrayList<>();
    public record Emo(String id, String name, Look.Emote anim, String cat, boolean locked) {}
    public static final List<Cat> EMOTE_CATS = new ArrayList<>();
    public static final List<Slot> SLOTS = new ArrayList<>();
    public static final List<Item> ITEMS = new ArrayList<>();
    public static final List<Emo> EMOTES = new ArrayList<>();
    public static final Map<String, String> EQUIPPED = new LinkedHashMap<>();
    public static final List<String> WHEEL = new ArrayList<>();
    /** Los 8 espacios de la rueda; vacio = sin emote. */
    public static final String[] SLOTS8 = new String[16];
    /** Espacios de la rueda: 8, o 16 con Bonth+ (lo dice el launcher en bonth-closet.json). */
    public static int MAX = 8;
    static { java.util.Arrays.fill(SLOTS8, ""); }
    private static long loadedAt;

    private static Path file() { return FabricLoader.getInstance().getGameDir().resolve("bonth-closet.json"); }

    private static long checkedAt;
    public static void reloadIfChanged() {
        // las pantallas lo llaman en cada cuadro: se mira el archivo como mucho 2 veces por segundo
        long now = System.currentTimeMillis();
        if (now - checkedAt < 500 && !EMOTES.isEmpty()) return;
        checkedAt = now;
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == loadedAt) return;
            loadedAt = m;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            SLOTS.clear(); CATS.clear(); EMOTE_CATS.clear(); ITEMS.clear(); EMOTES.clear(); EQUIPPED.clear(); WHEEL.clear();
            for (JsonElement e : o.getAsJsonArray("slots")) { JsonObject s = e.getAsJsonObject(); SLOTS.add(new Slot(s.get("id").getAsString(), s.get("name").getAsString())); }
            if (o.has("cats")) for (JsonElement e : o.getAsJsonArray("cats")) { JsonObject s = e.getAsJsonObject(); CATS.add(new Cat(s.get("id").getAsString(), s.get("name").getAsString(), s.get("slot").getAsString())); }
            if (o.has("emoteCats")) for (JsonElement e : o.getAsJsonArray("emoteCats")) { JsonObject s = e.getAsJsonObject(); EMOTE_CATS.add(new Cat(s.get("id").getAsString(), s.get("name").getAsString(), "")); }
            for (JsonElement e : o.getAsJsonArray("items")) { JsonObject s = e.getAsJsonObject(); ITEMS.add(new Item(s.get("id").getAsString(), s.get("slot").getAsString(), s.get("name").getAsString(), s.has("cat") ? s.get("cat").getAsString() : s.get("slot").getAsString(), s.has("locked") && s.get("locked").getAsBoolean(), s.has("plus") && s.get("plus").getAsBoolean())); }
            for (JsonElement e : o.getAsJsonArray("emotes")) { JsonObject s = e.getAsJsonObject(); EMOTES.add(new Emo(s.get("id").getAsString(), s.get("name").getAsString(), Look.parseEmote(s), s.has("cat") ? s.get("cat").getAsString() : "gratis", s.has("locked") && s.get("locked").getAsBoolean())); }
            for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("equipped").entrySet()) EQUIPPED.put(e.getKey(), e.getValue().getAsString());
            for (JsonElement e : o.getAsJsonArray("wheel")) WHEEL.add(e.getAsString());
            java.util.Arrays.fill(SLOTS8, "");
            MAX = o.has("wheelMax") ? Math.max(8, Math.min(16, o.get("wheelMax").getAsInt())) : 8;
            if (o.has("slots8")) { JsonArray a = o.getAsJsonArray("slots8"); for (int i = 0; i < MAX && i < a.size(); i++) SLOTS8[i] = a.get(i).getAsString(); }
            else for (int i = 0; i < MAX && i < WHEEL.size(); i++) SLOTS8[i] = WHEEL.get(i);
        } catch (Exception e) { System.err.println("[Bonth] Could not read bonth-closet.json: " + e); }
    }

    public static void equip(String slot, String id) {
        if (id == null || id.isEmpty()) EQUIPPED.remove(slot); else EQUIPPED.put(slot, id);
        Skins.fast();
        JsonObject r = new JsonObject();
        r.addProperty("type", "equip"); r.addProperty("slot", slot); r.addProperty("id", id == null ? "" : id);
        Launcher.request(r);
    }

    public static void toggleWheel(String id) {
        if (WHEEL.contains(id)) WHEEL.remove(id); else if (WHEEL.size() < MAX) WHEEL.add(id);
        JsonObject r = new JsonObject();
        r.addProperty("type", "wheel"); r.addProperty("id", id);
        Launcher.request(r);
    }

    /** Pone el emote en el espacio (0-7) de la rueda; id vacio = dejar el espacio libre. Cada emote solo ocupa un espacio. */
    public static void setSlot(int slot, String id) {
        if (slot < 0 || slot >= MAX) return;
        String v = id == null ? "" : id;
        if (!v.isEmpty()) for (int i = 0; i < MAX; i++) if (SLOTS8[i].equals(v)) SLOTS8[i] = "";
        SLOTS8[slot] = v;
        WHEEL.clear();
        for (String s : SLOTS8) if (!s.isEmpty()) WHEEL.add(s);
        JsonObject r = new JsonObject();
        r.addProperty("type", "wheel"); r.addProperty("id", v); r.addProperty("slot", slot);
        Launcher.request(r);
    }
}
