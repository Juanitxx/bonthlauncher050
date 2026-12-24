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
    /** Ajustes globales del HUD: esquinas redondas, borde y corchetes [FPS 60]. */
    public boolean rounded = true, border = false, brackets = false;
    /** Rendimiento: limitar los FPS cuando el juego no esta en primer plano. */
    public boolean limitUnfocused = true;
    public int unfocusedFps = 30;
    /** Velocidad de la rueda del raton en los menus de Bonth (100 = normal). */
    public int scrollSpeed = 100;
    /** Menus de Bonth algo transparentes. */
    public boolean uiTransparent = true;
    /** Valores que "Aplicar a todos" copia a los mods del HUD. */
    public int hudAlpha = 56, hudColor = 7;
    public boolean ownAcc = true, othersAcc = true;
    public String profile = "Default";
    public String nick = "Jugador";
    public String crossPix = "";
    public boolean music = true, emoteSound = true, msgNotify = true;
    public float musicVolume = 0.5f, emoteVolume = 0.8f;
    public java.util.List<Waypoint> waypoints = new java.util.ArrayList<Waypoint>();

    public static class Waypoint {
        public String name, dim; public int x, y, z; public boolean enabled = true;
        public int color = 5; public boolean showDist = true, beam = true;
        public Waypoint() { }
        public Waypoint(String name, String dim, int x, int y, int z) { this.name = name; this.dim = dim; this.x = x; this.y = y; this.z = z; }
    }
    public Map<String, State> modules = new LinkedHashMap<String, State>();
    public Map<String, Map<String, State>> profiles = new LinkedHashMap<String, Map<String, State>>();

    public static class State {
        public boolean enabled;
        public int x, y;
        public Map<String, Double> opts = new LinkedHashMap<String, Double>();
        public State(boolean enabled, int x, int y) { this.enabled = enabled; this.x = x; this.y = y; }
    }

    public static final int[] COLORS = {0xFFE5262F, 0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B, 0xFFEC4899, 0xFFFFFFFF};

    public static int color() { return pick(data.accent); }

    /** Valor guardado de un color: 0..7 es uno de COLORS; desde 0x1000000 es un color propio (0x1000000 + RGB) elegido con el selector. */
    public static int pick(double v) {
        int i = (int) v;
        return i >= 0x1000000 ? 0xFF000000 | (i & 0xFFFFFF) : COLORS[Math.floorMod(i, COLORS.length)];
    }
    public static int custom(int rgb) { return 0x1000000 | (rgb & 0xFFFFFF); }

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
        if (data.waypoints == null) data.waypoints = new java.util.ArrayList<Waypoint>();
        fill(data.modules);
        if (!data.profiles.containsKey("Default")) data.profiles.put("Default", copy(data.modules));
        if (!data.profiles.containsKey(data.profile)) data.profile = "Default";
    }

    public static void save() {
        try { data.profiles.put(data.profile, copy(data.modules)); Files2.write(file(), GSON.toJson(data)); }
        catch (Exception e) { System.err.println("[Bonth] Could not save: " + e); }
        // devuelve al launcher lo que cambiaste en el juego (musica y sonido de los emotes)
        try {
            File f = Files2.game("bonth-settings.json");
            JsonObject o = f.exists() ? json(f) : null;
            if (o == null) o = new JsonObject();
            o.addProperty("music", data.music); o.addProperty("musicVolume", data.musicVolume);
            o.addProperty("emoteSound", data.emoteSound); o.addProperty("msgNotify", data.msgNotify); o.addProperty("emoteVolume", data.emoteVolume);
            Files2.write(f, o.toString());
            launcherStamp = f.lastModified();
        } catch (Exception ignored) {}
    }

    private static long launcherStamp = -1; private static int launcherTick;
    /** Ajustes que escribe el launcher (musica, sonido de emotes). Se relee si el archivo cambia. */
    public static void syncLauncher() {
        if (launcherTick++ % 40 != 0) return;
        try {
            File f = Files2.game("bonth-settings.json");
            if (!f.exists() || f.lastModified() == launcherStamp) return;
            launcherStamp = f.lastModified();
            JsonObject o = json(f);
            if (o == null) return;
            if (o.has("music")) data.music = o.get("music").getAsBoolean();
            if (o.has("musicVolume")) data.musicVolume = Math.max(0f, Math.min(1f, o.get("musicVolume").getAsFloat()));
            if (o.has("emoteSound")) data.emoteSound = o.get("emoteSound").getAsBoolean();
            if (o.has("msgNotify")) data.msgNotify = o.get("msgNotify").getAsBoolean();
            if (o.has("emoteVolume")) data.emoteVolume = Math.max(0f, Math.min(1f, o.get("emoteVolume").getAsFloat()));
            MenuMusic.applyVolume();
        } catch (Exception e) { System.err.println("[Bonth] bonth-settings.json: " + e); }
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
