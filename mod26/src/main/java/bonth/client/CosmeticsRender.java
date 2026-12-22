package bonth.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.Map;

/** Dibuja los cosmeticos (cajas de colores) pegados a cada parte del cuerpo. Igual en todas las versiones; cada version solo cambia como se llama a esto. */
public class CosmeticsRender {
    private static final Identifier WHITE = Identifier.tryParse("bonthclient" + ":" + "textures/entity/white.png");
    // Pivote de cada parte en coordenadas de Blockbench (x, y).
    private static final Map<String, float[]> PIVOT = Map.of(
        "Head", new float[]{0, 24}, "Body", new float[]{0, 24}, "RightArm", new float[]{5, 22}, "LeftArm", new float[]{-5, 22},
        "RightLeg", new float[]{1.9f, 12}, "LeftLeg", new float[]{-1.9f, 12});

    private static ModelPart part(PlayerModel m, String name) {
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
    public interface Sink { void part(PoseStack matrices, List<Look.Cube> cubes, float px, float py); }

    /** Cuantas veces se dibujaron cosmeticos (sirve para saber si el render de cosmeticos esta funcionando). */
    public static int drawn;

    // ---- Movimiento de la capa (como la de vanilla) y modo elitros ----
    private static float swing = 6f, lean, wingOpen, wingAng = 10f;
    private static boolean wearingElytra;
    // Estado por jugador: [0]=swing, [1]=lean, [2]=alas abiertas, [3..5]=ultima posicion, [6]=edad (tick) de esa posicion, [7..9]=velocidad por tick
    /** Se suma una vez por fotograma desde el HUD; sirve para repartir el presupuesto de jugadores dibujados. */
    public static int frame;
    /** En 26.x no hay un contador por fotograma desde el HUD (se oculta con F1): se usa el reloj en tramos de 5 ms, que equivale a un fotograma. */
    private static int nowFrame() { return (int) (System.nanoTime() / 5_000_000L); }
    private static int seenFrame = -1, used;

    /** Olvida a los jugadores que ya se fueron para que el mapa no crezca. */
    public static void prune(net.minecraft.client.Minecraft mc) {
        if (mc.level == null) { SMOOTH.clear(); MiniMe.prune(mc); return; }
        SMOOTH.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
        MiniMe.prune(mc);
    }

    private static final Map<java.util.UUID, double[]> SMOOTH = new java.util.HashMap<>();

    /** Se llama justo antes de dibujar un jugador: calcula como se mueve su capa (segun su velocidad) y si lleva elitros. */
    public static boolean motion(net.minecraft.client.player.AbstractClientPlayer p, Look look) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        // Optimizacion para mucha gente: lejos (mas de 36 bloques) no se dibujan; si hay mas de 12 jugadores con cosmeticos en pantalla, solo los cercanos (10 bloques) siguen con detalle y nunca pasan de 24.
        if (mc.player != null && p != mc.player) {
            double d2 = p.distanceToSqr(mc.player);
            if (d2 > 36 * 36) return false;
            int fr = nowFrame();
            if (seenFrame != fr) { seenFrame = fr; used = 0; }
            used++;
            if (used > 24 || (used > 12 && d2 > 10 * 10)) return false;
        }
        boolean wings = look.hasWings();
        if (!look.hasCape() && !wings) { wearingElytra = false; return true; }
        try {
            double[] st = SMOOTH.computeIfAbsent(p.getUUID(), k -> new double[]{6, 0, 0, p.getX(), p.getY(), p.getZ(), p.tickCount, 0, 0, 0});
            if (p.tickCount != (int) st[6]) {
                int dt = Math.max(1, Math.min(10, p.tickCount - (int) st[6]));
                st[7] = (p.getX() - st[3]) / dt; st[8] = (p.getY() - st[4]) / dt; st[9] = (p.getZ() - st[5]) / dt;
                st[3] = p.getX(); st[4] = p.getY(); st[5] = p.getZ(); st[6] = p.tickCount;
            }
            double dx = st[7], dy = st[8], dz = st[9];
            double yaw = Math.toRadians(p.yBodyRot);
            double fwd = dx * -Math.sin(yaw) + dz * Math.cos(yaw), side = dx * Math.cos(yaw) + dz * Math.sin(yaw);
            double target = 9 + Math.max(-8, Math.min(80, fwd * 190));
            if (p.isShiftKeyDown()) target += 20;
            if (dy < -0.08) target += Math.min(35, -dy * 70);
            float flutter = (float) (Math.sin(System.nanoTime() / 1.0e9 * 7 + p.getId()) * (Math.abs(fwd) > 0.03 ? 3.5 : 0.8));
            double tl = Math.max(-22, Math.min(22, side * 110));
            boolean elytra = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA);
            String pose = p.getPose().name();
            boolean glide = pose.equals("FALL_FLYING") || pose.equals("GLIDING");
            st[0] += (target - st[0]) * 0.22; st[1] += (tl - st[1]) * 0.18; st[2] += ((glide ? 1.0 : 0.0) - st[2]) * 0.15;
            swing = (float) st[0] + flutter; lean = (float) st[1]; wingOpen = (float) st[2]; wearingElytra = elytra;
            // Alas: aleteo suave en reposo; al correr o caer se pliegan hacia atras (usa el mismo vaiven suavizado de la capa).
            double tw = System.nanoTime() / 1.0e9;
            wingAng = (float) (9 + 7 * Math.sin(tw * 2.3 + p.getId()) + Math.max(0, Math.min(55, st[0] - 9)) * 0.5 + 25 * st[2]);
        } catch (Throwable t) { swing = 9f; lean = 0f; wingOpen = 0f; wearingElytra = false; wingAng = 10f; }
        return true;
    }

    private static void rotY(PoseStack m, float x, float z, float deg) {
        m.translate(x, 0f, z);
        m.mulPose(new org.joml.Matrix4f().rotation(com.mojang.math.Axis.YP.rotationDegrees(deg)));
        m.translate(-x, 0f, -z);
    }

    private static void rot(PoseStack m, float x, float y, float z, float degX, float degZ) {
        m.translate(x, y, z);
        if (degX != 0f) m.mulPose(new org.joml.Matrix4f().rotation(com.mojang.math.Axis.XP.rotationDegrees(degX)));
        if (degZ != 0f) m.mulPose(new org.joml.Matrix4f().rotation(com.mojang.math.Axis.ZP.rotationDegrees(degZ)));
        m.translate(-x, -y, -z);
    }

    // Lo que se dibuja del jugador actual (lo decide wants() justo antes de draw()).
    private static boolean cosOk;
    private static net.minecraft.client.player.AbstractClientPlayer boatFor;

    /** Antes de dibujar un jugador: hay que dibujar algo? (sus cosmeticos y/o el bote del emote). */
    private static boolean limbsOk;
    private static net.minecraft.client.player.AbstractClientPlayer miniFor;
    public static boolean wants(net.minecraft.client.player.AbstractClientPlayer p, Look al) {
        BoatEmote.fpNow = false; // ya pasaron el casco, la mano y la capa de este jugador
        // Lejos no se ven los detalles: a mas de 48 bloques los cosmeticos de otros no se dibujan, y a mas de 16 llevan menos piezas
        var me = net.minecraft.client.Minecraft.getInstance().player;
        double far2 = me == null || p == me ? 0 : p.distanceToSqr(me);
        pBudget = p == me ? Integer.MAX_VALUE : far2 > 16 * 16 ? 2500 : 7000;
        cosOk = al != null && far2 < 48 * 48 && (al.cubeCount > 0 || al.minime || al.bear) && motion(p, al) && !(p == net.minecraft.client.Minecraft.getInstance().player && BoatEmote.firstPerson()); // en primera persona con el bote no se dibujan
        boatFor = BoatEmote.visible(p) ? p : null;
        miniFor = cosOk && (al.minime || al.bear) ? p : null; // Mini-Me en el hombro derecho
        limbsOk = Limbs.want(p); // codos y rodillas del emote (se dibujan con la skin)
        return cosOk || boatFor != null || limbsOk;
    }

    public static void draw(PlayerModel model, Look look, PoseStack matrices, Sink sink) {
        net.minecraft.client.player.AbstractClientPlayer bp = boatFor;
        boatFor = null;
        if (bp != null) {
            try { BoatEmote.render(bp, matrices, (m, cubes) -> { override = BoatEmote.TEX; try { sink.part(m, cubes, 0f, 0f); } finally { override = null; } }); }
            catch (Throwable ignored) { }
        }
        if (limbsOk) {
            limbsOk = false;
            try { Limbs.draw(model, matrices, (m, cubes, px, py) -> { override = Limbs.texture(); try { sink.part(m, cubes, px, py); } finally { override = null; } }); }
            catch (Throwable ignored) { }
        }
        boolean ok = cosOk;
        cosOk = false;
        net.minecraft.client.player.AbstractClientPlayer mp = miniFor;
        miniFor = null;
        if (ok && mp != null && look != null && look.bear) { try { MiniMe.drawBear(model, matrices, mp, sink, look.bearKind); } catch (Throwable ignored) { } }
        else if (ok && mp != null) {
            Identifier st;
            try { st = mp.getSkin().body().texturePath(); } catch (Throwable e) { st = null; }
            final Identifier skinTex = st;
            if (skinTex != null) try { MiniMe.draw(model, matrices, mp, (m, cubes, px, py) -> { override = skinTex; try { sink.part(m, cubes, px, py); } finally { override = null; } }, sink); }
            catch (Throwable ignored) { }
        }
        if (!ok || look == null || look.cubeCount == 0) return;
        drawn++;
        for (Map.Entry<String, Look.Parts> e : look.parts().entrySet()) {
            ModelPart p = part(model, e.getKey());
            float[] pv = PIVOT.get(e.getKey());
            if (p == null || pv == null) continue;
            Look.Parts parts = e.getValue();
            matrices.pushPose();
            p.translateAndRotate(matrices);
            if (!parts.fixed.isEmpty()) sink.part(matrices, parts.fixed, pv[0], pv[1]);
            if (!parts.cape.isEmpty()) {
                if (!wearingElytra) {
                    // Capa: cuelga de los hombros y se mueve con la velocidad, como la de vanilla.
                    matrices.pushPose();
                    rot(matrices, 0f, 0f, 2f / 16f, swing, lean);
                    sink.part(matrices, parts.cape, pv[0], pv[1]);
                    if (look.capeImg != null && look.imgCube != null && "Body".equals(e.getKey())) {
                        Identifier it = CapeImages.get(look.capeImg);
                        if (it != null) { override = it; try { sink.part(matrices, look.imgCube, pv[0], pv[1]); } finally { override = null; } }
                    }
                    matrices.popPose();
                } else {
                    // Elitros: la misma capa se parte en dos alas que se abren al planear.
                    float zA = 14f + 40f * wingOpen, xA = 12f + 30f * wingOpen;
                    if (!parts.right.isEmpty()) { matrices.pushPose(); rot(matrices, -1f / 16f, 0f, 2f / 16f, xA, zA); sink.part(matrices, parts.right, pv[0], pv[1]); matrices.popPose(); }
                    if (!parts.left.isEmpty()) { matrices.pushPose(); rot(matrices, 1f / 16f, 0f, 2f / 16f, xA, -zA); sink.part(matrices, parts.left, pv[0], pv[1]); matrices.popPose(); }
                }
            }
            // Alas con movimiento: cada una gira desde su bisagra en la espalda.
            if (!parts.wingR.isEmpty()) { matrices.pushPose(); rotY(matrices, -1f / 16f, 2.2f / 16f, wingAng); sink.part(matrices, parts.wingR, pv[0], pv[1]); matrices.popPose(); }
            if (!parts.wingL.isEmpty()) { matrices.pushPose(); rotY(matrices, 1f / 16f, 2.2f / 16f, -wingAng); sink.part(matrices, parts.wingL, pv[0], pv[1]); matrices.popPose(); }
            matrices.popPose();
        }
    }

    /** Textura con la que se dibuja la siguiente parte (la de una capa con imagen, o la blanca de los cubos). */
    private static Identifier override;
    static final Identifier WHITE_TEX = WHITE;
    public static Identifier texture() { return override != null ? override : WHITE; }

    public static void boxes(PoseStack.Pose en, VertexConsumer vc, int light, List<Look.Cube> cubes, float px, float py) {
        // Presupuesto por fotograma: con muchos jugadores muy detallados juntos, los ultimos se dibujan mas sencillos en vez de bajar los FPS.
        int fr = nowFrame();
        if (budgetFrame != fr) { budgetFrame = fr; budget = 16000; }
        // Solo cuentan las piezas que se dibujan de verdad: de una pieza animada (como las cintas del Frost Ribbon) solo se dibuja su cuadro actual.
        if (budget <= 0) return;
        long ms = System.nanoTime() / 1_000_000L;
        for (Look.Cube c : cubes) {
            if ((c.kind() & (1 << 29)) != 0) { uvBox(en, vc, light, c); continue; }
            if ((c.kind() & (1 << 28)) != 0) { skinHalf(en, vc, light, c); continue; }
            if ((c.kind() & (1 << 27)) != 0) { texW = 64f; texH = 64f; try { uvBox(en, vc, light, c); } finally { texW = 128f; texH = 64f; } continue; } // caja con la skin (Mini-Me)
            if ((c.kind() & (1 << 30)) != 0) { imgQuad(en, vc, light, c, px, py, ms); continue; }
            if (c.poly() == null && c.pcol() != null && !inWin(c.pcol(), ms)) continue; // fuera de su momento (Duck Hat)
            int n = (c.kind() >> 14) & 63;
            if (n > 1 && ((c.kind() >> 8) & 63) != (int) ((ms / (((c.kind() >> 20) & 255) * 25L)) % n)) continue; // capa animada: solo el cuadro actual
            if (--budget < 0 || --pBudget < 0) return;
            box(en, vc, light, c, px, py);
        }
    }

    /** Pasa de coordenadas Blockbench (x a la derecha del jugador, y arriba) a las del modelo de Minecraft (x al reves, y abajo), relativas al pivote de la parte. */
    // Giro y flotacion del cubo que se esta dibujando (los accesorios que levitan, como el platillo).
    private static final float[] PX = new float[4], PY = new float[4], PZ = new float[4];
    private static int budgetFrame = -1, budget, pBudget = Integer.MAX_VALUE;
    private static boolean moving;
    private static float tCos, tSin, tDy, tAx;

    private static void box(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c, float px, float py) {
        moving = c.spin() != 0f || c.bob() != 0f;
        if (moving) {
            double t = System.nanoTime() / 1.0e9;
            double ang = Math.toRadians((c.spin() * t) % 360.0);
            tCos = (float) Math.cos(ang); tSin = (float) Math.sin(ang);
            tDy = (float) (-c.bob() / 16.0 * Math.sin(t * Math.PI * 2 / 2.4));
            tAx = px / 16f;
        }
        if (c.poly() != null) polyRaw(en, vc, light, c, px, py); else boxRaw(en, vc, light, c, px, py);
        moving = false;
    }

    /** Poligono con color por vertice (superficies lisas: plumas, telas, gorros). Se dibuja una sola vez; la capa no usa culling. */
    private static void polyRaw(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c, float px, float py) {
        float[] v = c.poly(); int[] col = c.pcol();
        float[] X = PX, Y = PY, Z = PZ; // sin crear arreglos en cada pieza (menos basura = menos tirones)
        for (int i = 0; i < 4; i++) { X[i] = -(v[i * 3] - px) / 16f; Y[i] = (py - v[i * 3 + 1]) / 16f; Z[i] = v[i * 3 + 2] / 16f; }
        float ax = X[1] - X[0], ay = Y[1] - Y[0], az = Z[1] - Z[0], bx = X[3] - X[0], by = Y[3] - Y[0], bz = Z[3] - Z[0];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) return;
        nx /= len; ny /= len; nz /= len;
        for (int i = 0; i < 4; i++) vert(en, vc, light, col[i], nx, ny, nz, X[i], Y[i], Z[i], i == 0 || i == 3 ? 0f : 1f, i < 2 ? 0f : 1f);
    }

    /** Capa con imagen: una sola cara por fuera con el cuadro actual de la tira (spin = cuadros, bob = ms por cuadro). */
    private static void imgQuad(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c, float px, float py, long ms) {
        float x0 = -(c.x1() - px) / 16f, x1 = -(c.x0() - px) / 16f, y0 = (py - c.y1()) / 16f, y1 = (py - c.y0()) / 16f, z = c.z1() / 16f;
        int n = Math.max(1, (int) c.spin()), fr = (int) ((ms / Math.max(30L, (long) c.bob())) % n);
        float v0 = fr / (float) n, v1 = (fr + 1) / (float) n;
        // (x1 = izquierda del jugador = columna 0 de la imagen; arriba = y menor)
        vert(en, vc, light, 0xFFFFFFFF, 0, 0, 1, x1, y0, z, 0f, v0);
        vert(en, vc, light, 0xFFFFFFFF, 0, 0, 1, x1, y1, z, 0f, v1);
        vert(en, vc, light, 0xFFFFFFFF, 0, 0, 1, x0, y1, z, 1f, v1);
        vert(en, vc, light, 0xFFFFFFFF, 0, 0, 1, x0, y0, z, 1f, v0);
    }

    /** Caja con la textura de Minecraft (el bote del emote): 8 esquinas ya giradas (en bloques) y las coordenadas de la textura
     *  con el mismo orden de caras que las cajas de Minecraft (ModelPart.Cuboid), textura de 128x64. */
    private static void uvBox(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c) {
        float[] P = c.poly(); int[] t = c.pcol();
        if (P == null || P.length < 24 || t == null || t.length < 5) return;
        float u = t[0], v = t[1], dx = t[2], dy = t[3], dz = t[4];
        float j = u, k = u + dz, l = u + dz + dx, m = u + dz + dx + dx, n = u + dz + dx + dz, o = u + dz + dx + dz + dx;
        float pp = v, q = v + dz, r = v + dz + dy;
        float cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < 8; i++) { cx += P[i * 3]; cy += P[i * 3 + 1]; cz += P[i * 3 + 2]; }
        cx /= 8; cy /= 8; cz /= 8;
        uvFace(en, vc, light, P, 5, 4, 0, 1, k, pp, l, q, cx, cy, cz); // abajo
        uvFace(en, vc, light, P, 2, 3, 7, 6, l, q, m, pp, cx, cy, cz); // arriba
        uvFace(en, vc, light, P, 0, 4, 7, 3, j, q, k, r, cx, cy, cz); // oeste
        uvFace(en, vc, light, P, 1, 0, 3, 2, k, q, l, r, cx, cy, cz); // norte
        uvFace(en, vc, light, P, 5, 1, 2, 6, l, q, n, r, cx, cy, cz); // este
        uvFace(en, vc, light, P, 4, 5, 6, 7, n, q, o, r, cx, cy, cz); // sur
    }

    /** Media extremidad con la textura de la skin (64x64): mismas caras que la caja del brazo / la pierna de Minecraft,
     *  pero los lados solo con 6 filas (las de arriba, o las de abajo si off = 6). pcol = {u, v, ancho, fondo, fila}. */
    private static void skinHalf(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c) {
        float[] P = c.poly(); int[] t = c.pcol();
        if (P == null || P.length < 24 || t == null || t.length < 5) return;
        float u = t[0], v = t[1], dx = t[2], dz = t[3], off = t[4];
        float j = u, k = u + dz, l = u + dz + dx, m = u + dz + dx + dx, n = u + dz + dx + dz, o = u + dz + dx + dz + dx;
        float pp = v, q = v + dz, s0 = q + off, s1 = s0 + 6f;
        float cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < 8; i++) { cx += P[i * 3]; cy += P[i * 3 + 1]; cz += P[i * 3 + 2]; }
        cx /= 8; cy /= 8; cz /= 8;
        texW = 64f; texH = 64f;
        try {
            uvFace(en, vc, light, P, 5, 4, 0, 1, k, pp, l, q, cx, cy, cz);
            uvFace(en, vc, light, P, 2, 3, 7, 6, l, q, m, pp, cx, cy, cz);
            uvFace(en, vc, light, P, 0, 4, 7, 3, j, s0, k, s1, cx, cy, cz);
            uvFace(en, vc, light, P, 1, 0, 3, 2, k, s0, l, s1, cx, cy, cz);
            uvFace(en, vc, light, P, 5, 1, 2, 6, l, s0, n, s1, cx, cy, cz);
            uvFace(en, vc, light, P, 4, 5, 6, 7, n, s0, o, s1, cx, cy, cz);
        } finally { texW = 128f; texH = 64f; }
    }
    private static float texW = 128f, texH = 64f;

    private static void uvFace(PoseStack.Pose en, VertexConsumer vc, int light, float[] P, int a, int b, int c, int d,
                               float u1, float v1, float u2, float v2, float cx, float cy, float cz) {
        float ax = P[a * 3], ay = P[a * 3 + 1], az = P[a * 3 + 2];
        float e1x = P[b * 3] - ax, e1y = P[b * 3 + 1] - ay, e1z = P[b * 3 + 2] - az, e2x = P[d * 3] - ax, e2y = P[d * 3 + 1] - ay, e2z = P[d * 3 + 2] - az;
        float nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) return;
        nx /= len; ny /= len; nz /= len;
        float fx = (ax + P[c * 3]) / 2 - cx, fy = (ay + P[c * 3 + 1]) / 2 - cy, fz = (az + P[c * 3 + 2]) / 2 - cz;
        if (nx * fx + ny * fy + nz * fz < 0) { nx = -nx; ny = -ny; nz = -nz; } // la normal hacia fuera de la caja
        float W = texW, H = texH;
        vert(en, vc, light, 0xFFFFFFFF, nx, ny, nz, ax, ay, az, u2 / W, v1 / H);
        vert(en, vc, light, 0xFFFFFFFF, nx, ny, nz, P[b * 3], P[b * 3 + 1], P[b * 3 + 2], u1 / W, v1 / H);
        vert(en, vc, light, 0xFFFFFFFF, nx, ny, nz, P[c * 3], P[c * 3 + 1], P[c * 3 + 2], u1 / W, v2 / H);
        vert(en, vc, light, 0xFFFFFFFF, nx, ny, nz, P[d * 3], P[d * 3 + 1], P[d * 3 + 2], u2 / W, v2 / H);
    }

    private static void boxRaw(PoseStack.Pose en, VertexConsumer vc, int light, Look.Cube c, float px, float py) {
        float xa = -(c.x0() - px) / 16f, xb = -(c.x1() - px) / 16f;
        float ya = (py - c.y0()) / 16f, yb = (py - c.y1()) / 16f;
        float za = c.z0() / 16f, zb = c.z1() / 16f;
        float x0 = Math.min(xa, xb), x1 = Math.max(xa, xb), y0 = Math.min(ya, yb), y1 = Math.max(ya, yb), z0 = Math.min(za, zb), z1 = Math.max(za, zb);
        int col = c.color();
        // Cajas muy finas (dibujos en pixeles): solo se ven las dos caras grandes, asi se dibuja 3 veces menos.
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        if (dz <= 0.02f && dz <= dx && dz <= dy) {
            quad(en, vc, light, col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
            quad(en, vc, light, col, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
            return;
        }
        int h = (c.kind() >> 2) & 63;
        if ((h & 1) == 0) quad(en, vc, light, col, 0, 0, -1, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        if ((h & 2) == 0) quad(en, vc, light, col, 0, 0, 1, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        if ((h & 8) == 0) quad(en, vc, light, col, -1, 0, 0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        if ((h & 4) == 0) quad(en, vc, light, col, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        if ((h & 32) == 0) quad(en, vc, light, col, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        if ((h & 16) == 0) quad(en, vc, light, col, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
    }

    private static void quad(PoseStack.Pose en, VertexConsumer vc, int light, int argb, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vert(en, vc, light, argb, nx, ny, nz, ax, ay, az, 0f, 0f);
        vert(en, vc, light, argb, nx, ny, nz, bx, by, bz, 0f, 1f);
        vert(en, vc, light, argb, nx, ny, nz, cx, cy, cz, 1f, 1f);
        vert(en, vc, light, argb, nx, ny, nz, dx, dy, dz, 1f, 0f);
    }

    private static void vert(PoseStack.Pose en, VertexConsumer vc, int light, int argb, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        if (moving) {
            float rx = x - tAx;
            float nx2 = nx * tCos + nz * tSin, nz2 = -nx * tSin + nz * tCos;
            x = tAx + rx * tCos + z * tSin; z = -rx * tSin + z * tCos; y += tDy;
            nx = nx2; nz = nz2;
        }
        vc.addVertex(en.pose(), x, y, z)
            .setColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, 255)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(en, nx, ny, nz);
    }

    /** True si ms cae dentro de alguna ventana de w = {periodo, desde, hasta, ...}. */
    static boolean inWin(int[] w, long ms) {
        if (w.length < 3 || w[0] <= 0) return true;
        long r = ms % w[0];
        for (int i = 1; i + 1 < w.length; i += 2) if (r >= w[i] && r < w[i + 1]) return true;
        return false;
    }
}
