package bonth.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ajustes del mod (config/bonth/config.json), con perfiles como en las otras versiones. */
public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final java.lang.reflect.Type MODULES = new TypeToken<Map<String, State>>() {}.getType();
    public static Config data = new Config();

    public int accent = 0;
    public boolean background = true;
    public boolean shadow = true;
    public boolean ownAcc = true, othersAcc = true;
    public String profile = "Default";
    public String nick = "Jugador";
    public String crossPix = "";
    public Map<String, State> modules = new LinkedHashMap<String, State>();
    public Map<String, Map<String, State>> profiles = new LinkedHashMap<String, Map<String, State>>();

    public static class State {
        public boolean enabled;
        public int x, y;
        public Map<String, Double> opts = new LinkedHashMap<String, Double>();
        public State(boolean enabled, int x, int y) { this.enabled = enabled; this.x = x; this.y = y; }
    }

    public static final int[] COLORS = {0xFFE0261B, 0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B, 0xFFEC4899, 0xFFFFFFFF};

    public static int color() { return COLORS[Math.floorMod(data.accent, COLORS.length)]; }

    private static File file() { return new File(Files2.gameDir(), "config/bonth/config.json"); }

    private static void fill(Map<String, State> map) {
        for (Module m : Module.values()) {
            State s = map.get(m.name());
            if (s == null) { s = new State(m.defaultOn, m.x, m.y); map.put(m.name(), s); }
            if (s.opts == null) s.opts = new LinkedHashMap<String, Double>();
            for (Module.Opt o : m.options) if (!s.opts.containsKey(o.key)) s.opts.put(o.key, o.def);
        }
    }

    public static void load() {
        try {
            File f = file();
            if (f.exists()) {
                Config c = GSON.fromJson(Files2.read(f), Config.class);
                if (c != null) data = c;
            }
        } catch (Exception e) { System.err.println("[Bonth] Could not read config: " + e); }
        if (data.modules == null) data.modules = new LinkedHashMap<String, State>();
        if (data.profiles == null) data.profiles = new LinkedHashMap<String, Map<String, State>>();
        if (data.profile == null || data.profile.isEmpty()) data.profile = "Default";
        fill(data.modules);
        if (!data.profiles.containsKey("Default")) data.profiles.put("Default", copy(data.modules));
        if (!data.profiles.containsKey(data.profile)) data.profile = "Default";
    }

    public static void save() {
        try { data.profiles.put(data.profile, copy(data.modules)); Files2.write(file(), GSON.toJson(data)); }
        catch (Exception e) { System.err.println("[Bonth] Could not save: " + e); }
    }

    private static Map<String, State> copy(Map<String, State> map) { return GSON.fromJson(GSON.toJson(map), MODULES); }

    public static void switchProfile(String name) {
        if (!data.profiles.containsKey(name)) return;
        data.profiles.put(data.profile, copy(data.modules));
        data.profile = name;
        data.modules = copy(data.profiles.get(name));
        fill(data.modules);
    }

    public static String newProfile() {
        int n = data.profiles.size() + 1;
        String name = "Perfil " + n;
        while (data.profiles.containsKey(name)) name = "Perfil " + (++n);
        data.profiles.put(data.profile, copy(data.modules));
        data.profiles.put(name, copy(data.modules));
        data.profile = name;
        return name;
    }

    public static void deleteProfile(String name) {
        if (name.equals("Default") || !data.profiles.containsKey(name)) return;
        data.profiles.remove(name);
        if (data.profile.equals(name)) switchProfile("Default");
    }

    public static String export() { return java.util.Base64.getEncoder().encodeToString(GSON.toJson(data.modules).getBytes(StandardCharsets.UTF_8)); }

    public static String importProfile(String code) {
        try {
            Map<String, State> map = GSON.fromJson(new String(java.util.Base64.getDecoder().decode(code.trim()), StandardCharsets.UTF_8), MODULES);
            if (map == null || map.isEmpty()) return null;
            fill(map);
            int n = 1;
            while (data.profiles.containsKey("Importado " + n)) n++;
            String name = "Importado " + n;
            data.profiles.put(data.profile, copy(data.modules));
            data.profiles.put(name, map);
            switchProfile(name);
            return name;
        } catch (Exception e) { return null; }
    }

    /** Lee un json del launcher (o null). */
    public static JsonObject json(File f) {
        try { return f.exists() ? new JsonParser().parse(Files2.read(f)).getAsJsonObject() : null; } catch (Exception e) { return null; }
    }
}
