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

/** Bonth Client para Minecraft 26.x (nombres oficiales de Mojang). Etapa 1: menu con Shift derecho y HUD de FPS. */
public class Bonth26 implements ClientModInitializer {
    public static KeyMapping menuKey;
    public static final String[] NAMES = {"FPS", "Coordenadas", "Direccion", "Velocidad"};
    public static final boolean[] ON = {true, true, true, false};
    private static java.nio.file.Path file() { return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("bonth26.txt"); }
    static void load() {
        try { String t = java.nio.file.Files.readString(file()).trim(); for (int i = 0; i < ON.length && i < t.length(); i++) ON[i] = t.charAt(i) == '1'; } catch (Throwable e) { }
    }
    static void save() {
        try { StringBuilder b = new StringBuilder(); for (boolean o : ON) b.append(o ? '1' : '0'); java.nio.file.Files.writeString(file(), b.toString()); } catch (Throwable e) { }
    }

    @Override
    public void onInitializeClient() {
        load();
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bonthclient", "keys"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Abrir menu de Bonth", InputConstants.KEY_RSHIFT, cat));
        ClientTickEvents.END_CLIENT_TICK.register(Bonth26::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("bonthclient", "hud"),
            (g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                if (hidden(mc) || mc.player == null) return;
                int y = 4;
                String[] lines = new String[4];
                if (ON[0]) lines[0] = mc.getFps() + " FPS";
                if (ON[1]) lines[1] = String.format("XYZ: %.1f %.1f %.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
                if (ON[2]) { String[] d = {"Sur", "Oeste", "Norte", "Este"}; lines[2] = d[Math.floorMod(Math.round(mc.player.getYRot() / 90f), 4)]; }
                if (ON[3]) { double v = Math.hypot(mc.player.getX() - lx, mc.player.getZ() - lz) * 20; lines[3] = String.format("%.1f b/s", v); }
                lx = mc.player.getX(); lz = mc.player.getZ();
                for (String l : lines) {
                    if (l == null) continue;
                    g.fill(4, y, 12 + mc.font.width(l), y + 14, 0x90000000);
                    g.text(mc.font, l, 8, y + 3, 0xFFFFFFFF);
                    y += 16;
                }
            });
    }
    private static double lx, lz;

    private static void tick(Minecraft mc) {
        while (menuKey.consumeClick()) if (screen(mc) == null) open(mc, new BonthMenu26());
    }

    // 26.2 movio screen/setScreen/hideGui a Gui y Hud; se resuelve por reflexion para compilar en 26.1 y 26.2+.
    private static Object field(Object o, String n) {
        try { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) { try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { } } } catch (Throwable t) { }
        return null;
    }
    private static Object call(Object o, String n) {
        try { java.lang.reflect.Method m = o.getClass().getMethod(n); m.setAccessible(true); return m.invoke(o); } catch (Throwable t) { return null; }
    }
    private static Object screen(Minecraft mc) {
        Object gui = field(mc, "gui");
        if (gui != null) { Object r = call(gui, "screen"); if (r != null) return r; Object f = field(gui, "screen"); if (f != null) return f; if (hasMethod(gui, "screen")) return null; }
        return field(mc, "screen");
    }
    private static boolean hasMethod(Object o, String n) {
        for (java.lang.reflect.Method m : o.getClass().getMethods()) if (m.getName().equals(n)) return true;
        return false;
    }
    private static void open(Minecraft mc, net.minecraft.client.gui.screens.Screen s) {
        try {
            Object gui = field(mc, "gui");
            if (gui != null) for (java.lang.reflect.Method m : gui.getClass().getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(gui, s); return; }
            for (java.lang.reflect.Method m : Minecraft.class.getMethods())
                if (m.getName().equals("setScreen") && m.getParameterCount() == 1) { m.invoke(mc, s); return; }
        } catch (Throwable t) { }
    }
    private static boolean hidden(Minecraft mc) {
        try {
            Object gui = field(mc, "gui");
            Object hud = gui == null ? null : field(gui, "hud");
            if (hud != null) { Object r = call(hud, "isHidden"); if (r instanceof Boolean b) return b; }
            Object o = field(mc.options, "hideGui");
            return o instanceof Boolean b && b;
        } catch (Throwable t) { return false; }
    }
}
