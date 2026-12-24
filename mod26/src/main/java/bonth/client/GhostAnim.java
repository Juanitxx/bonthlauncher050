package bonth.client;

import java.util.Random;

/**
 * Ghost: fantasmita enojado de hombro con un cuchillo (poses, caras y cajas; sin nada de Minecraft: el mismo archivo va en todas las versiones, Java 8).
 * Mismo esqueleto y convenciones que el Mini-Me / Brown Bear (MiniAnim): grados [pitch, yaw, roll] de las partes de Minecraft.
 * Flota junto a la cabeza, mira alrededor, te mira mal, se enfurece dando cuchilladas al aire, se duerme un ratito,
 * se asusta cuando saltas (y rebota al caer) y apunala el aire cuando tu pegas. Las cajas estan en coordenadas del visor.
 */
public final class GhostAnim {
    private GhostAnim() { }

    public static final int OPEN = 0, BIG = 1, MAD = 2, SHUT = 3, HALF = 4;
    public static final int M_FROWN = 0, M_OPEN = 1, M_O = 2, M_SLEEP = 3;
    private static final int HEAD = MiniAnim.HEAD, BODY = MiniAnim.BODY, RARM = MiniAnim.RARM, LARM = MiniAnim.LARM;

    /** Lo que se dibuja ademas de la pose: cara, marca de enojo, Zzz, picos de la sabana y chispitas. */
    public static final class Out {
        public int eyes, mouth;
        public boolean anger;
        public float scale = 0.66f;
        public double flapT, zzzT = -1, now;
    }

    public static final class Brain {
        int scene = -1, last = -1;
        double start, next = -1, lastNow = -1, swingAt = -9, landAt = -9, flap;
        boolean wasAir;
        float moveW, sprintW, airW, swimW, flyW;
        final Random rnd;
        public Brain(long seed) { rnd = new Random(seed); }
    }

    private static final int LOOK = 0, RAGE = 1, SLEEPY = 2;
    private static final double[] DUR = {5.6, 3.8, 7.4};

    private static float sm(double x) { x = Math.max(0, Math.min(1, x)); return (float) (x * x * (3 - 2 * x)); }
    private static void add(MiniAnim.Pose o, int i, double p, double y, double r) { o.a[i][0] += (float) p; o.a[i][1] += (float) y; o.a[i][2] += (float) r; }
    private static final double[][] LOOKK = {{0, 0, 0, 0}, {0.6, -6, 42, 14}, {1.6, -6, 42, 14}, {2.2, 4, -18, -10}, {2.9, 4, -18, -10}, {3.5, -4, -46, 10}, {4.8, -4, -46, 10}, {5.4, 0, 0, 0}, {9, 0, 0, 0}};

