package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.util.Arrays;

/** Los 8 emotes de la rueda (bonth-closet.json, lo escribe Bonth Client). */
public final class Closet {
    public static final String[] SLOTS8 = new String[8];
    static { Arrays.fill(SLOTS8, ""); }
    private static long loadedAt;

    private Closet() {}

    public static void reloadIfChanged() {
        try {
            File f = Files2.game("bonth-closet.json");
            if (!f.exists() || f.lastModified() == loadedAt) return;
            loadedAt = f.lastModified();
            JsonObject o = Config.json(f);
            if (o == null) return;
            Arrays.fill(SLOTS8, "");
            JsonArray a = o.has("slots8") ? o.getAsJsonArray("slots8") : o.has("wheel") ? o.getAsJsonArray("wheel") : null;
            if (a != null) for (int i = 0; i < 8 && i < a.size(); i++) SLOTS8[i] = a.get(i).getAsString();
        } catch (Exception e) { System.err.println("[Bonth] Could not read bonth-closet.json: " + e); }
    }
}
