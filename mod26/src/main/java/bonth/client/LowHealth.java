package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Aviso de poca vida: franjas rojas transparentes en los bordes de la pantalla que se desvanecen hacia el centro. */
public class LowHealth {
    private static float shown; // aparece y desaparece suave

    public static void render(GuiGraphicsExtractor c, Minecraft mc, int w, int h) {
        Module m = Module.LOWHP;
        float target = 0;
        if (m.on() && mc.player != null && mc.player.isAlive()) {
            float hp = mc.player.getHealth();
            int hearts = (int) m.num("hearts");
            // cuenta corazones completos: con 3 corazones avisa desde 6 de vida (3 corazones enteros) hacia abajo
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
        // franjas: cada linea es mas transparente hacia el centro (curva suave)
        for (int i = 0; i < t; i++) {
            float k = 1f - i / (float) t;
            int al = (int) (255 * a * k * k);
            if (al <= 0) continue;
            int col = (al << 24) | 0xD01818;
            c.fill(0, i, w, i + 1, col);              // arriba
            c.fill(0, h - i - 1, w, h - i, col);      // abajo
            c.fill(i, 0, i + 1, h, col);              // izquierda (en las esquinas se suman: quedan un poco mas fuertes)
            c.fill(w - i - 1, 0, w - i, h, col);      // derecha
        }
    }
}
