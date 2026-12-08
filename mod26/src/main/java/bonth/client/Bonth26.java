package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Bonth Client para Minecraft 26.x (nombres oficiales de Mojang): HUD, hitboxes con color, waypoints, menu y musica. */
public class Bonth26 implements ClientModInitializer {
    public static KeyMapping menuKey, wpKey, chatKey;
    private static KeyMapping.Category cat;
    public static KeyMapping.Category category() {
        if (cat == null) cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bonthclient", "keys"));
        return cat;
    }
    /** id, texto (espanol), activado por defecto, tiene color */
    public record Mod(String id, String label, boolean def) {}
    public static final Mod[] MODS = {
        new Mod("fps", "FPS", true), new Mod("cps", "CPS", false), new Mod("coords", "Coordenadas", true), new Mod("dir", "Direccion", true), new Mod("speed", "Velocidad", false),
        new Mod("ping", "Ping", true), new Mod("clock", "Hora", false), new Mod("memory", "Memoria", false), new Mod("keys", "Teclas", false), new Mod("armor", "Armadura", true),
        new Mod("effects", "Efectos", true), new Mod("yawpitch", "Yaw / Pitch", false), new Mod("playtime", "Tiempo de juego", false), new Mod("server", "Servidor", false),
        new Mod("hitbox", "Hitbox", false), new Mod("hbmobs", "Incluir mobs", true), new Mod("hbeye", "Linea de ojos (roja)", true), new Mod("hblook", "Linea de mirada", true),
        new Mod("hbwalls", "Ocultar tras paredes", true), new Mod("waypoints", "Waypoints", true), new Mod("screenshots", "Screenshots", true), new Mod("chatcopy", "Copiar chat", true)
    };
    /** Colores ARGB que se pueden elegir. */
    public static final int[] COLORS = {0xFFFFFFFF, 0xFFFF3B3B, 0xFFFF9F1C, 0xFFFFE14D, 0xFF4CD964, 0xFF35D0FF, 0xFF5B7BFF, 0xFFC060FF, 0xFFFF6FB5};
    public static class Wp { public String name, dim; public int x, y, z, color; public boolean on = true; }
    public static final List<Wp> WAYPOINTS = new ArrayList<>();
    private static final Properties P = new Properties();

