package bonth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Emote "bote": el jugador saca un bote de roble (el modelo y la textura de Minecraft) de la espalda, salta y se sienta dentro.
 * Despues lo conduce por tierra: W avanza y S retrocede a velocidad de caminar, con el movimiento REAL del jugador
 * (la fisica de Minecraft: choques con bloques, escalones, gravedad); A, D, ESPACIO, agacharse o el agua lo cancelan.
 *
 * Como se mueve de verdad: mientras dura, W y S no le llegan al movimiento normal de Minecraft; en su lugar, antes de cada
 * tick se le pone al jugador la velocidad de caminar en la direccion a la que mira, y Minecraft lo mueve con sus choques
 * (igual que al caminar, por eso el servidor lo ve como un jugador caminando). El bote y la pose sentada son visuales:
 * los ven los jugadores con Bonth Client; los demas ven al jugador caminar.
 */
public final class BoatEmote {
    private BoatEmote() { }

    public static final String ID = "bote";
    /** Duracion de la animacion de sacar el bote, saltar y sentarse (s). */
    static final double SUMMON = 1.8;
    /** Velocidad de caminar de Minecraft (bloques por tick) y de retroceder. */
    private static final double WALK = 0.2158, BACK = 0.14;
    /** Cuanto se baja el jugador para quedar sentado dentro del bote (pixeles del modelo; como al ir en un bote de verdad). */
    private static final float SEAT = 7.7f;
    static final Identifier TEX = Identifier.tryParse("minecraft:textures/entity/boat/oak.png");

    // ---------------------------------------------------------------- movimiento (solo el jugador propio)
    // W y S son el caminar NORMAL de Minecraft (asi se mueve seguro, con sus choques, escalones y gravedad); el bote solo
    // quita correr, los lados y el salto (A, D y ESPACIO cancelan el emote). Mientras saca el bote, W/S quedan quietas.
    private static boolean grabbed, locked;

    private static Object camera(Minecraft mc) { return R26.call(mc.options, "getCameraType"); }
    private static KeyMapping key(Minecraft mc, String name) { return R26.field(mc.options, name) instanceof KeyMapping k ? k : null; }

    /** El bote y el Mini Kart (KartEmote) comparten todo el manejo: W/S, girar con el raton, cancelar y la primera persona. */
    static boolean is(Look.Emote e) { return e != null && (ID.equals(e.id()) || KartEmote.ID.equals(e.id())); }

    static void onStart(Minecraft mc) { grabbed = true; locked = true; }

    static void onStop(Minecraft mc) {
        if (!grabbed) return;
        grabbed = false;
        if (locked) release(mc);
        locked = false;
    }

    /** W y S vuelven a funcionar al momento si los sigues apretando (se les quito el efecto durante la invocacion). */
    private static void release(Minecraft mc) {
        try {
            KeyMapping up = key(mc, "keyUp"), dn = key(mc, "keyDown");
            if (up != null) up.setDown(KeySafe.physical(up));
            if (dn != null) dn.setDown(KeySafe.physical(dn));
        } catch (Throwable ignored) { }
    }

    private static boolean held(KeyMapping k) { return k != null && k.isDown(); }

    /** Antes de cada tick (antes de que Minecraft mueva al jugador): controles del bote. */
    public static void preTick(Minecraft mc) {
        if (!Emotes.boatLocal()) { if (grabbed) onStop(mc); return; }
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { Emotes.stop(); return; }
        boolean ui = Bonth26.screen(mc) != null; // con el chat abierto las letras no cuentan
        boolean cancel = !ui && (held(key(mc, "keyLeft")) || held(key(mc, "keyRight")) || held(key(mc, "keyJump")));
        String pose = p.getPose().name();
        if (cancel || p.isInWater() || p.isInLava() || p.isPassenger() || p.getAbilities().flying || !p.isAlive()
            || pose.equals("FALL_FLYING") || pose.equals("GLIDING") || pose.equals("SWIMMING") || pose.equals("SLEEPING")) {
            Emotes.stop(); // ESPACIO: el salto de Minecraft sigue en este mismo tick (no se le quita la tecla)
            return;
        }
        KeyMapping sp = key(mc, "keySprint");
        if (sp != null) sp.setDown(false); // en el bote no se corre: velocidad de caminar
        if (p.isSprinting()) p.setSprinting(false);
        if (Emotes.localTime() < (Emotes.kartLocal() ? KartEmote.SUMMON : SUMMON)) { // sacando el bote / subiendose al kart: quieto
            KeyMapping up = key(mc, "keyUp"), dn = key(mc, "keyDown");
            if (up != null) up.setDown(false);
            if (dn != null) dn.setDown(false);
        } else if (locked) { locked = false; release(mc); } // ya sentado: W/S andan
    }

