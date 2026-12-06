package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;

/** Gira la camara en tercera persona sin girar al personaje. */
public class FreeLook {
    public static boolean active;
    public static float yaw, pitch;
    private static Perspective before;
    /** Diagnostico: giros del mouse recibidos y veces que la camara leyo la rotacion del freelook. */
    public static int turns, camHits;

    /** Verdadero si quien pregunta la rotacion es la camara. */
    public static boolean fromCamera() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(s -> s.limit(8).anyMatch(fr -> fr.getDeclaringClass() == net.minecraft.client.render.Camera.class));
    }

    public static void start(MinecraftClient mc) {
        if (active) return;
        active = true;
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        before = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    public static void stop(MinecraftClient mc) {
        if (!active || mc == null) return;
        active = false;
        mc.options.setPerspective(before);
    }

    public static void turn(double dx, double dy) {
        turns++;
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90, 90);
    }
}