    /** Una vez por cuadro y por jugador. now en segundos. */
    public static void update(Brain b, MiniAnim.Input in, double now, MiniAnim.Pose o, Out g) {
        double dt = b.lastNow < 0 ? 0.05 : Math.max(0, Math.min(0.2, now - b.lastNow));
        b.lastNow = now;
        for (int i = 0; i < 10; i++) { o.a[i][0] = 0; o.a[i][1] = 0; o.a[i][2] = 0; }
        o.a[RARM][0] = -8; o.a[RARM][2] = -14; o.a[LARM][0] = -8; o.a[LARM][2] = 14;
        o.root[0] = o.root[1] = o.root[2] = 0; o.sx = 9.0f; o.sy = 21.4f; o.sz = 1.2f; o.book = 0; o.pencil = false; o.lids = false; o.mouth = false; o.cookie = 0; o.pouch = false;
        g.now = now; g.anger = false; g.zzzT = -1; g.scale = 0.66f; g.mouth = M_FROWN;
        double c = now % 3.7;
        g.eyes = c < 0.13 || (((long) Math.floor(now / 3.7)) % 3 == 1 && c > 0.3 && c < 0.42) ? SHUT : OPEN;
        float bob = 0, k = 1;
        boolean calm = false;

        boolean busy = in.moving || in.sprint || in.air || in.swim || in.fly;
        if (b.scene >= 0 && (busy || now - b.start > DUR[b.scene])) { b.last = b.scene; b.scene = -1; b.next = now + 6 + b.rnd.nextDouble() * 8; }
        if (b.next < 0) b.next = now + 3 + b.rnd.nextDouble() * 5;
        if (!busy && b.scene < 0 && now >= b.next) { int s; do s = b.rnd.nextInt(3); while (s == b.last); b.scene = s; b.start = now; }
        double t = now - b.start;
        if (b.scene == LOOK) { // mira alrededor, ladea la cabeza y luego te mira mal
            int i = 0; while (i < LOOKK.length - 2 && t >= LOOKK[i + 1][0]) i++;
            double[] a = LOOKK[i], q = LOOKK[i + 1]; float kk = sm((t - a[0]) / (q[0] - a[0]));
            add(o, HEAD, a[1] + (q[1] - a[1]) * kk, a[2] + (q[2] - a[2]) * kk, a[3] + (q[3] - a[3]) * kk);
            if (t > 4.0 && t < 4.8) { g.eyes = MAD; g.anger = true; }
        } else if (b.scene == RAGE) { // se enfurece: tiembla, salta y da cuchilladas al aire
            double on = sm(t / 0.3) * sm((3.6 - t) / 0.4), stab = Math.max(0, Math.sin(t * 9)) * on, hop = Math.abs(Math.sin(t * Math.PI * 2.2)) * on;
            g.eyes = MAD; g.mouth = M_OPEN; bob += (float) (1.6 * hop); k *= (float) (1 + 0.05 * Math.sin(t * 17) * on);
            add(o, RARM, -95 * stab - 10, 0, -10); add(o, LARM, -30 * on, 0, 30); add(o, HEAD, 6 * on, 6 * Math.sin(t * 31) * on, 0);
            o.root[0] += (float) (8 * on); o.root[2] += (float) (4 * Math.sin(t * 27) * on);
            g.anger = on > 0.3;
        } else if (b.scene == SLEEPY) { // le da sueno, cabecea, se duerme un ratito y se despierta de golpe
            double d = sm(t / 1.6), wake = t > 6.0 ? sm((t - 6.0) / 0.5) : 0, s = d * (1 - wake);
            double nod = t > 1.0 && t < 2.2 ? 8 * Math.sin((t - 1.0) / 1.2 * Math.PI) * (t < 1.6 ? 1 : 0.6) : 0;
            g.eyes = t < 0.8 ? OPEN : t < 1.9 ? (Math.sin(t * 9) > 0.6 ? SHUT : HALF) : t < 6.1 ? SHUT : t < 6.4 ? BIG : OPEN;
            g.mouth = g.eyes == SHUT ? M_SLEEP : g.eyes == BIG ? M_O : M_FROWN;
            double shake = t > 6.0 && t < 6.6 ? 9 * Math.sin((t - 6.0) * 30) * (1 - (t - 6.0) / 0.6) : 0;
            if (t > 2.2 && t < 6.0) g.zzzT = t;
            calm = s > 0.5;
            o.root[0] += (float) (16 * s + nod); o.root[2] += (float) (-5 * s);
            add(o, HEAD, 4 * s, shake, 5 * s); add(o, RARM, 10 * s, 0, 8 * s); add(o, LARM, 10 * s, 0, -8 * s);
            bob += (float) (-0.8 * s);
        }

        // flota, se mece y aletea los bracitos
        double fl = calm ? 0.45 : 1;
        add(o, RARM, 6 * Math.sin(now * 2.6) * fl, 0, -6 * Math.sin(now * 2.6 + 0.6) * fl);
        add(o, LARM, 6 * Math.sin(now * 2.6 + 1.2) * fl, 0, 6 * Math.sin(now * 2.6 + 1.8) * fl);
        add(o, HEAD, 2 * Math.sin(now * 1.3), 4 * Math.sin(now * 0.7), 3 * Math.sin(now * 0.9));
        bob += (float) ((calm ? 0.35 : 0.7) * Math.sin(now * 2.0));
        o.root[2] += (float) (4 * Math.sin(now * 1.1) * fl);
        b.flap += dt * (calm ? 0.55 : 1); g.flapT = b.flap;

        // cuando pegas: el tambien apunala el aire
        if (in.swing && now - b.swingAt > 0.5) b.swingAt = now;
        double sw = now - b.swingAt;
        if (sw < 0.55) { double kk = sm(sw / 0.12) * (1 - sm((sw - 0.3) / 0.25)); add(o, RARM, -95 * kk, 0, 0); g.eyes = MAD; g.anger = true; }

        // movimiento del jugador (encima de todo)
        float r = (float) Math.min(1, dt * 6);
        b.moveW += ((in.moving ? 1 : 0) - b.moveW) * r;
        b.sprintW += ((in.sprint ? 1 : 0) - b.sprintW) * r;
        b.airW += ((in.air && !in.swim && !in.fly ? 1 : 0) - b.airW) * r;
        b.swimW += ((in.swim ? 1 : 0) - b.swimW) * r;
        b.flyW += ((in.fly ? 1 : 0) - b.flyW) * r;
        if (b.moveW > 0.01) { double st = Math.sin(now * 7.5); o.root[2] += (float) (5 * st * b.moveW); o.root[0] += 4 * b.moveW; bob += (float) (0.5 * Math.abs(st) * b.moveW); }
        if (b.sprintW > 0.01) { o.root[0] += 8 * b.sprintW; add(o, RARM, 20 * b.sprintW, 0, 0); add(o, LARM, 20 * b.sprintW, 0, 0); }
        // salto: se asusta (ojos grandes, bracitos arriba), se queda un pelito atras y rebota al caer
        boolean air = in.air && !in.swim && !in.fly;
        if (b.wasAir && !air) b.landAt = now;
        b.wasAir = air;
        if (b.airW > 0.05) {
            g.eyes = BIG; g.mouth = M_O;
            add(o, RARM, -62 * b.airW, 0, -16 * b.airW); add(o, LARM, -62 * b.airW, 0, 16 * b.airW);
            o.root[0] -= 8 * b.airW; bob += (in.rising ? -0.8f : 0.6f) * b.airW;
        }
        double ld = now - b.landAt;
        if (ld < 0.7) { double land = Math.exp(-ld * 6) * Math.sin(ld * 16); bob -= (float) (1.6 * land); k *= (float) (1 + 0.06 * land); o.root[0] += (float) (6 * land); if (land > 0.2) g.eyes = MAD; }
        o.root[0] += 25 * b.swimW; o.root[0] -= 15 * b.flyW;
        o.bob = bob; g.scale = 0.66f * k;
    }