    /** Despues de cada tick: el bote (y el cuerpo) miran hacia donde miras, para conducir con el raton. */
    public static void postTick(Minecraft mc) {
        if (!Emotes.boatLocal() || mc.player == null) return;
        mc.player.yBodyRot = mc.player.getYRot(); mc.player.yHeadRot = mc.player.getYRot();
        if (mc.player.isSprinting()) mc.player.setSprinting(false);
    }

    // ---------------------------------------------------------------- primera persona
    /** Mi bote en primera persona: Minecraft dibuja mi cuerpo (BoatCameraMixin) sin cabeza, torso ni brazos. */
    public static boolean firstPerson() {
        try { Minecraft mc = Minecraft.getInstance(); Object c; return Emotes.boatLocal() && mc.player != null && (c = camera(mc)) != null && "FIRST_PERSON".equals(c.toString()); }
        catch (Throwable t) { return false; }
    }
    /** Modelo al que le escondi partes y como estaban: se devuelven tal cual aunque se pose otro modelo (brazos delgados). */
    private static PlayerModel hidModel;
    private static final boolean[] WAS = new boolean[8];
    /** Minecraft dibuja la mano de primera persona (BoatHandMixin): no se esconde ni se mueve. */
    public static boolean handNow;
    public static boolean fpNow;

    private static net.minecraft.client.model.geom.ModelPart[] parts(PlayerModel m) {
        return new net.minecraft.client.model.geom.ModelPart[]{m.head, m.hat, m.body, m.jacket, m.rightArm, m.leftArm, m.rightSleeve, m.leftSleeve};
    }

    public static void unhide(PlayerModel any) {
        PlayerModel m = hidModel;
        if (m == null) return;
        hidModel = null;
        var ps = parts(m);
        for (int i = 0; i < ps.length; i++) ps[i].visible = WAS[i];
    }

    private static void hide(PlayerModel m) {
        if (hidModel != null && hidModel != m) unhide(null);
        var ps = parts(m);
        if (hidModel == null) for (int i = 0; i < ps.length; i++) WAS[i] = ps[i].visible;
        hidModel = m;
        for (var pt : ps) pt.visible = false;
        fpNow = true;
    }

    /** Cada cuadro: el cuerpo (y el bote) siguen al raton aunque no haya tick todavia. */
    static void frameYaw() {
        try { Minecraft mc = Minecraft.getInstance(); if (mc.player != null && Emotes.boatLocal()) { mc.player.yBodyRot = mc.player.getYRot(); mc.player.yHeadRot = mc.player.getYRot(); } } catch (Throwable ignored) { }
    }

    // ---------------------------------------------------------------- estado visual por jugador
    /** [0]=remo (0 quieto .. 1 remando), [1]=fase de los remos, [2]=direccion (+1/-1), [3..4]=ultima x,z, [5]=edad de esa posicion, [6]=velocidad por tick, [7]=ultimo nanoTime */
    private static final Map<UUID, double[]> ST = new HashMap<>();

    public static boolean visible(AbstractClientPlayer p) { return Emotes.boatStart(p) >= 0; }

