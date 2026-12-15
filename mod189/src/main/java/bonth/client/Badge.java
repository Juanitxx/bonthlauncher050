package bonth.client;

import net.minecraft.client.Minecraft;

/** Nick Hider: el nombre falso que se muestra en vez del tuyo. */
public final class Badge {
    private Badge() {}
    /** Nombre falso que se muestra en vez del tuyo (Nick Hider). Si no escribiste uno, sale "Jugador" / "Player" / "Jogador" segun el idioma. */
    public static String nick() {
        String n = Config.data.nick == null ? "" : Config.data.nick.trim();
        if (n.isEmpty() || n.equals("Jugador") || n.equals("Player") || n.equals("Jogador")) return new String[]{"Jugador", "Player", "Jogador"}[Math.max(0, Math.min(2, Tr.lang()))];
        return n;
    }
    public static String self() { Minecraft mc = Minecraft.getMinecraft(); return mc.getSession() == null ? "" : mc.getSession().getUsername(); }
    /** Cambia tu nombre real por el falso dentro de un texto. */
    public static String hide(String s) {
        if (s == null || !Module.NICKHIDER.on()) return s;
        String me = self();
        return me.isEmpty() ? s : s.replace(me, nick());
    }
}
