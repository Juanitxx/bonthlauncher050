package bonth.client;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

public enum Module {
    // ---- HUD ----
    FPS("FPS", "Cuadros por segundo", Category.HUD, Items.REPEATER, true, true, 5, 5, false, Opt.toggle("perf", "Color segun el rendimiento", false)),
    CPS("CPS", "Clics por segundo", Category.HUD, Items.STONE_BUTTON, true, true, 5, 23, false),
    COORDS("Coordenadas", "Tu posicion XYZ", Category.HUD, Items.COMPASS, true, true, 5, 41, false, Opt.toggle("dec", "Decimales", false), Opt.toggle("nether", "Mostrar coordenadas del Nether", false)),
    DIRECTION("Direccion", "Hacia donde miras", Category.HUD, Items.MAP, true, true, 5, 59, false),
    SPEED("Velocidad", "Bloques por segundo", Category.HUD, Items.FEATHER, false, true, 5, 77, false, Opt.choice("unit", "Unidad", 0, "b/s", "km/h")),
    CLOCK("Reloj", "Hora de tu PC", Category.HUD, Items.CLOCK, false, true, 5, 95, false, Opt.toggle("h24", "Formato 24 horas", true)),
    MEMORY("Memoria", "RAM usada", Category.HUD, Items.CHEST, false, true, 5, 113, false),
    KEYS("Teclas", "WASD, clics y salto", Category.HUD, Items.LEVER, true, true, 5, 140, false, Opt.toggle("cps", "CPS en los clics", true)),
    ARMOR("Armadura", "Estado de tu armadura", Category.HUD, Items.DIAMOND_CHESTPLATE, true, true, 120, 5, false, Opt.toggle("dur", "Mostrar durabilidad", true)),
    EFFECTS("Efectos", "Pociones activas", Category.HUD, Items.POTION, true, true, 150, 5, false),
    COMBO("Combo", "Golpes seguidos sin recibir dano", Category.HUD, Items.DIAMOND_SWORD, false, true, 5, 235, false),
    REACH("Alcance", "Distancia de tu ultimo golpe", Category.HUD, Items.BOW, false, true, 5, 253, false),
    PVPINFO("PvP Info", "Combo, CPS y alcance juntos", Category.HUD, Items.IRON_SWORD, false, true, 5, 271, true),
    SATURATION("Saturacion", "Muslo dorado sobre la barra de comida", Category.HUD, Items.COOKED_BEEF, false, true, 5, 289, true, Opt.toggle("text", "Mostrar tambien el numero", false)),
    ITEMCOUNT("Contador de items", "Cuantos llevas del item en mano", Category.HUD, Items.HOPPER, false, true, 5, 307, false),
    DAYCOUNTER("Dias", "Dia actual del mundo", Category.HUD, Items.SUNFLOWER, false, true, 5, 325, false),
    BIOME("Bioma", "Bioma donde estas", Category.HUD, Items.OAK_SAPLING, false, true, 5, 343, true),
    STOPWATCH("Cronometro", "Inicia/para/reinicia con una tecla", Category.HUD, Items.BELL, false, true, 5, 361, true, Opt.key("stopwatch", "Tecla del cronometro")),
    PACKDISPLAY("Packs activos", "Resource packs activos", Category.HUD, Items.PAINTING, false, true, 5, 379, true),
    COOLDOWNS("Cooldowns", "Temporizador de perlas, manzanas, escudo y cooldowns del servidor", Category.HUD, Items.SHIELD, false, true, 5, 397, true),
    WAYPOINTS("Waypoints", "Distancia a tus marcas", Category.HUD, Items.RED_BANNER, true, true, 5, 415, true, Opt.slider("max", "Maximo en la lista", 1, 8, 1, 4),
        Opt.key("wpmenu", "Abrir menu de waypoints"), Opt.key("wpadd", "Marcar waypoint (tecla 1)"), Opt.key("wpmod", "Marcar waypoint (tecla 2, opcional)"),
        Opt.toggle("world", "Mostrar marcas en el mundo", true), Opt.toggle("beamon", "Haz de luz (beacon)", true), Opt.toggle("boxon", "Contorno del bloque", true), Opt.slider("beama", "Opacidad del haz %", 20, 100, 5, 60), Opt.toggle("list", "Mostrar lista en el HUD", false)),
    YAWPITCH("Yaw / Pitch", "Hacia donde miras en grados", Category.HUD, Items.PAPER, false, true, 5, 505, true, Opt.toggle("dec", "Decimales", true)),
    // ---- Servidor ----
    PING("Ping", "Latencia del servidor", Category.SERVER, Items.ENDER_PEARL, true, true, 5, 433, false, Opt.toggle("quality", "Color segun la calidad", true)),
    SERVER("Servidor", "Direccion del servidor", Category.SERVER, Items.ENDER_EYE, false, true, 5, 451, false),
    PLAYTIME("Tiempo de juego", "Tiempo en esta sesion", Category.SERVER, Items.CLOCK, false, true, 5, 469, false),
    // ---- Visual ----
    CROSSHAIR("Crosshair", "Mira personalizada con ejemplos", Category.VISUAL, Items.TARGET, false, false, 0, 0, false,
        Opt.choice("style", "Estilo", 0, Crosshair.STYLES), Opt.slider("size", "Largo", 1, 16, 1, 5), Opt.slider("gap", "Hueco", 0, 10, 1, 2),
        Opt.slider("thick", "Grosor", 1, 4, 1, 1), Opt.color("color", "Color", 7), Opt.toggle("outline", "Contorno negro", false),
        Opt.toggle("dot", "Punto central", false), Opt.slider("alpha", "Opacidad %", 20, 100, 5, 100),
        Opt.toggle("tgt", "Cambiar color al apuntar a un jugador", true), Opt.color("tcolor", "Color al apuntar a un jugador", 4)),
    FULLBRIGHT("Fullbright", "Ve todo iluminado", Category.VISUAL, Items.TORCH, false, false, 0, 0, false),
    HITBOX("Hitbox", "Hitbox oficial (caja, ojos y mirada) con los colores que quieras", Category.VISUAL, Items.IRON_BARS, false, false, 0, 0, false,
        Opt.color("color", "Color de la caja (jugadores)", 7), Opt.color("mobcolor", "Color de la caja (mobs)", 7), Opt.toggle("mobs", "Incluir mobs", true), Opt.toggle("fill", "Relleno", false),
        Opt.toggle("eye", "Linea de ojos (roja)", true), Opt.color("eyecolor", "Color de la linea de ojos", 0), Opt.toggle("look", "Linea de mirada", true), Opt.color("lookcolor", "Color de la linea de mirada", 2), Opt.slider("thick", "Grosor", 1, 3, 1, 1), Opt.toggle("walls", "Ocultar tras paredes", true)),
    SHIELDSIZE("Tamano del escudo", "Escudo mas grande o pequeno en primera persona", Category.VISUAL, Items.SHIELD, false, false, 0, 0, true, Opt.slider("size", "Tamano", 0.3, 2.0, 0.1, 1.0)),
    TIMECHANGER("Time Changer", "Fija la hora del dia", Category.VISUAL, Items.CLOCK, false, false, 0, 0, true, Opt.slider("time", "Hora (ticks)", 0, 24000, 500, 6000)),
    WEATHER("Weather Changer", "Fija el clima", Category.VISUAL, Items.WATER_BUCKET, false, false, 0, 0, true, Opt.choice("type", "Clima", 0, "Despejado", "Lluvia", "Tormenta")),
    HURTCAM("No Hurt Cam", "Quita el tambaleo al recibir dano", Category.VISUAL, Items.RED_DYE, false, false, 0, 0, true),
    NICKHIDER("Nick Hider", "Oculta tu nombre en pantalla", Category.VISUAL, Items.NAME_TAG, false, false, 0, 0, true),
    // ---- Mecanicas ----
    ZOOM("Zoom", "Acerca la vista", Category.MECHANIC, Items.SPYGLASS, true, false, 0, 0, false,
        Opt.key("zoom", "Tecla de zoom"), Opt.slider("factor", "Aumento", 1.5, 12, 0.5, 4), Opt.slider("smooth", "Suavidad (0 = instantaneo)", 0, 10, 1, 5)),
    FREELOOK("Free Look", "Gira la camara sin girarte", Category.MECHANIC, Items.ENDER_EYE, true, false, 0, 0, false, Opt.key("look", "Tecla de free look")),
    SPRINT("Toggle Sprint", "Siempre corriendo", Category.MECHANIC, Items.LEATHER_BOOTS, false, false, 0, 0, false),
    SNEAK("Toggle Sneak", "Siempre agachado", Category.MECHANIC, Items.IRON_BOOTS, false, false, 0, 0, false),
    SCREENSHOTS("Screenshots", "Tras una captura (F2) muestra un cuadro para abrirla, copiarla o borrarla", Category.MECHANIC, Items.PAINTING, true, false, 0, 0, true,
        Opt.key("shotopen", "Tecla: abrir captura"), Opt.key("shotcopy", "Tecla: copiar captura"), Opt.key("shotdel", "Tecla: borrar captura"), Opt.slider("secs", "Segundos visible", 3, 15, 1, 8)),
    CHATCOPY("Copiar chat", "Abre una lista de los ultimos mensajes del chat para copiar el que quieras", Category.MECHANIC, Items.WRITABLE_BOOK, true, false, 0, 0, true,
        Opt.key("chatcopy", "Tecla: abrir lista del chat"));