    private static double[] state(AbstractClientPlayer p) {
        double[] s = ST.computeIfAbsent(p.getUUID(), k -> new double[]{0, 0, 1, p.getX(), p.getZ(), p.tickCount, 0, System.nanoTime()});
        if (ST.size() > 64) ST.keySet().removeIf(u -> !u.equals(p.getUUID()) && (Minecraft.getInstance().level == null || Minecraft.getInstance().level.getPlayerByUUID(u) == null));
        double t = (System.currentTimeMillis() - Emotes.boatStart(p)) / 1000.0;
        long now = System.nanoTime();
        double dt = Math.max(0, Math.min(0.1, (now - s[7]) / 1e9));
        s[7] = now;
        double vel;
        {
            if (p.tickCount != (int) s[5]) {
                int ticks = Math.max(1, Math.min(10, p.tickCount - (int) s[5]));
                double dx = (p.getX() - s[3]) / ticks, dz = (p.getZ() - s[4]) / ticks, yaw = Math.toRadians(p.yBodyRot);
                s[6] = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
                s[3] = p.getX(); s[4] = p.getZ(); s[5] = p.tickCount;
            }
            vel = s[6];
        }
        double target = t >= SUMMON && Math.abs(vel) > 0.03 ? 1 : 0;
        if (Math.abs(vel) > 0.03) s[2] = Math.signum(vel);
        s[0] += (target - s[0]) * (1 - Math.exp(-dt * 7));
        s[1] += dt * 7.85 * s[0] * s[2]; // como los remos de Minecraft: pi/8 por tick
        return s;
    }

