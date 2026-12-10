package bonth.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflexion tolerante: en 26.x los nombres cambian entre 26.1, 26.2 y 26.3; lo incierto se resuelve aqui y, si no existe, simplemente devuelve null (nada se rompe). */
final class R26 {
    private R26() { }

    // Cache de busquedas por clase y nombre, sin armar Strings en cada llamada (antes "m#"+nombre+"#"+n creaba basura varias veces por cuadro en el HUD).
    // Por nombre se guarda un arreglo por cantidad de argumentos: Method, MISSING o null (aun sin buscar).
    private static final java.util.concurrent.ConcurrentHashMap<Class<?>, Names> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Object MISSING = new Object();
    private static final int MAX_ARGS = 10;

    private static final class Names {
        final java.util.concurrent.ConcurrentHashMap<String, Object> fields = new java.util.concurrent.ConcurrentHashMap<>();
        final java.util.concurrent.ConcurrentHashMap<String, Object[]> methods = new java.util.concurrent.ConcurrentHashMap<>();
        final java.util.concurrent.ConcurrentHashMap<String, Object[]> publics = new java.util.concurrent.ConcurrentHashMap<>();
        final java.util.concurrent.ConcurrentHashMap<String, int[]> misses = new java.util.concurrent.ConcurrentHashMap<>();
    }

    private static Names cache(Class<?> c) {
        Names n = CACHE.get(c);
        return n != null ? n : CACHE.computeIfAbsent(c, k -> new Names());
    }

    static Object field(Object o, String n) {
        if (o == null) return null;
        Names cc = cache(o.getClass());
        Object hit = cc.fields.get(n);
        if (hit == MISSING) return null;
        if (hit instanceof Field f) { try { return f.get(o); } catch (Throwable t) { return null; } }
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try { Field f = c.getDeclaredField(n); f.setAccessible(true); cc.fields.put(n, f); return f.get(o); } catch (NoSuchFieldException e) { } catch (Throwable t) { return null; }
        }
        cc.fields.put(n, MISSING);
        miss(o.getClass().getSimpleName() + "#" + n);
        return null;
    }

    static Object call(Object o, String n, Object... a) {
        if (o == null || a.length > MAX_ARGS) return null;
        Names cc = cache(o.getClass());
        Object[] slots = cc.methods.get(n);
        if (slots == null) slots = cc.methods.computeIfAbsent(n, k -> new Object[MAX_ARGS + 1]);
        Object hit = slots[a.length];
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
                try { m.setAccessible(true); Object r = m.invoke(o, a); slots[a.length] = m; return r; } catch (java.lang.reflect.InvocationTargetException e) { slots[a.length] = m; return null; } catch (Throwable t) { }
            }
        }
        for (Method m : o.getClass().getMethods()) {
            if (!m.getName().equals(n) || m.getParameterCount() != a.length) continue;
            any = true;
            try { Object r = m.invoke(o, a); slots[a.length] = m; return r; } catch (java.lang.reflect.InvocationTargetException e) { slots[a.length] = m; return null; } catch (Throwable t) { }
        }
        // Si existe pero nunca acepta estos argumentos, tras unos intentos se deja de buscar (antes recorria la clase entera en cada cuadro).
        if (!any || giveUp(cc, n, a.length)) { slots[a.length] = MISSING; miss(o.getClass().getSimpleName() + "." + n + "/" + a.length); }
        return null;
    }

    private static final java.util.Set<String> LOGGED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** Escribe una vez en el registro del juego lo que no existe en esta version (asi se sabe que arreglar). */
    static void miss(String what) { if (LOGGED.add(what)) System.out.println("[Bonth] Falta en esta version: " + what); }

    private static boolean giveUp(Names cc, String n, int args) {
        int[] c = cc.misses.computeIfAbsent(n, k -> new int[MAX_ARGS + 1]);
        return ++c[args] >= 8;
    }

    /** Llama al primer metodo publico con ese nombre y esa cantidad de argumentos; devuelve si pudo. */
    static boolean invoke(Object o, String n, Object... a) {
        if (o == null || a.length > MAX_ARGS) return false;
        Names cc = cache(o.getClass());
        Object[] slots = cc.publics.get(n);
        if (slots == null) slots = cc.publics.computeIfAbsent(n, k -> new Object[MAX_ARGS + 1]);
        Object hit = slots[a.length];
        if (hit == MISSING) return false;
        if (hit instanceof Method m) {
            try { m.invoke(o, a); return true; }
            catch (java.lang.reflect.InvocationTargetException e) { return true; }
            catch (Throwable t) { }
        }
        boolean any = false;
        for (Method m : o.getClass().getMethods()) {
            if (!m.getName().equals(n) || m.getParameterCount() != a.length) continue;
            any = true;
            try { m.invoke(o, a); slots[a.length] = m; return true; }
            catch (java.lang.reflect.InvocationTargetException e) { slots[a.length] = m; return true; }
            catch (Throwable t) { }
        }
        if (!any || giveUp(cc, "#" + n, a.length)) { slots[a.length] = MISSING; miss(o.getClass().getSimpleName() + "." + n + "/" + a.length); }
        return false;
    }

    /** Minecraft 26.3+ usa SDL en vez de GLFW para la ventana, el teclado y el raton. Se mira sin cargar la libreria nativa. */
    private static Boolean sdl;
    static boolean sdl() {
        if (sdl == null) {
            boolean s;
            try { Class.forName("org.lwjgl.sdl.SDLVideo", false, R26.class.getClassLoader()); s = true; } catch (Throwable t) { s = false; }
            sdl = s;
        }
        return sdl;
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
        return t == null ? def : V264.str(t);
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
