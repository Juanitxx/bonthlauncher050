package bonth.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.model.player.PlayerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Codos y rodillas de los emotes (como Lunar): el brazo / la pierna de Minecraft es un solo bloque, asi que mientras un emote
 * dobla el codo o la rodilla se esconde la parte de vanilla y se dibuja en dos mitades de 6 px con la skin del jugador
 * (y la manga / el pantalon encima). La mitad de abajo gira en el codo / la rodilla con las pistas
 * RightForearm / LeftForearm / RightShin / LeftShin del emote (mismos angulos y mismo orden de giro que una parte de Minecraft).
 */
public final class Limbs {
    private Limbs() { }

    /** Pistas del emote: 0 brazo derecho, 1 brazo izquierdo, 2 pierna derecha, 3 pierna izquierda. */
    public static final String[] JOINT = {"RightForearm", "LeftForearm", "RightShin", "LeftShin"};

    // jugador que se esta dibujando y sus angulos (radianes: pitch, yaw, roll) o null si esa parte no se dobla
    private static AbstractClientPlayer forP;
    private static final float[][] bend = new float[4][];
    // skin del jugador (AbstractClientPlayer.getSkin()); ok = alguna vez se pudo leer (si no, no se esconde nada)
    private static Identifier tex;
    private static boolean slim, ok;

    // partes escondidas (para devolverlas tal cual)
    private static PlayerModel hidM;
    private static final boolean[] WAS = new boolean[8];

    private static ModelPart[] parts(PlayerModel m) {
        return new ModelPart[]{m.rightArm, m.rightSleeve, m.leftArm, m.leftSleeve, m.rightLeg, m.rightPants, m.leftLeg, m.leftPants};
    }

    /** Antes de posar cualquier jugador: lo que se escondio para el anterior vuelve a verse. */
    public static void unhide() {
        PlayerModel m = hidM;
        if (m == null) return;
        hidM = null;
        ModelPart[] ps = parts(m);
        for (int i = 0; i < ps.length; i++) ps[i].visible = WAS[i];
    }

    /** Desde Emotes.apply (despues de posar): angulos del codo / rodilla de este jugador; esconde las partes que se doblan. */
    public static void set(AbstractClientPlayer p, PlayerModel m, float[][] b) {
        boolean any = false;
        for (int i = 0; i < 4; i++) { bend[i] = b == null ? null : b[i]; any |= bend[i] != null; }
        forP = any ? p : null;
        if (!any || !ok) return;
        ModelPart[] ps = parts(m);
        if (hidM != m) for (int i = 0; i < ps.length; i++) WAS[i] = ps[i].visible;
        hidM = m;
        for (int i = 0; i < 4; i++) if (bend[i] != null) { ps[i * 2].visible = false; ps[i * 2 + 1].visible = false; }
    }

    /** Desde CosmeticsRender.wants: hay que dibujar las mitades de este jugador? (lee su skin con Compat). */
    static boolean want(AbstractClientPlayer p) {
        if (p == null || p != forP) return false;
        try { var sk = p.getSkin(); tex = sk.body().texturePath(); slim = String.valueOf(sk.model()).toLowerCase(java.util.Locale.ROOT).contains("slim"); }
        catch (Throwable e) { tex = null; }
        if (tex == null) return false;
        ok = true;
        return true;
    }

    // ------------------------------------------------------------------ dibujo
    // u, v de la skin (64x64) de cada parte y su capa de encima
    private static final int[][] UV = {{40, 16, 40, 32}, {32, 48, 48, 48}, {0, 16, 0, 32}, {16, 48, 0, 48}};

    static Identifier texture() { return tex; }

    /** Dibuja las extremidades dobladas (con las matrices del modelo, como los cosmeticos). */
    static void draw(PlayerModel model, PoseStack matrices, CosmeticsRender.Sink sink) {
        if (tex == null) return;
        for (int i = 0; i < 4; i++) {
            float[] b = bend[i];
            if (b == null) continue;
            ModelPart base = switch (i) { case 0 -> model.rightArm; case 1 -> model.leftArm; case 2 -> model.rightLeg; default -> model.leftLeg; };
            boolean arm = i < 2;
            float w = arm && slim ? 3f : 4f;
            float x0, x1;
            if (!arm) { x0 = -2f; x1 = 2f; }
            else if (i == 0) { x0 = slim ? -2f : -3f; x1 = 1f; }
            else { x0 = -1f; x1 = slim ? 2f : 3f; }
            float y0 = arm ? -2f : 0f, ym = y0 + 6f, y1 = y0 + 12f, cx = (x0 + x1) / 2f;
            int[] uv = UV[i];
            int dx = (int) w;
            matrices.pushPose();
            base.translateAndRotate(matrices);
            List<Look.Cube> up = new ArrayList<>(2), lo = new ArrayList<>(2);
            up.add(half(x0, y0, -2f, x1, ym, 2f, uv[0], uv[1], dx, 0));
            up.add(half(x0 - .25f, y0 - .25f, -2.25f, x1 + .25f, ym, 2.25f, uv[2], uv[3], dx, 0));
            // la mitad de abajo sube 1 px dentro de la de arriba (un poco mas fina): al doblar no se abre hueco
            lo.add(half(x0 + .03f, ym - 1f, -1.97f, x1 - .03f, y1, 1.97f, uv[0], uv[1], dx, 6));
            lo.add(half(x0 - .25f, ym, -2.25f, x1 + .25f, y1 + .25f, 2.25f, uv[2], uv[3], dx, 6));
            sink.part(matrices, up, 0f, 0f);
            matrices.pushPose();
            matrices.translate(cx / 16f, ym / 16f, 0f);
            matrices.mulPose(new org.joml.Quaternionf().rotationZYX(b[2], b[1], b[0]));
            matrices.translate(-cx / 16f, -ym / 16f, 0f);
            sink.part(matrices, lo, 0f, 0f);
            matrices.popPose();
            matrices.popPose();
        }
    }

    /** Media caja con la textura de la skin: 8 esquinas (en bloques, orden de las cajas de Minecraft) y {u, v, ancho, fondo, fila}. */
    private static Look.Cube half(float x0, float y0, float z0, float x1, float y1, float z1, int u, int v, int dx, int off) {
        float a = x0 / 16f, b = y0 / 16f, c = z0 / 16f, d = x1 / 16f, e = y1 / 16f, f = z1 / 16f;
        float[] P = {a, b, c, d, b, c, d, e, c, a, e, c, a, b, f, d, b, f, d, e, f, a, e, f};
        return new Look.Cube(0, 0, 0, 0, 0, 0, -1, 0f, 0f, 1 << 28, P, new int[]{u, v, dx, 4, off});
    }
}
