package bonth.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Lo que en 1.21.11 hacen los mixins de la mira, el clima y el chat de sistema; en 26.x va por la API de Fabric o por reflexion para no depender de nombres que cambian. */
final class Extras26 {
    private Extras26() { }

    static void register() {
        crosshair();
        systemChat();
    }

    // ---------- mira personalizada: reemplaza el elemento CROSSHAIR del HUD ----------
    private static void crosshair() {
        try {
            HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                try {
                    if (Module.CROSSHAIR.on() && mc.player != null && isFirstPerson(mc)) {
                        Hooks.hit("crosshair");
                        Crosshair.draw(g, g.guiWidth() / 2, g.guiHeight() / 2, Crosshair.current(true));
                        return;
                    }
                } catch (Throwable t) { }
                callOriginal(original, g, delta);
            });
        } catch (Throwable t) { System.err.println("[Bonth] mira: " + t); }
    }

    private static boolean isFirstPerson(Minecraft mc) {
        Object ct = R26.call(mc.options, "getCameraType");
        Object r = R26.call(ct, "isFirstPerson");
        return !(r instanceof Boolean b) || b;
    }

    /** HudElement solo tiene un metodo abstracto; su nombre cambio entre versiones (render -> extractRenderState). */
    private static void callOriginal(HudElement original, Object g, Object delta) {
        for (Method m : HudElement.class.getMethods()) {
            if (!java.lang.reflect.Modifier.isAbstract(m.getModifiers()) || m.getParameterCount() != 2) continue;
            try { m.invoke(original, g, delta); } catch (Throwable t) { }
            return;
        }
    }

    // ---------- Nick Hider en mensajes de sistema (entra/sale, muertes...) con el evento de Fabric, por reflexion ----------
    private static void systemChat() {
        try {
            Class<?> ev = Class.forName("net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents");
            Object event = ev.getField("MODIFY_GAME").get(null);
            Class<?> iface = Class.forName("net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents$ModifyGame");
            Object listener = Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[] { iface }, (p, m, a) -> {
                if (m.getDeclaringClass() == Object.class) return switch (m.getName()) { case "hashCode" -> System.identityHashCode(p); case "equals" -> p == a[0]; default -> "BonthListener"; };
                Object msg = a[0];
                try { if (msg instanceof Component c) { Hooks.hit("system"); return Badge.hide(c); } } catch (Throwable t) { }
                return msg;
            });
            for (Method m : event.getClass().getMethods())
                if (m.getName().equals("register") && m.getParameterCount() == 1) { m.invoke(event, listener); return; }
        } catch (Throwable t) { System.err.println("[Bonth] chat de sistema: " + t); }
    }

    // ---------- tick: clima, zoom y hurt cam de respaldo ----------
    private static boolean rainSet;
    private static int pruneTick;

    static void tick(Minecraft mc) {
        Hooks.tick(mc.level != null);
        if (++pruneTick % 1200 == 0) CosmeticsRender.prune(mc);
        if (mc.level == null || mc.player == null) { fovRestore(mc); return; }
        weather(mc);
        zoomFallback(mc);
        if (Module.HURTCAM.on() && !Hooks.has("net.minecraft.client.renderer.GameRenderer", "bobHurt")) {
            try { Field f = net.minecraft.world.entity.LivingEntity.class.getField("hurtTime"); f.setInt(mc.player, 0); } catch (Throwable t) { }
        }
    }

    private static void weather(Minecraft mc) {
        if (!Module.WEATHER.on()) { rainSet = false; return; }
        int type = (int) Module.WEATHER.num("type");
        float rain = type >= 1 ? 1f : 0f, thunder = type >= 2 ? 1f : 0f;
        Object lv = mc.level;
        if (!R26.invoke(lv, "setRainLevel", rain)) R26.invoke(lv, "setRainGradient", rain);
        if (!R26.invoke(lv, "setThunderLevel", thunder)) R26.invoke(lv, "setThunderGradient", thunder);
        rainSet = true;
    }

    // Si ningun gancho de FOV se aplico en esta version, el zoom cambia la opcion FOV (20 veces por segundo) y la devuelve al soltar.
    private static int base = -1;

    private static void zoomFallback(Minecraft mc) {
        if (Hooks.hits("fov") > 0) { fovRestore(mc); return; }
        boolean pressed = Module.ZOOM.on() && Bonth.zoomKey != null && R26.down(Bonth.zoomKey) && Hooks.tickedLongEnough();
        double z = Module.ZOOM.on() ? Zoom.factor(pressed) : 1;
        try {
            Object opt = mc.options.fov();
            Field vf = opt.getClass().getDeclaredField("value");
            vf.setAccessible(true);
            if (z > 1.001) {
                if (base < 0) base = (Integer) vf.get(opt);
                vf.set(opt, Math.max(1, (int) Math.round(base / z)));
                Hooks.hit("zoomFallback");
            } else fovRestore(mc);
        } catch (Throwable t) { }
    }

    static void fovRestore(Minecraft mc) {
        if (base < 0) return;
        try {
            Object opt = mc.options.fov();
            Field vf = opt.getClass().getDeclaredField("value");
            vf.setAccessible(true);
            vf.set(opt, base);
        } catch (Throwable t) { }
        base = -1;
    }
}
