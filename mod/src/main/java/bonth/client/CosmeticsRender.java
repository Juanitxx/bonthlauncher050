package bonth.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import java.util.List;
import java.util.Map;

/** Dibuja los cosmeticos (cajas de colores) pegados a cada parte del cuerpo. Igual en todas las versiones; cada version solo cambia como se llama a esto. */
public class CosmeticsRender {
    private static final Identifier WHITE = Identifier.tryParse("bonthclient" + ":" + "textures/entity/white.png");
    // Pivote de cada parte en coordenadas de Blockbench (x, y).
    private static final Map<String, float[]> PIVOT = Map.of(
        "Head", new float[]{0, 24}, "Body", new float[]{0, 24}, "RightArm", new float[]{5, 22}, "LeftArm", new float[]{-5, 22},
        "RightLeg", new float[]{1.9f, 12}, "LeftLeg", new float[]{-1.9f, 12});

    private static ModelPart part(PlayerEntityModel m, String name) {
        return switch (name) {
            case "Head" -> m.head;
            case "Body" -> m.body;
            case "RightArm" -> m.rightArm;
            case "LeftArm" -> m.leftArm;
            case "RightLeg" -> m.rightLeg;
            case "LeftLeg" -> m.leftLeg;
            default -> null;
        };
    }

    /** Cada version de Minecraft entrega las cajas a su manera (buffer directo o cola de render). */
    public interface Sink { void part(MatrixStack matrices, List<Look.Cube> cubes, float px, float py); }

    /** Cuantas veces se dibujaron cosmeticos (sirve para saber si el render de cosmeticos esta funcionando). */
    public static int drawn;

    public static void draw(PlayerEntityModel model, Look look, MatrixStack matrices, Sink sink) {
        if (look == null || look.cubeCount == 0) return;
        drawn++;
        for (Map.Entry<String, List<Look.Cube>> e : look.byPart.entrySet()) {
            ModelPart p = part(model, e.getKey());
            float[] pv = PIVOT.get(e.getKey());
            if (p == null || pv == null) continue;
            matrices.push();
            Compat.applyTransform(p, matrices);
            sink.part(matrices, e.getValue(), pv[0], pv[1]);
            matrices.pop();
        }
    }

    public static Identifier texture() { return WHITE; }

    public static void boxes(MatrixStack.Entry en, VertexConsumer vc, int light, List<Look.Cube> cubes, float px, float py) {
        for (Look.Cube c : cubes) box(en, vc, light, c, px, py);
    }

    /** Pasa de coordenadas Blockbench (x a la derecha del jugador, y arriba) a las del modelo de Minecraft (x al reves, y abajo), relativas al pivote de la parte. */
    // Giro y flotacion del cubo que se esta dibujando (los accesorios que levitan, como el platillo).
    private static boolean moving;
    private static float tCos, tSin, tDy, tAx;

    private static void box(MatrixStack.Entry en, VertexConsumer vc, int light, Look.Cube c, float px, float py) {
        moving = c.spin() != 0f || c.bob() != 0f;
        if (moving) {
            double t = System.nanoTime() / 1.0e9;
            double ang = Math.toRadians((c.spin() * t) % 360.0);
            tCos = (float) Math.cos(ang); tSin = (float) Math.sin(ang);
            tDy = (float) (-c.bob() / 16.0 * Math.sin(t * Math.PI * 2 / 2.4));
            tAx = px / 16f;
        }
        boxRaw(en, vc, light, c, px, py);
        moving = false;
    }

    private static void boxRaw(MatrixStack.Entry en, VertexConsumer vc, int light, Look.Cube c, float px, float py) {
        float xa = -(c.x0() - px) / 16f, xb = -(c.x1() - px) / 16f;
        float ya = (py - c.y0()) / 16f, yb = (py - c.y1()) / 16f;
        float za = c.z0() / 16f, zb = c.z1() / 16f;
        float x0 = Math.min(xa, xb), x1 = Math.max(xa, xb), y0 = Math.min(ya, yb), y1 = Math.max(ya, yb), z0 = Math.min(za, zb), z1 = Math.max(za, zb);
        int col = c.color();
        quad(en, vc, light, col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(en, vc, light, col, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        quad(en, vc, light, col, -1, 0, 0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        quad(en, vc, light, col, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        quad(en, vc, light, col, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(en, vc, light, col, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
    }

    private static void quad(MatrixStack.Entry en, VertexConsumer vc, int light, int argb, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vert(en, vc, light, argb, nx, ny, nz, ax, ay, az, 0f, 0f);
        vert(en, vc, light, argb, nx, ny, nz, bx, by, bz, 0f, 1f);
        vert(en, vc, light, argb, nx, ny, nz, cx, cy, cz, 1f, 1f);
        vert(en, vc, light, argb, nx, ny, nz, dx, dy, dz, 1f, 0f);
    }

    private static void vert(MatrixStack.Entry en, VertexConsumer vc, int light, int argb, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        if (moving) {
            float rx = x - tAx;
            float nx2 = nx * tCos + nz * tSin, nz2 = -nx * tSin + nz * tCos;
            x = tAx + rx * tCos + z * tSin; z = -rx * tSin + z * tCos; y += tDy;
            nx = nx2; nz = nz2;
        }
        vc.vertex(en.getPositionMatrix(), x, y, z)
            .color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, 255)
            .texture(u, v)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(light);
        Compat.normal(vc, en, nx, ny, nz);
    }
}
