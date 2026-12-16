package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Version segura de KeyMapping.setAll() (se llama al cerrar pantallas / capturar el raton).
 * En 26.3 (SDL) InputConstants.isKeyDown revienta con IndexOutOfBounds si alguna tecla tiene un codigo que SDL no conoce;
 * aqui cada tecla se lee por separado y la que falla se cuenta como "no presionada" (se escribe una vez en el log cual fue).
 */
public final class KeySafe {
    private KeySafe() { }
    private static Field all, keyField;
    private static Method isDown;
    private static boolean broken;
    private static final Set<String> logged = new HashSet<>();

    /** Siempre true: el metodo original de Minecraft no se corre nunca (es el que revienta en 26.3). */
    public static boolean setAll() {
        if (broken) return true; // sin el metodo de Minecraft (que en 26.3 revienta): las teclas se marcan al volver a pulsarlas
        try {
            if (all == null) prepare();
            Object map = all.get(null);
            if (!(map instanceof Map<?, ?> m)) { broken = true; System.err.println("[Bonth] KeySafe: key list not found"); return true; }
            Minecraft mc = Minecraft.getInstance();
            Class<?>[] pt = isDown.getParameterTypes();
            int unknown = InputConstants.UNKNOWN.getValue();
            for (Object o : m.values()) {
                if (!(o instanceof KeyMapping k)) continue;
                InputConstants.Key key = (InputConstants.Key) keyField.get(k);
                if (key == null || key.getValue() == unknown) continue;
                Object focus = R26.call(k, "shouldSetOnIngameFocus");
                if (focus instanceof Boolean b ? !b : !keyboard(key)) continue;
                boolean down = false;
                try {
                    Object[] args = new Object[pt.length];
                    for (int i = 0; i < pt.length; i++) {
                        if (pt[i] == long.class) args[i] = R26.window(mc);
                        else if (pt[i] == int.class) args[i] = key.getValue();
                        else if (pt[i] == InputConstants.Key.class) args[i] = key;
                        else args[i] = mc.getWindow();
                    }
                    down = Boolean.TRUE.equals(isDown.invoke(java.lang.reflect.Modifier.isStatic(isDown.getModifiers()) ? null : mc.getWindow(), args));
                } catch (Throwable t) {
                    String id = R26.call(k, "getName") + "=" + key.getValue();
                    if (logged.add(id)) System.err.println("[Bonth] key not valid in this Minecraft (ignored): " + id + " -> " + cause(t));
                }
                k.setDown(down);
            }
            if (Hooks.hits("keySafe") == 0) System.err.println("[Bonth] KeySafe active (replaces KeyMapping.setAll)");
            Hooks.hit("keySafe");
            return true;
        } catch (Throwable t) {
            broken = true;
            System.err.println("[Bonth] KeySafe without key reading: " + cause(t));
            return true;
        }
    }

    /** La tecla esta apretada de verdad ahora (lee el teclado, no el estado de la tecla): para el emote del bote, que le quita a W/S su efecto. */
    static boolean physical(KeyMapping k) {
        try {
            if (all == null) prepare();
            InputConstants.Key key = (InputConstants.Key) keyField.get(k);
            if (key == null || key.getValue() == InputConstants.UNKNOWN.getValue()) return false;
            if (!keyboard(key)) return k.isDown(); // raton: su estado normal
            Minecraft mc = Minecraft.getInstance();
            Class<?>[] pt = isDown.getParameterTypes();
            Object[] args = new Object[pt.length];
            for (int i = 0; i < pt.length; i++) {
                if (pt[i] == long.class) args[i] = R26.window(mc);
                else if (pt[i] == int.class) args[i] = key.getValue();
                else if (pt[i] == InputConstants.Key.class) args[i] = key;
                else args[i] = mc.getWindow();
            }
            return Boolean.TRUE.equals(isDown.invoke(Modifier.isStatic(isDown.getModifiers()) ? null : mc.getWindow(), args));
        } catch (Throwable t) { return k.isDown(); }
    }

    /** Tecla de teclado (no raton). El nombre del tipo cambia entre versiones (KEYSYM en 26.1/26.2, otro en 26.3). */
    private static boolean keyboard(InputConstants.Key key) {
        String t = String.valueOf(key.getType()).toUpperCase(java.util.Locale.ROOT);
        return !t.contains("MOUSE");
    }

    private static String cause(Throwable t) {
        while (t.getCause() != null && t.getCause() != t) t = t.getCause();
        return t.toString();
    }

    private static void prepare() throws Exception {
        for (Field f : KeyMapping.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && Map.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                Object v = f.get(null);
                if (v instanceof Map<?, ?> m && !m.isEmpty() && m.values().iterator().next() instanceof KeyMapping) { all = f; break; }
            }
        }
        for (Field f : KeyMapping.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == InputConstants.Key.class && f.getName().equals("key")) { keyField = f; break; }
        }
        if (keyField == null) for (Field f : KeyMapping.class.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == InputConstants.Key.class) { keyField = f; break; }
        }
        for (Method m : InputConstants.class.getMethods()) {
            if (m.getName().equals("isKeyDown") && m.getParameterCount() == 2 && m.getParameterTypes()[1] == int.class) { isDown = m; break; }
        }
        // 26.4: la firma cambio (o se movio a la ventana): se acepta cualquier isKeyDown con ventana / tecla
        if (isDown == null) for (Method m : InputConstants.class.getMethods()) if (m.getName().equals("isKeyDown") && Modifier.isStatic(m.getModifiers())) { isDown = m; break; }
        if (isDown == null) for (Method m : Minecraft.getInstance().getWindow().getClass().getMethods()) if (m.getName().equals("isKeyDown") && m.getParameterCount() == 1) { isDown = m; break; }
        if (all == null || keyField == null || isDown == null) throw new IllegalStateException("map=" + all + " key=" + keyField + " isKeyDown=" + isDown);
        keyField.setAccessible(true);
    }
}
