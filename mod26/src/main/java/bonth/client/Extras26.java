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
        Looks.loadMine();
        Badge.load();
        Accounts.load();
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
        } catch (Throwable t) { System.err.println("[Bonth] crosshair: " + t); }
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
            // Event es la clase publica; ArrayBackedEvent (la real) no lo es y da IllegalAccessException.
            for (Method m : net.fabricmc.fabric.api.event.Event.class.getMethods())
                if (m.getName().equals("register") && m.getParameterCount() == 1) { m.invoke(event, listener); return; }
        } catch (Throwable t) { System.err.println("[Bonth] system chat: " + t); }
    }

    // ---------- tick: clima, zoom y hurt cam de respaldo ----------
    private static boolean rainSet;
    private static int pruneTick;

    private static boolean maximized, shiftDown, hurtHookKnown, hurtHookMissing;
    private static int lastHurt;
    private static float lastHp;

    static void tick(Minecraft mc) {
        Hooks.tick(mc.level != null);
        maximize(mc);
        titleShift(mc);
        if (++pruneTick % 1200 == 0) CosmeticsRender.prune(mc);
        if (mc.level == null || mc.player == null) { fovRestore(mc); return; }
        // Recibir un golpe corta el combo: sube hurtTime (aunque no haya llegado a 0) o baja la vida.
        var p = mc.player;
        float hp = p.getHealth() + p.getAbsorptionAmount();
        if (p.hurtTime > lastHurt || (lastHp > 0 && hp < lastHp - 0.01f)) Stats.combo = 0;
        lastHurt = p.hurtTime; lastHp = hp;
        weather(mc);
        clockProbe(mc);
        zoomFallback(mc);
        if (Module.HURTCAM.on()) {
            if (!hurtHookKnown) { hurtHookKnown = true; hurtHookMissing = !Hooks.has("net.minecraft.client.renderer.GameRenderer", "bobHurt"); }
            if (hurtHookMissing) {
                try { Field f = net.minecraft.world.entity.LivingEntity.class.getField("hurtTime"); f.setInt(mc.player, 0); } catch (Throwable t) { }
            }
        }
    }

    /** Al abrir el juego la ventana se maximiza (con su barra de arriba, no pantalla completa), como en 1.21.11. Solo donde existe GLFW (26.1 y 26.2). */
    private static void maximize(Minecraft mc) {
        if (maximized || R26.call(mc, "getWindow") == null) return;
        maximized = true;
        // 26.3+ usa SDL: llamar a GLFW con una ventana de SDL puede tumbar el juego de forma nativa (codigo 3221225477). Ahi no se toca.
        if (R26.sdl()) return;
        try {
            Class<?> g = Class.forName("org.lwjgl.glfw.GLFW");
            long w = (Long) g.getMethod("glfwGetCurrentContext").invoke(null);
            if (w == 0L) return;
            int maxed = (Integer) g.getMethod("glfwGetWindowAttrib", long.class, int.class).invoke(null, w, 0x00020008);
            long monitor = (Long) g.getMethod("glfwGetWindowMonitor", long.class).invoke(null, w);
            if (maxed == 0 && monitor == 0L) g.getMethod("glfwMaximizeWindow", long.class).invoke(null, w);
        } catch (Throwable t) { }
    }

    /** Shift derecho en el menu principal abre el menu de mods (se lee directo del teclado, funciona aunque la tecla este tapada). */
    private static void titleShift(Minecraft mc) {
        Object scr = Bonth26.screen(mc);
        if (!(scr instanceof BonthTitleScreen)) { shiftDown = false; return; }
        boolean shift = rawKey(mc, com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT);
        if (shift && !shiftDown) Bonth26.open(mc, new ModMenuScreen((net.minecraft.client.gui.screens.Screen) scr));
        shiftDown = shift;
    }

    private static boolean rawKey(Minecraft mc, int key) {
        for (Method m : com.mojang.blaze3d.platform.InputConstants.class.getMethods()) {
            if (!m.getName().equals("isKeyDown") || m.getParameterCount() != 2) continue;
            try {
                Object win = m.getParameterTypes()[0] == long.class ? (Object) R26.window(mc) : R26.call(mc, "getWindow");
                return (Boolean) m.invoke(null, win, key);
            } catch (Throwable t) { }
        }
        return false;
    }

    private static boolean clockProbed;

    /** Diagnostico para Time Changer en 26.x: escribe una vez en el log que metodos tiene el reloj del cliente, para poder fijar la hora con los nombres reales. */
    private static void clockProbe(Minecraft mc) {
        if (clockProbed || mc.getConnection() == null) return;
        clockProbed = true;
        try {
            Object cm = R26.call(mc.getConnection(), "clockManager");
            if (cm == null) { System.err.println("[Bonth] clock: clockManager() not found"); return; }
            StringBuilder sb = new StringBuilder("[Bonth] clock: ").append(cm.getClass().getName());
            java.util.Set<Class<?>> seen = new java.util.LinkedHashSet<>();
            java.util.ArrayDeque<Class<?>> q = new java.util.ArrayDeque<>();
            q.add(cm.getClass());
            while (!q.isEmpty()) {
                Class<?> c = q.poll();
                if (c == null || c == Object.class || !seen.add(c)) continue;
                for (Field f : c.getDeclaredFields()) sb.append("\n  campo ").append(c.getSimpleName()).append('.').append(f.getName()).append(": ").append(f.getType().getSimpleName());
                for (Method m : c.getDeclaredMethods()) sb.append("\n  ").append(c.getSimpleName()).append('.').append(m.getName()).append(java.util.Arrays.toString(m.getParameterTypes())).append(" -> ").append(m.getReturnType().getSimpleName());
                q.add(c.getSuperclass());
                for (Class<?> i : c.getInterfaces()) q.add(i);
            }
            System.err.println(sb);
        } catch (Throwable t) { System.err.println("[Bonth] clock: " + t); }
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
        if (base < 0 && !Module.ZOOM.on()) return; // nada que hacer (evita la reflexion en cada tick)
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
