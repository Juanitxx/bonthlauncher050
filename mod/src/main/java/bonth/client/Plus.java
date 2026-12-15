package bonth.client;

/** Bonth+: el + al lado de la B. Su color cambia cada mes de suscripcion (12 colores; el mes 12 es arcoiris). */
public final class Plus {
    private Plus() {}
    public static final int[] COLORS = {0xFF4D4D, 0xFF8A3D, 0xFFD23F, 0x7CFF6B, 0x2EE6A6, 0x39C5FF, 0x4D7CFF, 0x9B5CFF, 0xFF5CE1, 0xFFFFFF, 0xFFB800, 0};

    /** Meses de Bonth+ de un jugador (0 = no tiene). */
    public static int months(String name) {
        if (name == null || name.isEmpty()) return 0;
        Looks.Remote r = Looks.REMOTE.get(name.toLowerCase());
        int remote = r == null ? 0 : r.plus;
        // Tu propio nombre: lo que dice el launcher (bonth-look.json) o, si no lo trae, lo que diga el servidor
        String self = "";
        try { self = net.minecraft.client.MinecraftClient.getInstance().getSession().getUsername(); } catch (Throwable t) { }
        if (name.equalsIgnoreCase(Looks.myName) || name.equalsIgnoreCase(self)) return Math.max(Looks.myPlus, remote);
        return remote;
    }

    /** Color RGB del + para esos meses. */
    public static int color(int months) {
        int m = Math.max(1, Math.min(12, months));
        if (m == 12) return java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000L) / 4000f, 0.65f, 1f) & 0xFFFFFF;
        return COLORS[m - 1];
    }
}
