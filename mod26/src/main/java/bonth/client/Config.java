package bonth.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Config {
    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("bonth");
    private static final Path FILE = DIR.resolve("config.json");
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
    public boolean music = true;
    /** Ver los accesorios (cosmeticos) propios y los de otros jugadores. */
    public boolean ownAcc = true, othersAcc = true;
    public float musicVolume = 0.5f;
    /** Sonido de los emotes (67, Scubbaaa...) de ti y de los demas. */
    public boolean emoteSound = true;
    /** Aviso abajo a la derecha cuando un amigo te escribe o te manda solicitud. */
    public boolean msgNotify = true;
    public float emoteVolume = 0.8f;
    /** Instalar mejoras de FPS (Sodium, Lithium...). Lo aplica el launcher al iniciar. */
    public boolean perfMods = true;
    public String profile = "Default";
    public String nick = "Jugador";
    /** Mira dibujada a mano (15x15, "1" = pixel pintado). */
    public String crossPix = "";
    public Map<String, State> modules = new LinkedHashMap<>();
    public Map<String, Map<String, State>> profiles = new LinkedHashMap<>();
    public List<Waypoint> waypoints = new ArrayList<>();

    public static class State {
        public boolean enabled;
        public int x, y;
        public Map<String, Double> opts = new LinkedHashMap<>();
        public State(boolean enabled, int x, int y) { this.enabled = enabled; this.x = x; this.y = y; }
    }

    public static class Waypoint {
        public String name, dim; public int x, y, z; public boolean enabled = true;
        /** Color (indice de COLORS), si muestra la distancia y el haz de luz. Los waypoints viejos no traen estos datos: Gson deja los valores por defecto. */
        public int color = 5; public boolean showDist = true, beam = true;
        public Waypoint() { }
        public Waypoint(String name, String dim, int x, int y, int z) { this.name = name; this.dim = dim; this.x = x; this.y = y; this.z = z; }
    }

    public static final int[] COLORS = {0xFFE0261B, 0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B, 0xFFEC4899, 0xFFFFFFFF};

    public static int color() { return pick(data.accent); }

    /** Valor guardado de un color: 0..7 es uno de COLORS; desde 0x1000000 es un color propio (0x1000000 + RGB) elegido con el selector. */
    public static int pick(double v) {
        int i = (int) v;
        return i >= 0x1000000 ? 0xFF000000 | (i & 0xFFFFFF) : COLORS[Math.floorMod(i, COLORS.length)];
    }
    public static int custom(int rgb) { return 0x1000000 | (rgb & 0xFFFFFF); }

    /** Completa los modulos y opciones que falten (por ejemplo tras una actualizacion). */
    private static void fill(Map<String, State> map) {
        for (Module m : Module.values()) {
            State s = map.computeIfAbsent(m.name(), k -> new State(m.defaultOn, m.x, m.y));
            if (s.opts == null) s.opts = new LinkedHashMap<>();
            for (Module.Opt o : m.options) s.opts.putIfAbsent(o.key, o.def);
        }
    }

    private static long launcherStamp = -1; private static int launcherTick = 0;
    /** Ajustes que escribe el launcher (musica del menu). Se relee si el archivo cambia. */
    public static void syncLauncher() {
        if (launcherTick++ % 40 != 0) return;
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-settings.json");
            if (!Files.exists(f)) return;
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == launcherStamp) return;
            launcherStamp = m;
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if (o.has("music")) data.music = o.get("music").getAsBoolean();
            if (o.has("emoteSound")) data.emoteSound = o.get("emoteSound").getAsBoolean();
            if (o.has("msgNotify")) data.msgNotify = o.get("msgNotify").getAsBoolean();
            if (o.has("emoteVolume")) data.emoteVolume = Math.max(0f, Math.min(1f, o.get("emoteVolume").getAsFloat()));
            data.perfMods = true; // el boost de FPS siempre va activado
            if (o.has("musicVolume")) data.musicVolume = Math.max(0f, Math.min(1f, o.get("musicVolume").getAsFloat()));
            MenuMusic.applyVolume();
            if (data.music && data.musicVolume > 0f) MenuMusic.start();
        } catch (Exception e) { System.err.println("[Bonth] bonth-settings.json: " + e); }
    }

    public static void load() {
        try {
            Files.createDirectories(DIR);
            if (Files.exists(FILE)) {
                Config c = GSON.fromJson(Files.readString(FILE), Config.class);
                if (c != null) data = c;
            }
        } catch (Exception e) { System.err.println("[Bonth] Could not read config: " + e); }
        if (data.modules == null) data.modules = new LinkedHashMap<>();
        if (data.profiles == null) data.profiles = new LinkedHashMap<>();
        if (data.waypoints == null) data.waypoints = new ArrayList<>();
        if (data.profile == null || data.profile.isEmpty()) data.profile = "Default";
        fill(data.modules);
        data.profiles.putIfAbsent("Default", copy(data.modules));
        if (!data.profiles.containsKey(data.profile)) data.profile = "Default";
    }

    public static void save() {
        try { Files.createDirectories(DIR); data.profiles.put(data.profile, copy(data.modules)); Files.writeString(FILE, GSON.toJson(data)); }
        catch (Exception e) { System.err.println("[Bonth] Could not save: " + e); }
        // devuelve al launcher lo que cambiaste en el menu del juego
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-settings.json");
            com.google.gson.JsonObject o = Files.exists(f) ? com.google.gson.JsonParser.parseString(Files.readString(f)).getAsJsonObject() : new com.google.gson.JsonObject();
            o.addProperty("music", data.music); o.addProperty("musicVolume", data.musicVolume);
            o.addProperty("emoteSound", data.emoteSound); o.addProperty("msgNotify", data.msgNotify); o.addProperty("emoteVolume", data.emoteVolume); o.addProperty("perfMods", data.perfMods);
            Files.writeString(f, o.toString());
            launcherStamp = Files.getLastModifiedTime(f).toMillis();
        } catch (Exception ignored) {}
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

    public static String export() { return Base64.getEncoder().encodeToString(GSON.toJson(data.modules).getBytes(StandardCharsets.UTF_8)); }

    /** Importa un perfil copiado; devuelve su nombre o null si el codigo no es valido. */
    public static String importProfile(String code) {
        try {
            Map<String, State> map = GSON.fromJson(new String(Base64.getDecoder().decode(code.trim()), StandardCharsets.UTF_8), MODULES);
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
}