    public enum Category {
        HUD("HUD"), SERVER("SERVER"), VISUAL("VISUAL"), MECHANIC("MECHANIC");
        public final String label;
        Category(String label) { this.label = label; }
    }

    public enum Kind { TOGGLE, SLIDER, COLOR, CHOICE, KEY }

    public static class Opt {
        public final String key, label; public final Kind kind; public final double min, max, step, def; public final String[] choices;
        private Opt(String key, String label, Kind kind, double min, double max, double step, double def, String[] choices) {
            this.key = key; this.label = label; this.kind = kind; this.min = min; this.max = max; this.step = step; this.def = def; this.choices = choices;
        }
        public static Opt toggle(String key, String label, boolean def) { return new Opt(key, label, Kind.TOGGLE, 0, 1, 1, def ? 1 : 0, null); }
        public static Opt slider(String key, String label, double min, double max, double step, double def) { return new Opt(key, label, Kind.SLIDER, min, max, step, def, null); }
        public static Opt color(String key, String label, int def) { return new Opt(key, label, Kind.COLOR, 0, Config.COLORS.length - 1, 1, def, null); }
        /** Tecla propia del mod: el id dice a cual de las teclas de Bonth se refiere (ver Bonth.binding). */
        public static Opt key(String id, String label) { return new Opt(id, label, Kind.KEY, 0, 0, 1, 0, null); }
        public static Opt choice(String key, String label, int def, String... choices) { return new Opt(key, label, Kind.CHOICE, 0, choices.length - 1, 1, def, choices); }
    }

