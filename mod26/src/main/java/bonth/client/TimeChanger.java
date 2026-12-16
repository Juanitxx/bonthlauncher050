package bonth.client;

import net.minecraft.client.Minecraft;

/** Time Changer (26.x): la hora del dia que elijas (solo para ti). TimeLevelMixin hace que el mundo del cliente lea esta hora;
 *  ademas se intenta fijarla directo por si la version tiene setDayTime. Las flechas (por defecto) suben y bajan la hora. */
public final class TimeChanger {
    private TimeChanger() {}
    private static double cur = -1, base = -1;

    private static double realTime() {
        java.time.LocalTime t = java.time.LocalTime.now();
        double hours = t.getHour() + t.getMinute() / 60.0 + t.getSecond() / 3600.0;
        return ((hours - 6 + 24) % 24) * 1000.0;
    }

    private static double value() {
        Module m = Module.TIMECHANGER;
        return m.flag("real") ? realTime() : cur >= 0 ? cur : m.num("time");
    }

    public static void tick(Minecraft mc) {
        Module m = Module.TIMECHANGER;
        while (Bonth.timeUpKey != null && Bonth.timeUpKey.consumeClick()) step(m, 500);
        while (Bonth.timeDownKey != null && Bonth.timeDownKey.consumeClick()) step(m, -500);
        if (!m.on() || mc.level == null) { cur = -1; return; }
        double slider = m.num("time");
        if (slider != base || cur < 0) { base = slider; cur = slider; }
        if (m.flag("pass")) cur = (cur + m.num("speed")) % 24000.0;
        try {
            long day = Math.floorDiv(Compat.dayTime(mc), 24000L);
            R26.invoke(mc.level, "setDayTime", day * 24000L + (long) value());
        } catch (Throwable ignored) { }
    }

    private static void step(Module m, int d) {
        if (!m.on()) return;
        m.state().opts.put("time", ((m.num("time") + d) % 24000 + 24000) % 24000);
        Config.save();
    }

    /** Hora que debe leer el mundo del cliente, o Long.MIN_VALUE para dejar la del servidor. */
    public static long override(long orig) {
        if (!Module.TIMECHANGER.on()) return Long.MIN_VALUE;
        return Math.floorDiv(orig, 24000L) * 24000L + (long) value();
    }
}
