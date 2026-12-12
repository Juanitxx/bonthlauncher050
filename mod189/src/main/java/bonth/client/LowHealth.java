package bonth.client;

import net.minecraft.client.Minecraft;

/** Aviso de poca vida: franjas rojas transparentes en los bordes de la pantalla. */
public final class LowHealth {
    private static float shown;
    private LowHealth() {}

    public static void render(Minecraft mc, int w, int h) {
        Module m = Module.LOWHP;
        float target = 0;
        if (m.on() && mc.thePlayer != null && mc.thePlayer.isEntityAlive()) {
            float hp = mc.thePlayer.getHealth();
            int hearts = (int) m.num("hearts");
            if (hp <= hearts * 2f) {
                target = 1f;
                if (m.flag("scale")) target = 0.55f + 0.45f * (1f - Math.max(0f, hp - 1f) / Math.max(1f, hearts * 2f - 1f));
            }
        }
        shown += (target - shown) * 0.12f;
        if (shown < 0.01f) return;
        float a = shown * (float) m.num("alpha") / 100f;
        if (m.flag("pulse")) a *= 0.72f + 0.28f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * Math.PI * 1.6);
        int t = Math.max(2, (int) m.num("thick"));
        t = Math.min(t, Math.min(w, h) / 2);
        for (int i = 0; i < t; i++) {
            float k = 1f - i / (float) t;
            int al = (int) (255 * a * k * k);
            if (al <= 0) continue;
            int col = (al << 24) | 0xD01818;
            Draw.fill(0, i, w, i + 1, col);
            Draw.fill(0, h - i - 1, w, h - i, col);
            Draw.fill(i, 0, i + 1, h, col);
            Draw.fill(w - i - 1, 0, w - i, h, col);
        }
    }
}
