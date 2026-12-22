package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lo que tiene tu cuenta: cosmeticos y emotes (bonth-closet.json, lo escribe Bonth Client). Equipar desde el juego se pide al launcher. */
public final class Closet {
    public static final class Slot { public final String id, name; Slot(String id, String name) { this.id = id; this.name = name; } }
    public static final class Cat { public final String id, name, slot; Cat(String id, String name, String slot) { this.id = id; this.name = name; this.slot = slot; } }
    public static final class Item { public final String id, slot, name, cat; public final boolean locked, plus; Item(String id, String slot, String name, String cat, boolean locked, boolean plus) { this.id = id; this.slot = slot; this.name = name; this.cat = cat; this.locked = locked; this.plus = plus; } }
    public static final class Emo { public final String id, name, cat; public final Look.Emote anim; public final boolean locked; Emo(String id, String name, Look.Emote anim, String cat, boolean locked) { this.id = id; this.name = name; this.anim = anim; this.cat = cat; this.locked = locked; } }

    public static final List<Slot> SLOTS = new ArrayList<Slot>();
    public static final List<Cat> CATS = new ArrayList<Cat>(), EMOTE_CATS = new ArrayList<Cat>();
    public static final List<Item> ITEMS = new ArrayList<Item>();
    public static final List<Emo> EMOTES = new ArrayList<Emo>();
    public static final Map<String, String> EQUIPPED = new LinkedHashMap<String, String>();
    public static final String[] SLOTS8 = new String[16];
    /** Espacios de la rueda: 8, o 16 con Bonth+. */
    public static int MAX = 8;
    static { Arrays.fill(SLOTS8, ""); }
    private static long loadedAt;

    private Closet() {}

    private static String s(JsonObject o, String k, String def) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : def; }

    private static long checkedAt;
    public static void reloadIfChanged() {
        // las pantallas lo llaman en cada cuadro: se mira el archivo como mucho 2 veces por segundo
        long now = System.currentTimeMillis();
        if (now - checkedAt < 500 && !EMOTES.isEmpty()) return;
        checkedAt = now;
        try {
            File f = Files2.game("bonth-closet.json");
            if (!f.exists() || f.lastModified() == loadedAt) return;
            loadedAt = f.lastModified();
            JsonObject o = Config.json(f);
            if (o == null) return;
            SLOTS.clear(); CATS.clear(); EMOTE_CATS.clear(); ITEMS.clear(); EMOTES.clear(); EQUIPPED.clear();
            if (o.has("slots")) for (JsonElement e : o.getAsJsonArray("slots")) { JsonObject x = e.getAsJsonObject(); SLOTS.add(new Slot(s(x, "id", ""), s(x, "name", ""))); }
            if (o.has("cats")) for (JsonElement e : o.getAsJsonArray("cats")) { JsonObject x = e.getAsJsonObject(); CATS.add(new Cat(s(x, "id", ""), s(x, "name", ""), s(x, "slot", ""))); }
            if (o.has("emoteCats")) for (JsonElement e : o.getAsJsonArray("emoteCats")) { JsonObject x = e.getAsJsonObject(); EMOTE_CATS.add(new Cat(s(x, "id", ""), s(x, "name", ""), "")); }
            if (o.has("items")) for (JsonElement e : o.getAsJsonArray("items")) { JsonObject x = e.getAsJsonObject(); String slot = s(x, "slot", ""); ITEMS.add(new Item(s(x, "id", ""), slot, s(x, "name", ""), s(x, "cat", slot), x.has("locked") && x.get("locked").getAsBoolean(), x.has("plus") && x.get("plus").getAsBoolean())); }
            if (o.has("emotes")) for (JsonElement e : o.getAsJsonArray("emotes")) { JsonObject x = e.getAsJsonObject(); EMOTES.add(new Emo(s(x, "id", ""), s(x, "name", ""), Look.parseEmote(x), s(x, "cat", "gratis"), x.has("locked") && x.get("locked").getAsBoolean())); }
            if (o.has("equipped")) for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("equipped").entrySet()) EQUIPPED.put(e.getKey(), e.getValue().getAsString());
            Arrays.fill(SLOTS8, "");
            MAX = o.has("wheelMax") ? Math.max(8, Math.min(16, o.get("wheelMax").getAsInt())) : 8;
            JsonArray a = o.has("slots8") ? o.getAsJsonArray("slots8") : o.has("wheel") ? o.getAsJsonArray("wheel") : null;
            if (a != null) for (int i = 0; i < MAX && i < a.size(); i++) SLOTS8[i] = a.get(i).getAsString();
        } catch (Exception e) { System.err.println("[Bonth] Could not read bonth-closet.json: " + e); }
    }

    public static Emo emote(String id) { for (Emo e : EMOTES) if (e.id.equals(id)) return e; return null; }

    public static void equip(String slot, String id) {
        if (id == null || id.isEmpty()) EQUIPPED.remove(slot); else EQUIPPED.put(slot, id);
        Skins.fast();
        JsonObject r = new JsonObject();
        r.addProperty("type", "equip"); r.addProperty("slot", slot); r.addProperty("id", id == null ? "" : id);
        Launcher.request(r);
    }

    /** Pone el emote en el espacio (0-7) de la rueda; id vacio = dejarlo libre. Cada emote ocupa un solo espacio. */
    public static void setSlot(int slot, String id) {
        if (slot < 0 || slot >= MAX) return;
        String v = id == null ? "" : id;
        if (!v.isEmpty()) for (int i = 0; i < MAX; i++) if (SLOTS8[i].equals(v)) SLOTS8[i] = "";
        SLOTS8[slot] = v;
        JsonObject r = new JsonObject();
        r.addProperty("type", "wheel"); r.addProperty("id", v); r.addProperty("slot", slot);
        Launcher.request(r);
    }
}
