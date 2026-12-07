package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.Vec3d;
import java.util.Map;

/** Emotes: movimiento del cuerpo del jugador segun pistas {base, amplitud, frecuencia, fase, grados/s}. */
public class Emotes {
    private record Active(Look.Emote emote, long start) {}
    private static Active local;

    /** Veces que se aplico un emote al modelo (diagnostico). */
    public static int applied;

    public static boolean active() { return local != null; }

    public static void play(Look.Emote e) {
        local = new Active(e, System.currentTimeMillis());
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) FreeLook.start(mc); // la camara pasa a free look para ver el emote
        Cloud.sendEmote(e.id());
    }

    public static void stop() {
        if (local == null) return;
        local = null;
        FreeLook.stop(MinecraftClient.getInstance());
        Cloud.sendEmote("");
    }

    /** Mi emote se corta al agacharme, caminar o cuando termina. */
    public static void tick(MinecraftClient mc) {
        if (local == null) return;
        if (mc.player == null) { local = null; return; }
        double t = (System.currentTimeMillis() - local.start) / 1000.0;
        Vec3d v = mc.player.getVelocity();
        boolean moving = t > 0.3 && v.x * v.x + v.z * v.z > 0.004;
        if (mc.player.isSneaking() || moving || (!local.emote.loop() && t > local.emote.dur() + 0.6)) stop();
    }

    private static Active of(AbstractClientPlayerEntity p) {
        if (p == MinecraftClient.getInstance().player) return local;
        Looks.Remote r = Looks.REMOTE.get(p.getName().getString().toLowerCase());
        if (r == null || r.look == null || r.emoteId == null) return null;
        Look.Emote e = r.look.emote(r.emoteId);
        return e == null ? null : new Active(e, r.emoteStart);
    }

    private static double angle(double[] tr, double t) { return tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + tr[4] * t; }

    private static void blend(ModelPart part, double[][] tr, double t, double k) {
        part.pitch += (float) ((Math.toRadians(angle(tr[0], t)) - part.pitch) * k);
        part.yaw += (float) ((Math.toRadians(angle(tr[1], t)) - part.yaw) * k);
        part.roll += (float) ((Math.toRadians(angle(tr[2], t)) - part.roll) * k);
    }

    /** Se llama justo despues de que Minecraft coloque el modelo del jugador. */
    public static void apply(AbstractClientPlayerEntity p, PlayerEntityModel m) {
        FreeLook.headFix(p, m);
        Active a = of(p);
        if (a == null) return;
        Look.Emote e = a.emote;
        applied++;
        double t = (System.currentTimeMillis() - a.start) / 1000.0;
        if (!e.loop() && t > e.dur() + 0.6) return;
        double k = Math.min(1.0, t / 0.25);
        if (!e.loop() && t > e.dur()) k = Math.max(0.0, 1.0 - (t - e.dur()) / 0.3);
        double tc = e.loop() ? t : Math.min(t, e.dur());
        for (Map.Entry<String, double[][]> en : e.tracks().entrySet()) {
            ModelPart part = switch (en.getKey()) {
                case "Head" -> m.head;
                case "Body" -> m.body;
                case "RightArm" -> m.rightArm;
                case "LeftArm" -> m.leftArm;
                case "RightLeg" -> m.rightLeg;
                case "LeftLeg" -> m.leftLeg;
                default -> null;
            };
            if (part != null) blend(part, en.getValue(), tc, k);
        }
        // Las capas de ropa copian la parte base: se vuelven a copiar con el emote aplicado.
        layer(m.hat, m.head, "hat");
        layer(m.jacket, m.body, "jacket");
        layer(m.leftSleeve, m.leftArm, "left_sleeve");
        layer(m.rightSleeve, m.rightArm, "right_sleeve");
        layer(m.leftPants, m.leftLeg, "left_pants");
        layer(m.rightPants, m.rightLeg, "right_pants");
    }

    /** En las versiones nuevas la capa de ropa es hija de la parte base (ya la sigue sola); copiarla otra vez la duplicaria. */
    static void layer(ModelPart dst, ModelPart src, String name) {
        if (src.hasChild(name)) return;
        Compat.copy(dst, src);
    }
}
