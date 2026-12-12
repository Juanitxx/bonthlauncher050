package bonth.client;

import net.minecraft.client.Minecraft;

/** Nick Hider: el nombre falso que se muestra en vez del tuyo. */
public final class Badge {
    private Badge() {}
    public static String nick() { String n = Config.data.nick; return n == null || n.trim().isEmpty() ? "Jugador" : n.trim(); }
    public static String self() { Minecraft mc = Minecraft.getMinecraft(); return mc.getSession() == null ? "" : mc.getSession().getUsername(); }
    /** Cambia tu nombre real por el falso dentro de un texto. */
    public static String hide(String s) {
        if (s == null || !Module.NICKHIDER.on()) return s;
        String me = self();
        return me.isEmpty() ? s : s.replace(me, nick());
    }
}
