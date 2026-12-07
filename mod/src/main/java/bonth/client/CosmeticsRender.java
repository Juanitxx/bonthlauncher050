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

    // ---- Movimiento de la capa (como la de vanilla) y modo elitros ----
    private static float swing = 6f, lean, wingOpen;
    private static boolean wearingElytra;
    // Estado por jugador: [0]=swing, [1]=lean, [2]=alas abiertas, [3..5]=ultima posicion, [6]=edad (tick) de esa posicion, [7..9]=velocidad por tick
    private static final Map<java.util.UUID, double[]> SMOOTH = new java.util.HashMap<>();

    /** Se llama justo antes de dibujar un jugador: calcula como se mueve su capa (segun su velocidad) y si lleva elitros. */
    public static void motion(net.minecraft.client.network.AbstractClientPlayerEntity p) {
        try {
            double[] st = SMOOTH.computeIfAbsent(p.getUuid(), k -> new double[]{6, 0, 0, p.getX(), p.getY(), p.getZ(), p.age, 0, 0, 0});
            if (p.age != (int) st[6]) {
                int dt = Math.max(1, Math.min(10, p.age - (int) st[6]));
                st[7] = (p.getX() - st[3]) / dt; st[8] = (p.getY() - st[4]) / dt; st[9] = (p.getZ() - st[5]) / dt;
                st[3] = p.getX(); st[4] = p.getY(); st[5] = p.getZ(); st[6] = p.age;
            }
            double dx = st[7], dy = st[8], dz = st[9];
            double yaw = Math.toRadians(p.bodyYaw);
            double fwd = dx * -Math.sin(yaw) + dz * Math.cos(yaw), side = dx * Math.cos(yaw) + dz * Math.sin(yaw);
            double target = 6 + Math.max(-8, Math.min(70, fwd * 130));
            if (p.isSneaking()) target += 20;
            if (dy < -0.08) target += Math.min(35, -dy * 70);
            float flutter = (float) (Math.sin(System.nanoTime() / 1.0e9 * 7 + p.getId()) * (Math.abs(fwd) > 0.03 ? 3.5 : 0.8));
            double tl = Math.max(-22, Math.min(22, side * 110));
            boolean elytra = p.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(net.minecraft.item.Items.ELYTRA);
            String pose = p.getPose().name();
            boolean glide = pose.equals("FALL_FLYING") || pose.equals("GLIDING");
            st[0] += (target - st[0]) * 0.18; st[1] += (tl - st[1]) * 0.18; st[2] += ((glide ? 1.0 : 0.0) - st[2]) * 0.15;
            swing = (float) st[0] + flutter; lean = (float) st[1]; wingOpen = (float) st[2]; wearingElytra = elytra;
        } catch (Throwable t) { swing = 6f; lean = 0f; wingOpen = 0f; wearingElytra = false; }
    }

    private static void rot(MatrixStack m, float x, float y, float z, float degX, float degZ) {
        m.translate(x, y, z);
        if (degX != 0f) m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(degX));
        if (degZ != 0f) m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(degZ));
        m.translate(-x, -y, -z);
    }

    /** Parte una caja que cruza el centro en dos (para poder separar el ala izquierda de la derecha). */
    private static void split(List<Look.Cube> in, List<Look.Cube> left, List<Look.Cube> right) {
        for (Look.Cube c : in) {
            if (c.x0() >= 0) right.add(c);
            else if (c.x1() <= 0) left.add(c);
            else {
                left.add(new Look.Cube(c.x0(), c.y0(), c.z0(), 0f, c.y1(), c.z1(), c.color(), c.spin(), c.bob(), c.kind()));
                right.add(new Look.Cube(0f, c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), c.color(), c.spin(), c.bob(), c.kind()));
            }
        }
    }

    public static void draw(PlayerEntityModel model, Look look, MatrixStack matrices, Sink sink) {
        if (look == null || look.cubeCount == 0) return;
        drawn++;
        for (Map.Entry<String, List<Look.Cube>> e : look.byPart.entrySet()) {
            ModelPart p = part(model, e.getKey());
            float[] pv = PIVOT.get(e.getKey());
            if (p == null || pv == null) continue;
            List<Look.Cube> fixed = new java.util.ArrayList<>(), capeCubes = new java.util.ArrayList<>();
            for (Look.Cube c : e.getValue()) (c.kind() == 1 ? capeCubes : fixed).add(c);
            matrices.push();
            Compat.applyTransform(p, matrices);
            if (!fixed.isEmpty()) sink.part(matrices, fixed, pv[0], pv[1]);
            if (!capeCubes.isEmpty()) {
                if (!wearingElytra) {
                    // Capa: cuelga de los hombros y se mueve con la velocidad, como la de vanilla.
                    matrices.push();
                    rot(matrices, 0f, 0f, 2f / 16f, swing, lean);
                    sink.part(matrices, capeCubes, pv[0], pv[1]);
                    matrices.pop();
                } else {
                    // Elitros: la misma capa se parte en dos alas que se abren al planear.
                    List<Look.Cube> left = new java.util.ArrayList<>(), right = new java.util.ArrayList<>();
                    split(capeCubes, left, right);
                    float zA = 14f + 40f * wingOpen, xA = 12f + 30f * wingOpen;
                    if (!right.isEmpty()) { matrices.push(); rot(matrices, -1f / 16f, 0f, 2f / 16f, xA, zA); sink.part(matrices, right, pv[0], pv[1]); matrices.pop(); }
                    if (!left.isEmpty()) { matrices.push(); rot(matrices, 1f / 16f, 0f, 2f / 16f, xA, -zA); sink.part(matrices, left, pv[0], pv[1]); matrices.pop(); }
                }
            }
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
