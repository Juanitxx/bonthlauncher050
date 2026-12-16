package bonth.client;

import net.minecraft.client.Minecraft;

/** Time Changer: la hora del dia que elijas (solo para ti). Puede usar la hora real del PC o seguir avanzando sola.
 *  Se vuelve a poner en cada cuadro, asi la hora que manda el servidor no se llega a ver. Las flechas suben y bajan la hora. */
public final class TimeChanger {
    private TimeChanger() {}
    private static double cur = -1, base = -1;

    private static double realTime() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        double hours = c.get(java.util.Calendar.HOUR_OF_DAY) + c.get(java.util.Calendar.MINUTE) / 60.0 + c.get(java.util.Calendar.SECOND) / 3600.0;
        return ((hours - 6 + 24) % 24) * 1000.0;
    }

    public static void tick(Minecraft mc) {
        Module m = Module.TIMECHANGER;
        while (BonthMod.timeUpKey != null && BonthMod.timeUpKey.isPressed()) step(m, 500);
        while (BonthMod.timeDownKey != null && BonthMod.timeDownKey.isPressed()) step(m, -500);
        if (!m.on() || mc.theWorld == null) { cur = -1; return; }
        double slider = m.num("time");
        if (slider != base || cur < 0) { base = slider; cur = slider; }
        if (m.flag("pass")) cur = (cur + m.num("speed")) % 24000.0;
        apply(mc);
    }

    private static void step(Module m, int d) {
        if (!m.on()) return;
        m.state().opts.put("time", ((m.num("time") + d) % 24000 + 24000) % 24000);
        Config.save();
    }

    public static void apply(Minecraft mc) {
        Module m = Module.TIMECHANGER;
        if (!m.on() || mc.theWorld == null) return;
        double t = m.flag("real") ? realTime() : cur >= 0 ? cur : m.num("time");
        long day = Math.floorDiv(mc.theWorld.getWorldTime(), 24000L);
        mc.theWorld.setWorldTime(day * 24000L + (long) t);
    }
}
