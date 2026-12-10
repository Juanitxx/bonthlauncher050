package bonth.client;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Puentes para que el mismo codigo compile en 26.1 - 26.4.
 * En 26.4: extractRenderState(GuiGraphicsExtractor) ya no recibe mouseX/mouseY/delta, HudElement recibe solo los graficos
 * y FormattedText.getString() cambio. Aqui se resuelve sin tocar el resto del mod.
 */
public final class V264 {
    private V264() { }

    /** Texto de un Component en cualquier version (getString() o getString(int)). */
    private static volatile Method STR0, STR1;
    public static String str(Object c) {
        if (c == null) return "";
        try {
            Method m = STR0;
            if (m == null && STR1 == null) {
                for (Method x : net.minecraft.network.chat.FormattedText.class.getMethods()) {
                    if (!x.getName().equals("getString") || x.getReturnType() != String.class) continue;
                    if (x.getParameterCount() == 0) STR0 = x; else if (x.getParameterCount() == 1 && x.getParameterTypes()[0] == int.class) STR1 = x;
                }
                m = STR0;
            }
            if (m != null) return (String) m.invoke(c);
            if (STR1 != null) return (String) STR1.invoke(c, Integer.MAX_VALUE);
        } catch (Throwable t) { }
        return String.valueOf(c);
    }

    /** Posicion del raton en coordenadas de la interfaz (para 26.4, donde ya no llega como parametro). */
    public static int[] mouse() {
        try {
            Minecraft mc = Minecraft.getInstance();
            var w = mc.getWindow();
            double sx = (double) w.getGuiScaledWidth() / Math.max(1, w.getScreenWidth()), sy = (double) w.getGuiScaledHeight() / Math.max(1, w.getScreenHeight());
            return new int[] { (int) (mc.mouseHandler.xpos() * sx), (int) (mc.mouseHandler.ypos() * sy) };
        } catch (Throwable t) { return new int[] { 0, 0 }; }
    }

    /** Crea un HudElement sin importar cuantos parametros tenga su metodo (2 hasta 26.3, 1 en 26.4). */
    public static HudElement hud(BiConsumer<GuiGraphicsExtractor, Object> draw) {
        return (HudElement) Proxy.newProxyInstance(HudElement.class.getClassLoader(), new Class<?>[] { HudElement.class }, (p, m, a) -> {
            if (m.getDeclaringClass() == Object.class) return switch (m.getName()) { case "hashCode" -> System.identityHashCode(p); case "equals" -> a != null && p == a[0]; default -> "BonthHud"; };
            if (m.isDefault()) return java.lang.reflect.InvocationHandler.invokeDefault(p, m, a);
            if (a != null && a.length >= 1 && a[0] instanceof GuiGraphicsExtractor g) draw.accept(g, a.length > 1 ? a[1] : null);
            return null;
        });
    }

    /** Llama al HudElement original con los argumentos que pida su version. */
    public static void callHud(HudElement original, Object g, Object delta) {
        for (Method m : HudElement.class.getMethods()) {
            if (!java.lang.reflect.Modifier.isAbstract(m.getModifiers())) continue;
            try {
                if (m.getParameterCount() == 2) m.invoke(original, g, delta);
                else if (m.getParameterCount() == 1) m.invoke(original, g);
                else continue;
            } catch (Throwable t) { }
            return;
        }
    }
}