    public final String label, description;
    public final Category category;
    public final Item icon;
    public final boolean defaultOn, hud, isNew;
    public final int x, y;
    public final Opt[] options;

    Module(String label, String description, Category category, Item icon, boolean defaultOn, boolean hud, int x, int y, boolean isNew, Opt... extra) {
        this.label = label; this.description = description; this.category = category; this.icon = icon;
        this.defaultOn = defaultOn; this.hud = hud; this.x = x; this.y = y; this.isNew = isNew;
        if (hud) {
            Opt[] all = new Opt[extra.length + 5];
            all[0] = Opt.slider("scale", "Tamano", 0.5, 4.0, 0.1, 1.0);
            all[1] = Opt.color("color", "Color del texto", 7);
            all[2] = Opt.toggle("bg", "Fondo", true);
            all[3] = Opt.slider("bgalpha", "Opacidad del fondo %", 0, 100, 5, 56);
            all[4] = Opt.toggle("accent", "Barra de acento", true);
            System.arraycopy(extra, 0, all, 5, extra.length);
            this.options = all;
        } else this.options = extra;
    }

    public Config.State state() { return Config.data.modules.get(name()); }
    /** Mods que no funcionan en esta version de Minecraft no se muestran ni se activan. */
    public boolean usable() { return (this != TIMECHANGER || Compat.TIME_OK) && (this != SHIELDSIZE || Compat.SHIELD_OK); }
    public boolean on() { return usable() && state().enabled; }
    public double num(String key) {
        Double v = state().opts.get(key);
        if (v != null) return v;
        for (Opt o : options) if (o.key.equals(key)) return o.def;
        return 0;
    }
    public boolean flag(String key) { return num(key) >= 0.5; }
}