    // ---------------------------------------------------------------- dibujos que cambian con el tiempo (coordenadas del visor)
    /** Picos del borde de la sabana: se mueven como tela. */
    public static float[][] flaps(double t) {
        float[][] o = new float[16][];
        for (int kk = 0; kk < 16; kk++) {
            int side = kk / 4, i = kk % 4; float a = -4.6f + i * 2.3f, L = (float) ((i % 2 == 1 ? 1.1 : 2.0) + 0.45 * Math.sin(t * 3 + kk * 1.3)), y1 = 19.9f, y0 = y1 - L;
            int c = FLAP_C[kk];
            if (side == 0) o[kk] = b(a, y0, -4.6f, a + 2.3f, y1, -3.6f, c);
            else if (side == 1) o[kk] = b(a, y0, 3.6f, a + 2.3f, y1, 4.6f, c);
            else if (side == 2) o[kk] = b(-4.6f, y0, a, -3.6f, y1, a + 2.3f, c);
            else o[kk] = b(3.6f, y0, a, 4.6f, y1, a + 2.3f, c);
        }
        return o;
    }

    /** Dos Z que suben de la cabeza mientras duerme (parte Head). */
    public static float[][] zzz(double t) {
        float[][] o = new float[10][]; int n = 0;
        for (int kk = 0; kk < 2; kk++) {
            double u = ((t * 0.45) + kk * 0.5) % 1; float s = (float) (0.5 + u * 0.7), x = (float) (4 + u * 4), y = (float) (31 + u * 8);
            if (Math.sin(u * Math.PI) < 0.15) continue;
            int c = u < 0.6 ? 0xFFFFFF : 0xD6DEFA; float z = -1;
            o[n++] = b(x - 1.4f * s, y + 1.2f * s, z, x + 1.4f * s, y + 1.7f * s, z + 0.4f, c);
            o[n++] = b(x - 1.4f * s, y - 1.7f * s, z, x + 1.4f * s, y - 1.2f * s, z + 0.4f, c);
            for (int j = -1; j <= 1; j++) { float cx = x - j * 0.75f * s, cy = y + j * 0.75f * s; o[n++] = b(cx - 0.4f * s, cy - 0.4f * s, z, cx + 0.4f * s, cy + 0.4f * s, z + 0.4f, c); }
        }
        float[][] r = new float[n][]; System.arraycopy(o, 0, r, 0, n); return r;
    }

