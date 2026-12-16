package bonth.client;

import net.minecraft.client.MinecraftClient;

/** Time Changer: la hora del dia que elijas (solo para ti). Puede usar la hora real del PC o seguir avanzando sola.
 *  Las flechas (por defecto) suben y bajan la hora. Cuando el servidor manda su hora, TpsMixin la vuelve a poner al momento. */
public final class TimeChanger {
    private TimeChanger() {}
    private static double cur = -1, base = -1;

    /** Hora de Minecraft (0 = 6:00, 6000 = mediodia, 18000 = medianoche) que corresponde a la hora de tu PC. */
    private static double realTime() {
        java.time.LocalTime t = java.time.LocalTime.now();
        double hours = t.getHour() + t.getMinute() / 60.0 + t.getSecond() / 3600.0;
        return ((hours - 6 + 24) % 24) * 1000.0;
    }

    public static void tick(MinecraftClient mc) {
        Module m = Module.TIMECHANGER;
        while (Bonth.timeUpKey != null && Bonth.timeUpKey.wasPressed()) step(m, 500);
        while (Bonth.timeDownKey != null && Bonth.timeDownKey.wasPressed()) step(m, -500);
        if (!m.on() || mc.world == null) { cur = -1; return; }
        double slider = m.num("time");
        if (slider != base || cur < 0) { base = slider; cur = slider; }
        if (m.flag("pass")) cur = (cur + m.num("speed")) % 24000.0;
        apply(mc);
    }

    private static void step(Module m, int d) {
        if (!m.on()) return;
        double v = ((m.num("time") + d) % 24000 + 24000) % 24000;
        m.state().opts.put("time", v);
        Config.save();
    }

    public static void apply(MinecraftClient mc) {
        Module m = Module.TIMECHANGER;
        if (!m.on() || mc.world == null) return;
        double t = m.flag("real") ? realTime() : cur >= 0 ? cur : m.num("time");
        // se conserva el numero de dia del mundo (para el contador de dias y la luna)
        long day = Math.floorDiv(mc.world.getTimeOfDay(), 24000L);
        try { Compat.setTime(mc.world, day * 24000L + (long) t); } catch (Throwable ignored) { }
    }
}
