package bonth.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflexion tolerante: en 26.x los nombres cambian entre 26.1, 26.2 y 26.3; lo incierto se resuelve aqui y, si no existe, simplemente devuelve null (nada se rompe). */
final class R26 {
    private R26() { }

    // Cache de busquedas: antes cada llamada recorria todos los metodos/campos de la clase (Options tiene cientos) y se hacia varias veces por cuadro en el HUD.
    private static final java.util.concurrent.ConcurrentHashMap<Class<?>, java.util.concurrent.ConcurrentHashMap<String, Object>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Object MISSING = new Object();

    private static java.util.concurrent.ConcurrentHashMap<String, Object> cache(Class<?> c) { return CACHE.computeIfAbsent(c, k -> new java.util.concurrent.ConcurrentHashMap<>()); }

    static Object field(Object o, String n) {
        if (o == null) return null;
        var cc = cache(o.getClass());
        Object hit = cc.get("f#" + n);
        if (hit == MISSING) return null;
        if (hit instanceof Field f) { try { return f.get(o); } catch (Throwable t) { return null; } }
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(n); f.setAccessible(true); cc.put("f#" + n, f); return f.get(o); } catch (NoSuchFieldException e) { } catch (Throwable t) { return null; }
        }
        cc.put("f#" + n, MISSING);
        return null;
    }

    static Object call(Object o, String n, Object... a) {
        if (o == null) return null;
        var cc = cache(o.getClass());
        String key = "m#" + n + "#" + a.length;
        Object hit = cc.get(key);
        if (hit == MISSING) return null;
        if (hit instanceof Method m) {
            try { return m.invoke(o, a); }
            catch (java.lang.reflect.InvocationTargetException e) { return null; } // el metodo si se ejecuto y fallo por dentro: no repetirlo
            catch (Throwable t) { /* argumentos de otra sobrecarga: se busca de nuevo */ }
        }
        boolean any = false;
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(n) || m.getParameterCount() != a.length) continue;
                any = true;
                try { m.setAccessible(true); Object r = m.invoke(o, a); cc.put(key, m); return r; } catch (Throwable t) { }
            }
        }
        for (Method m : o.getClass().getMethods()) {
            if (!m.getName().equals(n) || m.getParameterCount() != a.length) continue;
            any = true;
            try { Object r = m.invoke(o, a); cc.put(key, m); return r; } catch (Throwable t) { }
        }
        if (!any) cc.put(key, MISSING);
        return null;
    }

    /** Llama al primer metodo publico con ese nombre y esa cantidad de argumentos; devuelve si pudo. */
    static boolean invoke(Object o, String n, Object... a) {
        if (o == null) return false;
        for (Method m : o.getClass().getMethods()) {
            if (!m.getName().equals(n) || m.getParameterCount() != a.length) continue;
            try { m.invoke(o, a); return true; } catch (Throwable t) { }
        }
        return false;
    }

    /** Crea una pantalla de Minecraft por nombre de clase (los paquetes cambian entre versiones); null si no existe. */
    static net.minecraft.client.gui.screens.Screen make(String[] classNames, Object... args) {
        for (String n : classNames) {
            try {
                Class<?> c = Class.forName(n);
                for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
                    Class<?>[] p = k.getParameterTypes();
                    if (p.length != args.length) continue;
                    boolean ok = true;
                    for (int i = 0; i < p.length; i++) if (args[i] != null && !p[i].isInstance(args[i])) { ok = false; break; }
                    if (!ok) continue;
                    try { return (net.minecraft.client.gui.screens.Screen) k.newInstance(args); } catch (Throwable ignored) { }
                }
            } catch (Throwable ignored) { }
        }
        return null;
    }

    static boolean down(Object keyMapping) { return Boolean.TRUE.equals(call(keyMapping, "isDown")); }

    /** Texto de la tecla asignada ("F6", "End"...). */
    static String keyName(Object keyMapping, String def) {
        Object t = call(keyMapping, "getTranslatedKeyMessage");
        Object s = call(t, "getString");
        return s == null ? def : s.toString();
    }

    /** Puntero de la ventana de GLFW (handle() en versiones nuevas, getWindow() en otras). */
    static long window(Object mc) {
        Object w = call(mc, "getWindow");
        for (String n : new String[]{"handle", "getWindow"}) { Object h = call(w, n); if (h instanceof Long l) return l; }
        Object f = field(w, "window");
        return f instanceof Long l ? l : 0L;
    }

    static void clipboard(Object mc, String text) {
        call(field(mc, "keyboardHandler"), "setClipboard", text);
    }
}