    private static double hash(double n) { double x = Math.sin(n * 127.1) * 43758.5453; return x - Math.floor(x); }
    /** Chispitas blancas de vez en cuando (pocas, parte Body). */
    public static float[][] sparkles(double t) {
        float[][] o = new float[3][]; int n = 0;
        for (int kk = 0; kk < 3; kk++) {
            double ph = t / 3.2 + hash(kk + 3); long cyc = (long) Math.floor(ph); double u = ph - cyc;
            if (u > 0.4) continue;
            double gg = u / 0.4, a = hash(cyc * 7 + kk) * 6.28, rr = 7 + hash(cyc * 3 + kk) * 3;
            float x = (float) (Math.cos(a) * rr), z = (float) (Math.sin(a) * rr * 0.7), y = (float) (14 + hash(cyc * 11 + kk) * 16 + gg * 5), s = (float) (0.55 * Math.sin(gg * Math.PI));
            if (s > 0.05f) o[n++] = b(x - s, y - s, z - s, x + s, y + s, z + s, gg < 0.5 ? 0xFFFFFF : 0xDFE8FF);
        }
        float[][] r = new float[n][]; System.arraycopy(o, 0, r, 0, n); return r;
    }

    // ---------------------------------------------------------------- modelo (coordenadas del visor: cabeza sobre y = 24, cadera en y = 12, +x = derecha)
    private static float[] b(float x0, float y0, float z0, float x1, float y1, float z1, int c) { return new float[]{x0, y0, z0, x1, y1, z1, (float) (c & 0xFFFFFF)}; } // color RGB exacto en un float (24 bits)
    /** Color ARGB de una caja. */
    public static int color(float[] box) { return 0xFF000000 | (int) box[6]; }
    public static float[][] eyes(int k) { return k == BIG ? EYE_BIG : k == MAD ? EYE_HAPPY : k == SHUT ? EYE_SHUT : k == HALF ? EYE_HALF : EYE_OPEN; }
    public static float[][] mouth(int k) { return k == M_OPEN ? MOUTH_OPEN : k == M_O ? MOUTH_O : k == M_SLEEP ? MOUTH_SLEEP : MOUTH_SMILE; }