    private static double clamp01(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    private static double ease(double x) { x = clamp01(x); return x * x * (3 - 2 * x); }
    private static double seg(double t, double a, double b) { return ease((t - a) / (b - a)); }
    private static double lerp(double a, double b, double k) { return a + (b - a) * k; }

    // ---------------------------------------------------------------- pose del jugador (se llama despues de que Minecraft coloque el modelo)
    static void pose(AbstractClientPlayer p, PlayerModel m) {
        if (Emotes.kartStart(p) >= 0) { // Mini Kart: sentado al volante
            KartEmote.pose(p, m);
            if (p == Minecraft.getInstance().player && !handNow && firstPerson()) hide(m);
            return;
        }
        double t = (System.currentTimeMillis() - Emotes.boatStart(p)) / 1000.0;
        double[] s = state(p);
        double ride = s[0], ph = s[1];
        // sentado: piernas hacia delante como en un bote de Minecraft (y se mezclan con la pose de pie mientras salta)
        double sit = seg(t, 1.2, 1.6), tuck = Math.sin(Math.PI * clamp01((t - 1.15) / 0.45));
        float legP = (float) lerp(0, -1.4137, sit) - (float) (0.55 * tuck), legY = (float) (0.314 * sit), legR = (float) (0.0785 * sit);
        m.rightLeg.xRot = legP; m.rightLeg.yRot = legY; m.rightLeg.zRot = legR;
        m.leftLeg.xRot = legP; m.leftLeg.yRot = -legY; m.leftLeg.zRot = -legR;
        // brazos: atras y arriba (sacan el bote) -> sobre la cabeza -> delante (lo dejan en el suelo) -> sentado (con los remos)
        double aUp = seg(t, 0.0, 0.35), aLift = seg(t, 0.35, 0.8), aFront = seg(t, 0.8, 1.2), aSeat = seg(t, 1.25, 1.65);
        // atras por encima del hombro (agarra el bote) -> arriba (lo sube) -> delante (lo baja) -> sentado
        double armP = lerp(lerp(lerp(lerp(0, -3.35, aUp), -2.95, aLift), -1.05, aFront), -0.63, aSeat);
        double armR = 0.22 * aUp * (1 - aSeat);
        // remando: los brazos siguen el mango de los remos; quieto: respiran un poco
        double row = Math.sin(-ph);
        double idle = t > SUMMON ? Math.sin(t * 1.6) * 0.03 : 0;
        float rP = (float) (armP + aSeat * (ride * (-0.35 + 0.32 * row) + idle));
        float rY = (float) (aSeat * ride * 0.18 * Math.cos(-ph + 1));
        m.rightArm.xRot = rP; m.rightArm.yRot = -rY; m.rightArm.zRot = (float) armR;
        m.leftArm.xRot = rP; m.leftArm.yRot = rY; m.leftArm.zRot = (float) -armR;
        // cuerpo: se inclina un poco al levantar el bote y acompana el remo
        double lean = 0.18 * Math.sin(Math.PI * clamp01((t - 0.7) / 0.6)) + aSeat * ride * 0.08 * (row + 0.6);
        m.body.xRot = (float) lean;
        if (t > SUMMON) m.head.xRot += (float) (Math.sin(t * 1.6 + 0.8) * 0.02);
        // salto: sube y baja; al caer queda mas abajo (sentado dentro del bote) con un rebote chiquito
        double y = SEAT * sit - 9 * Math.sin(Math.PI * clamp01((t - 1.15) / 0.45)) + 0.9 * Math.sin(Math.PI * clamp01((t - 1.6) / 0.22));
        float dy = (float) y;
        m.head.y += dy; m.body.y += dy;
        m.rightArm.y += dy; m.leftArm.y += dy;
        m.rightLeg.y += dy; m.leftLeg.y += dy;
        // sentado, las piernas salen de la cadera hacia delante (como en el bote de Minecraft)
        m.rightLeg.z -= (float) (1.0 * sit); m.leftLeg.z -= (float) (1.0 * sit);
        if (p == Minecraft.getInstance().player && !handNow && firstPerson()) hide(m); // primera persona: solo bote y piernas
    }

    // ---------------------------------------------------------------- el bote (modelo de Minecraft con su textura)
    /** Donde dibujar: el mismo hueco que los cosmeticos (CosmeticsRender), con la textura del bote. */
    public interface Out { void boxes(PoseStack m, List<Look.Cube> cubes); }

    private static final List<Look.Cube> HULL = new ArrayList<>();
    static {
        // BoatEntityModel de Minecraft (26.x: igual que en 1.21.11): piezas, pivotes, giros y coordenadas de la textura (128x64)
        part(HULL, 0, 3, 1, (float) (Math.PI / 2), 0, 0, 0, 0, -14, -9, -3, 28, 16, 3);   // fondo
        part(HULL, -15, 4, 4, 0, (float) (Math.PI * 1.5), 0, 0, 19, -13, -7, -1, 18, 6, 2); // atras
        part(HULL, 15, 4, 0, 0, (float) (Math.PI / 2), 0, 0, 27, -8, -7, -1, 16, 6, 2);     // delante
        part(HULL, 0, 4, -9, 0, (float) Math.PI, 0, 0, 35, -14, -7, -1, 28, 6, 2);          // derecha
        part(HULL, 0, 4, 9, 0, 0, 0, 0, 43, -14, -7, -1, 28, 6, 2);                         // izquierda
    }

    /** Una caja del modelo de Minecraft ya girada (pivote + giro ZYX), en bloques; la textura con el mismo orden de caras que Minecraft. */
    private static void part(List<Look.Cube> out, float px, float py, float pz, float pitch, float yaw, float roll, int u, int v,
                             float x, float y, float z, float sx, float sy, float sz) {
        float f = x + sx, g = y + sy, h = z + sz;
        float[][] c = {{x, y, z}, {f, y, z}, {f, g, z}, {x, g, z}, {x, y, h}, {f, y, h}, {f, g, h}, {x, g, h}};
        float[] P = new float[24];
        double cx = Math.cos(pitch), sxn = Math.sin(pitch), cy = Math.cos(yaw), syn = Math.sin(yaw), cz = Math.cos(roll), szn = Math.sin(roll);
        for (int i = 0; i < 8; i++) {
            double a = c[i][0], b = c[i][1], d = c[i][2];
            double b1 = b * cx - d * sxn, d1 = b * sxn + d * cx;       // X
            double a2 = a * cy + d1 * syn, d2 = -a * syn + d1 * cy;     // Y
            double a3 = a2 * cz - b1 * szn, b3 = a2 * szn + b1 * cz;    // Z
            P[i * 3] = (float) ((a3 + px) / 16.0); P[i * 3 + 1] = (float) ((b3 + py) / 16.0); P[i * 3 + 2] = (float) ((d2 + pz) / 16.0);
        }
        out.add(new Look.Cube(0, 0, 0, 0, 0, 0, -1, 0f, 0f, 1 << 29, P, new int[]{u, v, (int) sx, (int) sy, (int) sz}));
    }

    /** Remos de Minecraft con el mismo movimiento (fase en radianes; lado 0 = izquierdo, 1 = derecho). */
    private static void paddles(List<Look.Cube> out, double ph) {
        for (int side = 0; side < 2; side++) {
            double k1 = (Math.sin(-ph) + 1) / 2, k2 = (Math.sin(-ph + 1) + 1) / 2;
            float pitch = (float) lerp(-Math.PI / 3, -Math.PI / 12, k1), yaw = (float) lerp(-Math.PI / 4, Math.PI / 4, k2);
            if (side == 1) yaw = (float) (Math.PI - yaw);
            float pz = side == 0 ? 9 : -9, roll = (float) (Math.PI / 16);
            int v = side == 0 ? 0 : 20;
            part(out, 3, -5, pz, pitch, yaw, roll, 62, v, -1, 0, -5, 2, 2, 18);
            part(out, 3, -5, pz, pitch, yaw, roll, 62, v, side == 0 ? -1.001f : 0.001f, -3, 8, 1, 6, 7);
        }
    }

    /** Dibuja el bote de este jugador (en el espacio del modelo del jugador: y hacia abajo, pies en y = 1.5). */
    static void render(AbstractClientPlayer p, PoseStack m, Out out) {
        long st = Emotes.boatStart(p);
        if (st < 0 || TEX == null) return;
        double t = (System.currentTimeMillis() - st) / 1000.0;
        double[] s = ST.get(p.getUUID());
        double ph = s == null ? 0 : s[1];
        // recorrido: detras de la espalda (de pie, la proa abajo) -> encima de la cabeza (boca abajo) -> delante en el suelo -> debajo del jugador
        double k1 = seg(t, 0.35, 0.8), k2 = seg(t, 0.8, 1.2), k3 = seg(t, 1.2, 1.5);
        double oy = lerp(lerp(lerp(-0.75, -1.9, k1), 0, k2), 0, k3);
        double oz = lerp(lerp(lerp(0.55, 0.0, k1), -0.95, k2), 0, k3);
        double pitch = lerp(lerp(90, 180, k1), 360, k2);
        double scale = lerp(0.15, 1, seg(t, 0, 0.35)); // aparece poco a poco en la espalda
        double land = 0.035 * Math.sin(Math.PI * clamp01((t - 1.6) / 0.22)); // se hunde un poquito al caer el jugador
        m.pushPose();
        m.translate(0f, 1.501f, 0f);
        m.scale(1f / 0.9375f, 1f / 0.9375f, 1f / 0.9375f);
        m.translate(0f, (float) (oy + land), (float) oz);
        m.translate(0f, -0.28f, 0f);
        if (pitch % 360 != 0) m.mulPose(new org.joml.Matrix4f().rotation(com.mojang.math.Axis.XP.rotationDegrees((float) pitch)));
        m.scale((float) scale, (float) scale, (float) scale);
        m.translate(0f, 0.28f, 0f);
        m.translate(0f, -0.375f, 0f);
        m.mulPose(new org.joml.Matrix4f().rotation(com.mojang.math.Axis.YP.rotationDegrees(90f)));
        List<Look.Cube> cubes = new ArrayList<>(HULL);
        if (t > 1.45) paddles(cubes, ph);
        out.boxes(m, cubes);
        m.popPose();
    }
}
