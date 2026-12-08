package bonth.client;

import net.minecraft.client.Minecraft;

/** Hitbox en 26.x: enciende la oficial del juego (F3+B, entrada de depuracion "entity_hitboxes"). No dibuja nada propio. */
class Hitbox26 {
    private static boolean on;

    static void set(Minecraft mc, boolean want) {
        if (want == on) return;
        try {
            Object list = Minecraft.class.getField("debugEntries").get(mc);
            Class<?> ents = Class.forName("net.minecraft.client.gui.components.debug.DebugScreenEntries");
            Object id = ents.getField("ENTITY_HITBOXES").get(null);
            java.lang.reflect.Method has = null, tog = null;
            for (java.lang.reflect.Method m : list.getClass().getMethods()) {
                if (m.getName().equals("isCurrentlyEnabled") && m.getParameterCount() == 1) has = m;
                if (m.getName().equals("toggleStatus") && m.getParameterCount() == 1) tog = m;
            }
            if (has == null || tog == null) return;
            if ((Boolean) has.invoke(list, id) != want) tog.invoke(list, id);
            on = want;
        } catch (Throwable t) { on = want; }
    }
}