    public static final float[][] HEAD_G = {
        b(-4f, 22f, -4f, 4f, 30f, 4f, 0xE2F8FA),
        b(-4f, 22f, -4.04f, -2f, 24f, -4f, 0xEFFEFE),
        b(-4f, 22f, 4f, -2f, 24f, 4.04f, 0xE2F8FA),
        b(-4.04f, 22f, -4f, -4f, 24f, -2f, 0xE2F8FA),
        b(4f, 22f, -4f, 4.04f, 24f, -2f, 0xE2F8FA),
        b(-4f, 30f, -4f, -2f, 30.04f, -2f, 0xEFFEFE),
        b(-4f, 21.96f, -4f, -2f, 22f, -2f, 0xC4E8EF),
        b(-4f, 24f, -4.04f, -2f, 26f, -4f, 0xD3F1F5),
        b(-4f, 24f, 4f, -2f, 26f, 4.04f, 0xC4E8EF),
        b(-4.04f, 24f, -4f, -4f, 26f, -2f, 0xE2F8FA),
        b(4f, 24f, -4f, 4.04f, 26f, -2f, 0xE2F8FA),
        b(-4f, 30f, -2f, -2f, 30.04f, 0f, 0xE2F8FA),
        b(-4f, 21.96f, -2f, -2f, 22f, 0f, 0xC4E8EF),
        b(-4f, 26f, -4.04f, -2f, 28f, -4f, 0xE2F8FA),
        b(-4f, 26f, 4f, -2f, 28f, 4.04f, 0xD3F1F5),
        b(-4.04f, 26f, -4f, -4f, 28f, -2f, 0xE2F8FA),
        b(4f, 26f, -4f, 4.04f, 28f, -2f, 0xD3F1F5),
        b(-4f, 30f, 0f, -2f, 30.04f, 2f, 0xEFFEFE),
        b(-4f, 21.96f, 0f, -2f, 22f, 2f, 0xC4E8EF),
        b(-4f, 28f, -4.04f, -2f, 30f, -4f, 0xE2F8FA),
        b(-4f, 28f, 4f, -2f, 30f, 4.04f, 0xE2F8FA),
        b(-4.04f, 28f, -4f, -4f, 30f, -2f, 0xD3F1F5),
        b(4f, 28f, -4f, 4.04f, 30f, -2f, 0xD3F1F5),
        b(-4f, 30f, 2f, -2f, 30.04f, 4f, 0xD3F1F5),
        b(-4f, 21.96f, 2f, -2f, 22f, 4f, 0xC4E8EF),
        b(-2f, 22f, -4.04f, 0f, 24f, -4f, 0xD3F1F5),
        b(-2f, 22f, 4f, 0f, 24f, 4.04f, 0xE2F8FA),
        b(-4.04f, 22f, -2f, -4f, 24f, 0f, 0xC4E8EF),
        b(4f, 22f, -2f, 4.04f, 24f, 0f, 0xE2F8FA),
        b(-2f, 30f, -4f, 0f, 30.04f, -2f, 0xE2F8FA),
        b(-2f, 21.96f, -4f, 0f, 22f, -2f, 0xC4E8EF),
        b(-2f, 24f, -4.04f, 0f, 26f, -4f, 0xE2F8FA),
        b(-2f, 24f, 4f, 0f, 26f, 4.04f, 0xD3F1F5),
        b(-4.04f, 24f, -2f, -4f, 26f, 0f, 0xE2F8FA),
        b(4f, 24f, -2f, 4.04f, 26f, 0f, 0xEFFEFE),
        b(-2f, 30f, -2f, 0f, 30.04f, 0f, 0xEFFEFE),
        b(-2f, 21.96f, -2f, 0f, 22f, 0f, 0xC4E8EF),
        b(-2f, 26f, -4.04f, 0f, 28f, -4f, 0xEFFEFE),
        b(-2f, 26f, 4f, 0f, 28f, 4.04f, 0xE2F8FA),
        b(-4.04f, 26f, -2f, -4f, 28f, 0f, 0xE2F8FA),
        b(4f, 26f, -2f, 4.04f, 28f, 0f, 0xD3F1F5),
        b(-2f, 30f, 0f, 0f, 30.04f, 2f, 0xD3F1F5),
        b(-2f, 21.96f, 0f, 0f, 22f, 2f, 0xC4E8EF),
        b(-2f, 28f, -4.04f, 0f, 30f, -4f, 0xE2F8FA),
        b(-2f, 28f, 4f, 0f, 30f, 4.04f, 0xD3F1F5),
        b(-4.04f, 28f, -2f, -4f, 30f, 0f, 0xC4E8EF),
        b(4f, 28f, -2f, 4.04f, 30f, 0f, 0xD3F1F5),
        b(-2f, 30f, 2f, 0f, 30.04f, 4f, 0xD3F1F5),
        b(-2f, 21.96f, 2f, 0f, 22f, 4f, 0xC4E8EF),
        b(0f, 22f, -4.04f, 2f, 24f, -4f, 0xD3F1F5),
        b(0f, 22f, 4f, 2f, 24f, 4.04f, 0xD3F1F5),
        b(-4.04f, 22f, 0f, -4f, 24f, 2f, 0xC4E8EF),
        b(4f, 22f, 0f, 4.04f, 24f, 2f, 0xE2F8FA),
        b(0f, 30f, -4f, 2f, 30.04f, -2f, 0xE2F8FA),
        b(0f, 21.96f, -4f, 2f, 22f, -2f, 0xC4E8EF),
        b(0f, 24f, -4.04f, 2f, 26f, -4f, 0xE2F8FA),
        b(0f, 24f, 4f, 2f, 26f, 4.04f, 0xC4E8EF),
        b(-4.04f, 24f, 0f, -4f, 26f, 2f, 0xD3F1F5),
        b(4f, 24f, 0f, 4.04f, 26f, 2f, 0xEFFEFE),
        b(0f, 30f, -2f, 2f, 30.04f, 0f, 0xD3F1F5),
        b(0f, 21.96f, -2f, 2f, 22f, 0f, 0xC4E8EF),
        b(0f, 26f, -4.04f, 2f, 28f, -4f, 0xEFFEFE),
        b(0f, 26f, 4f, 2f, 28f, 4.04f, 0xD3F1F5),
        b(-4.04f, 26f, 0f, -4f, 28f, 2f, 0xE2F8FA),
        b(4f, 26f, 0f, 4.04f, 28f, 2f, 0xD3F1F5),
        b(0f, 30f, 0f, 2f, 30.04f, 2f, 0xEFFEFE),
        b(0f, 21.96f, 0f, 2f, 22f, 2f, 0xC4E8EF),
        b(0f, 28f, -4.04f, 2f, 30f, -4f, 0xD3F1F5),
        b(0f, 28f, 4f, 2f, 30f, 4.04f, 0xD3F1F5),
        b(-4.04f, 28f, 0f, -4f, 30f, 2f, 0xD3F1F5),
        b(4f, 28f, 0f, 4.04f, 30f, 2f, 0xEFFEFE),
        b(0f, 30f, 2f, 2f, 30.04f, 4f, 0xD3F1F5),
        b(0f, 21.96f, 2f, 2f, 22f, 4f, 0xC4E8EF),
        b(2f, 22f, -4.04f, 4f, 24f, -4f, 0xD3F1F5),
        b(2f, 22f, 4f, 4f, 24f, 4.04f, 0xD3F1F5),
        b(-4.04f, 22f, 2f, -4f, 24f, 4f, 0xD3F1F5),
        b(4f, 22f, 2f, 4.04f, 24f, 4f, 0xD3F1F5),
        b(2f, 30f, -4f, 4f, 30.04f, -2f, 0xD3F1F5),
        b(2f, 21.96f, -4f, 4f, 22f, -2f, 0xC4E8EF),
        b(2f, 24f, -4.04f, 4f, 26f, -4f, 0xD3F1F5),
        b(2f, 24f, 4f, 4f, 26f, 4.04f, 0xC4E8EF),
        b(-4.04f, 24f, 2f, -4f, 26f, 4f, 0xD3F1F5),
        b(4f, 24f, 2f, 4.04f, 26f, 4f, 0xE2F8FA),
        b(2f, 30f, -2f, 4f, 30.04f, 0f, 0xD3F1F5),
        b(2f, 21.96f, -2f, 4f, 22f, 0f, 0xC4E8EF),
        b(2f, 26f, -4.04f, 4f, 28f, -4f, 0xEFFEFE),
        b(2f, 26f, 4f, 4f, 28f, 4.04f, 0xD3F1F5),
        b(-4.04f, 26f, 2f, -4f, 28f, 4f, 0xD3F1F5),
        b(4f, 26f, 2f, 4.04f, 28f, 4f, 0xEFFEFE),
        b(2f, 30f, 0f, 4f, 30.04f, 2f, 0xEFFEFE),
        b(2f, 21.96f, 0f, 4f, 22f, 2f, 0xC4E8EF),
        b(2f, 28f, -4.04f, 4f, 30f, -4f, 0xE2F8FA),
        b(2f, 28f, 4f, 4f, 30f, 4.04f, 0xE2F8FA),
        b(-4.04f, 28f, 2f, -4f, 30f, 4f, 0xD3F1F5),
        b(4f, 28f, 2f, 4.04f, 30f, 4f, 0xE2F8FA),
        b(2f, 30f, 2f, 4f, 30.04f, 4f, 0xD3F1F5),
        b(2f, 21.96f, 2f, 4f, 22f, 4f, 0xC4E8EF)};
    public static final float[][] SKIRT_G = {
        b(-4.6f, 19.8f, -4.6f, 4.6f, 22.2f, 4.6f, 0xE2F8FA),
        b(-4.64f, 21.2f, -4.64f, 4.64f, 22.2f, 4.64f, 0xEFFEFE)};
    public static final float[][] RARM_G = {
        b(4.4f, 18.6f, -1.4f, 6.4f, 21.6f, 1.4f, 0xE2F8FA),
        b(5.4f, 17.4f, -1.1f, 6.9f, 19f, 1.1f, 0xD3F1F5),
        b(6.95f, 16.4f, -0.45f, 7.75f, 19f, 0.45f, 0x5A3520),
        b(6.93f, 17f, -0.47f, 7.77f, 17.3f, 0.47f, 0x3A2012),
        b(6.93f, 18.1f, -0.47f, 7.77f, 18.4f, 0.47f, 0x3A2012),
        b(6.55f, 19f, -0.5f, 8.15f, 19.4f, 0.5f, 0x2E2E36),
        b(6.75f, 19.4f, -0.16f, 8.15f, 25.6f, 0.16f, 0xD4D9E2),
        b(6.73f, 19.4f, -0.18f, 7f, 25.6f, 0.18f, 0x9AA1AD),
        b(7.93f, 19.4f, -0.18f, 8.17f, 25.6f, 0.18f, 0xFFFFFF),
        b(6.75f, 25.6f, -0.16f, 7.75f, 26.6f, 0.16f, 0xD4D9E2),
        b(6.75f, 26.6f, -0.16f, 7.25f, 27.4f, 0.16f, 0xD4D9E2)};
    public static final float[][] LARM_G = {
        b(-6.4f, 18.6f, -1.4f, -4.4f, 21.6f, 1.4f, 0xE2F8FA),
        b(-6.9f, 17.4f, -1.1f, -5.4f, 19f, 1.1f, 0xD3F1F5)};
    public static final float[][] EYE_OPEN = {
        b(-3.25f, 25f, -4.12f, -0.95f, 27f, -4.06f, 0x0D0D12),
        b(-1.75f, 26.3f, -4.13f, -0.95f, 27.02f, -4.11f, 0xEFFEFE),
        b(-2.6f, 25.5f, -4.15f, -2.05f, 26.05f, -4.12f, 0xFFFFFF),
        b(-3.45f, 27.8f, -4.14f, -2.5f, 28.35f, -4.06f, 0x0D0D12),
        b(-2.55f, 27.4f, -4.14f, -1.6f, 27.95f, -4.06f, 0x0D0D12),
        b(-1.65f, 27f, -4.14f, -0.7f, 27.55f, -4.06f, 0x0D0D12),
        b(0.95f, 25f, -4.12f, 3.25f, 27f, -4.06f, 0x0D0D12),
        b(0.95f, 26.3f, -4.13f, 1.75f, 27.02f, -4.11f, 0xEFFEFE),
        b(1.6f, 25.5f, -4.15f, 2.15f, 26.05f, -4.12f, 0xFFFFFF),
        b(2.5f, 27.8f, -4.14f, 3.45f, 28.35f, -4.06f, 0x0D0D12),
        b(1.6f, 27.4f, -4.14f, 2.55f, 27.95f, -4.06f, 0x0D0D12),
        b(0.7f, 27f, -4.14f, 1.65f, 27.55f, -4.06f, 0x0D0D12)};
    public static final float[][] EYE_BIG = {
        b(-3.55f, 24.6f, -4.12f, -0.65f, 28f, -4.06f, 0x0D0D12),
        b(-3f, 27.1f, -4.15f, -2.3f, 27.8f, -4.12f, 0xFFFFFF),
        b(0.65f, 24.6f, -4.12f, 3.55f, 28f, -4.06f, 0x0D0D12),
        b(1.2f, 27.1f, -4.15f, 1.9f, 27.8f, -4.12f, 0xFFFFFF)};
    public static final float[][] EYE_HAPPY = {
        b(-3.3f, 25.3f, -4.12f, -0.9f, 26.5f, -4.06f, 0x0D0D12),
        b(-1.75f, 25.8f, -4.13f, -0.95f, 26.52f, -4.11f, 0xEFFEFE),
        b(-3.45f, 27.4f, -4.14f, -2.5f, 27.95f, -4.06f, 0x0D0D12),
        b(-2.55f, 27f, -4.14f, -1.6f, 27.55f, -4.06f, 0x0D0D12),
        b(-1.65f, 26.6f, -4.14f, -0.7f, 27.15f, -4.06f, 0x0D0D12),
        b(0.9f, 25.3f, -4.12f, 3.3f, 26.5f, -4.06f, 0x0D0D12),
        b(0.95f, 25.8f, -4.13f, 1.75f, 26.52f, -4.11f, 0xEFFEFE),
        b(2.5f, 27.4f, -4.14f, 3.45f, 27.95f, -4.06f, 0x0D0D12),
        b(1.6f, 27f, -4.14f, 2.55f, 27.55f, -4.06f, 0x0D0D12),
        b(0.7f, 26.6f, -4.14f, 1.65f, 27.15f, -4.06f, 0x0D0D12)};
    public static final float[][] EYE_SHUT = {
        b(-3.3f, 25.6f, -4.12f, -0.9f, 26.2f, -4.06f, 0x0D0D12),
        b(-3.45f, 27.4f, -4.14f, -2.5f, 27.95f, -4.06f, 0x0D0D12),
        b(-2.55f, 27f, -4.14f, -1.6f, 27.55f, -4.06f, 0x0D0D12),
        b(-1.65f, 26.6f, -4.14f, -0.7f, 27.15f, -4.06f, 0x0D0D12),
        b(0.9f, 25.6f, -4.12f, 3.3f, 26.2f, -4.06f, 0x0D0D12),
        b(2.5f, 27.4f, -4.14f, 3.45f, 27.95f, -4.06f, 0x0D0D12),
        b(1.6f, 27f, -4.14f, 2.55f, 27.55f, -4.06f, 0x0D0D12),
        b(0.7f, 26.6f, -4.14f, 1.65f, 27.15f, -4.06f, 0x0D0D12)};
    public static final float[][] EYE_HALF = {
        b(-3.25f, 25f, -4.12f, -0.95f, 26.2f, -4.06f, 0x0D0D12),
        b(-3.45f, 27.2f, -4.14f, -2.5f, 27.75f, -4.06f, 0x0D0D12),
        b(-2.55f, 26.8f, -4.14f, -1.6f, 27.35f, -4.06f, 0x0D0D12),
        b(-1.65f, 26.4f, -4.14f, -0.7f, 26.95f, -4.06f, 0x0D0D12),
        b(0.95f, 25f, -4.12f, 3.25f, 26.2f, -4.06f, 0x0D0D12),
        b(2.5f, 27.2f, -4.14f, 3.45f, 27.75f, -4.06f, 0x0D0D12),
        b(1.6f, 26.8f, -4.14f, 2.55f, 27.35f, -4.06f, 0x0D0D12),
        b(0.7f, 26.4f, -4.14f, 1.65f, 26.95f, -4.06f, 0x0D0D12)};
    public static final float[][] MOUTH_SMILE = {
        b(-0.6f, 23.45f, -4.12f, 0.6f, 23.85f, -4.06f, 0x0D0D12),
        b(-1f, 23.05f, -4.12f, -0.55f, 23.5f, -4.06f, 0x0D0D12),
        b(0.55f, 23.05f, -4.12f, 1f, 23.5f, -4.06f, 0x0D0D12)};
    public static final float[][] MOUTH_OPEN = {
        b(-1.1f, 22.6f, -4.12f, 1.1f, 24.1f, -4.06f, 0x0D0D12),
        b(-0.95f, 23.6f, -4.14f, -0.45f, 24.1f, -4.12f, 0xFFFFFF),
        b(0.45f, 23.6f, -4.14f, 0.95f, 24.1f, -4.12f, 0xFFFFFF),
        b(-0.25f, 22.6f, -4.14f, 0.25f, 23.1f, -4.12f, 0xFFFFFF)};
    public static final float[][] MOUTH_O = {
        b(-0.55f, 22.8f, -4.12f, 0.55f, 24f, -4.06f, 0x0D0D12)};
    public static final float[][] MOUTH_SLEEP = {
        b(-0.4f, 23.4f, -4.12f, 0.4f, 23.8f, -4.06f, 0x0D0D12)};
    public static final float[][] ANGER_G = {
        b(2.25f, 28.85f, -4.16f, 2.95f, 29.55f, -4.1f, 0xE0262F),
        b(2.85f, 28.25f, -4.16f, 3.55f, 28.95f, -4.1f, 0xE0262F),
        b(2.25f, 27.65f, -4.16f, 2.95f, 28.35f, -4.1f, 0xE0262F),
        b(1.65f, 28.25f, -4.16f, 2.35f, 28.95f, -4.1f, 0xE0262F),
        b(1.7f, 28.45f, -4.16f, 3.5f, 28.75f, -4.1f, 0xE0262F),
        b(2.45f, 27.7f, -4.16f, 2.75f, 29.5f, -4.1f, 0xE0262F)};
    static final int[] FLAP_C = {0xC4E8EF, 0xD3F1F5, 0xD3F1F5, 0xC4E8EF, 0xE2F8FA, 0xE2F8FA, 0xC4E8EF, 0xD3F1F5, 0xC4E8EF, 0xE2F8FA, 0xE2F8FA, 0xE2F8FA, 0xD3F1F5, 0xE2F8FA, 0xD3F1F5, 0xD3F1F5};
}