    private static java.nio.file.Path file() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("bonth26.properties"); }
    public static boolean on(String id) {
        for (Mod m : MODS) if (m.id().equals(id)) return Boolean.parseBoolean(P.getProperty("on." + id, String.valueOf(m.def())));
        return false;
    }
    public static void toggle(String id) { P.setProperty("on." + id, String.valueOf(!on(id))); save(); }
    public static int color(String id, int def) { try { return Math.floorMod(Integer.parseInt(P.getProperty("col." + id, String.valueOf(def))), COLORS.length); } catch (Exception e) { return def; } }
    public static void cycle(String id, int def) { P.setProperty("col." + id, String.valueOf((color(id, def) + 1) % COLORS.length)); save(); }
    public static int argb(String id, int def) { return COLORS[color(id, def)]; }

    static void load() {
        try (var in = java.nio.file.Files.newInputStream(file())) { P.load(in); } catch (Throwable e) { }
        WAYPOINTS.clear();
        for (int i = 0; i < 64; i++) {
            String v = P.getProperty("wp." + i);
            if (v == null) break;
            try { String[] a = v.split("\\|"); Wp w = new Wp(); w.name = a[0]; w.dim = a[1]; w.x = Integer.parseInt(a[2]); w.y = Integer.parseInt(a[3]); w.z = Integer.parseInt(a[4]); w.color = Integer.parseInt(a[5]); w.on = a.length < 7 || a[6].equals("1"); WAYPOINTS.add(w); } catch (Throwable e) { }
        }
    }
    public static void save() {
        try {
            for (int i = 0; i < 64; i++) P.remove("wp." + i);
            for (int i = 0; i < WAYPOINTS.size(); i++) { Wp w = WAYPOINTS.get(i); P.setProperty("wp." + i, w.name.replace('|', ' ') + "|" + w.dim + "|" + w.x + "|" + w.y + "|" + w.z + "|" + w.color + "|" + (w.on ? "1" : "0")); }
            try (var out = java.nio.file.Files.newOutputStream(file())) { P.store(out, "Bonth 26.x"); }
        } catch (Throwable e) { }
    }
    public static String dim(Minecraft mc) { return mc.level == null ? "" : mc.level.dimension().toString(); }
    public static void addHere(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        Wp w = new Wp(); w.name = "Waypoint " + (WAYPOINTS.size() + 1); w.dim = dim(mc);
        w.x = (int) Math.floor(mc.player.getX()); w.y = (int) Math.floor(mc.player.getY()); w.z = (int) Math.floor(mc.player.getZ()); w.color = WAYPOINTS.size() % COLORS.length;
        WAYPOINTS.add(w); save();
    }

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping.Category cat = category();
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Abrir menu de Bonth", InputConstants.KEY_RSHIFT, cat));
        wpKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Abrir waypoints", InputConstants.KEY_M, cat));
        chatKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Copiar chat", InputConstants.KEY_END, cat));
        Capturas26.kOpen = KeyMappingHelper.registerKeyMapping(new KeyMapping("Captura: abrir", InputConstants.KEY_F6, cat));
        Capturas26.kCopy = KeyMappingHelper.registerKeyMapping(new KeyMapping("Captura: copiar", InputConstants.KEY_F7, cat));
        Capturas26.kDel = KeyMappingHelper.registerKeyMapping(new KeyMapping("Captura: borrar", InputConstants.KEY_F8, cat));
        System.err.println("[Bonth] Mod 26.x iniciado");
        ClientTickEvents.END_CLIENT_TICK.register(Bonth26::tick);
        // Boton "Bonth Client" en el menu principal (arriba a la izquierda): abre el menu de mods.
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof net.minecraft.client.gui.screens.TitleScreen)) return;
            try {
                net.minecraft.client.gui.components.Button b = net.minecraft.client.gui.components.Button.builder(
                    net.minecraft.network.chat.Component.literal("Bonth Client"), btn -> open(client, new BonthMenu26(0))).bounds(6, 6, 110, 20).build();
                addWidget(screen, b);
            } catch (Throwable t) { System.err.println("[Bonth] boton del menu principal: " + t); }
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("bonthclient", "hud"),
            (g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return;
                if (!logged) { logged = true; System.err.println("[Bonth] HUD 26.x activo"); }
                try { Hud26.render(g, mc); } catch (Throwable t) { if (!failed) { failed = true; System.err.println("[Bonth] HUD: " + t); t.printStackTrace(); } }
            });
    }
    private static boolean logged, failed;

    /** Screen.addRenderableWidget es protegido: se llama por reflexion. */
    private static void addWidget(net.minecraft.client.gui.screens.Screen screen, Object widget) throws Exception {
        for (Class<?> c = screen.getClass(); c != null; c = c.getSuperclass())
            for (java.lang.reflect.Method m : c.getDeclaredMethods())
                if (m.getName().equals("addRenderableWidget") && m.getParameterCount() == 1) { m.setAccessible(true); m.invoke(screen, widget); return; }
        throw new IllegalStateException("addRenderableWidget no encontrado");
    }

    private static void tick(Minecraft mc) {
        Music26.tick(mc);
        try { Capturas26.tick(mc); } catch (Throwable t) { }
        while (menuKey.consumeClick()) if (screen(mc) == null) open(mc, new BonthMenu26(0));
        while (chatKey.consumeClick()) if (on("chatcopy") && mc.player != null) open(mc, new ChatCopy26());
        while (wpKey.consumeClick()) if (screen(mc) == null && mc.player != null) open(mc, new BonthMenu26(1));
    }

    // 26.2 movio screen/setScreen/hideGui a Gui y Hud; se resuelve por reflexion para compilar en 26.1 y 26.2+.
    private static Object field(Object o, String n) {
        try { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) { try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { } } } catch (Throwable t) { }
        return null;
    }
    private static Object call(Object o, String n) {
        try { java.lang.reflect.Method m = o.getClass().getMethod(n); m.setAccessible(true); return m.invoke(o); } catch (Throwable t) { return null; }
    }
    static Object screen(Minecraft mc) {
        Object gui = field(mc, "gui");
        if (gui != null) { Object r = call(gui, "screen"); if (r != null) return r; Object f = field(gui, "screen"); if (f != null) return f; if (hasMethod(gui, "screen")) return null; }
        return field(mc, "screen");
    }
    private static boolean hasMethod(Object o, String n) {
        for (java.lang.reflect.Method m : o.getClass().getMethods()) if (m.getName().equals(n)) return true;
        return false;
    }
    static void open(Minecraft mc, net.minecraft.client.gui.screens.Screen s) {
        try {
            Object gui = field(mc, "gui");
            if (gui != null) for (java.lang.reflect.Method m : gui.getClass().getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(gui, s); return; }
            for (java.lang.reflect.Method m : Minecraft.class.getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(mc, s); return; }
        } catch (Throwable t) { System.err.println("[Bonth] setScreen: " + t); }
    }
}
