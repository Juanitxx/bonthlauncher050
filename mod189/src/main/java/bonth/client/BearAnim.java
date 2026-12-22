package bonth.client;

import java.util.Random;

/**
 * Brown Bear: el osito de hombro (poses y personalidad, sin nada de Minecraft: el mismo archivo va en todas las versiones, Java 8).
 * Mismo esqueleto y mismas convenciones que el Mini-Me (MiniAnim): grados [pitch, yaw, roll] de las partes de Minecraft.
 * Galleta: EAT_SECONDS comiendo (saca la galleta de su bolsita, mastica y cada tanto le da una mordida) y COOL_SECONDS sin comer.
 * En la espera no hay texto ni nada raro: sigue saludando, mirando, ladeando la cabeza y dandote palmaditas.
 */
public final class BearAnim {
    private BearAnim() { }

    // ---- tiempos (configurables)
    public static double EAT_SECONDS = 120, COOL_SECONDS = 60, BITE_EVERY = 15;
    private static final double TAKE = 1.8, LOWER = 1.2;

    private static final int HEAD = MiniAnim.HEAD, BODY = MiniAnim.BODY, RARM = MiniAnim.RARM, LARM = MiniAnim.LARM, RLEG = MiniAnim.RLEG, LLEG = MiniAnim.LLEG,
        RFORE = MiniAnim.RFORE, LFORE = MiniAnim.LFORE, RSHIN = MiniAnim.RSHIN, LSHIN = MiniAnim.LSHIN;

    public static final class Brain {
        int scene = -1, last = -1;
        double start, next = -1, lastNow = -1, swingAt = -9;
        boolean eating; double phaseAt = -1;   // galleta: comiendo desde phaseAt, o esperando desde phaseAt
        float sprintW, airW, swimW, flyW, sneakW, react;
        final Random rnd;
        public Brain(long seed) { rnd = new Random(seed); }
    }

    private static float[][] base() {
        return new float[][]{{0, 0, 0}, {0, 0, 0}, {-18, -8, -12}, {-18, 8, 12}, {-80, 12, 0}, {-80, -12, 0}, {-30, 0, 0}, {-30, 0, 0}, {0, 0, 0}, {0, 0, 0}};
    }
    private static float[][] with(float[]... kv) { float[][] p = base(); for (float[] e : kv) p[(int) e[0]] = new float[]{e[1], e[2], e[3]}; return p; }
    private static float[] v(int i, float p, float y, float r) { return new float[]{i, p, y, r}; }
    private static final float[][] SIT = base();
    private static final float[][] POUCH = with(v(RARM, -59.2f, -2.4f, 0.4f), v(RFORE, -45.7f, -107.3f, 0), v(HEAD, 22, 0, 0));
    private static final float[][] MOUTH = with(v(RARM, -90.0f, -23.2f, 32.8f), v(RFORE, -56.3f, -8.9f, 0), v(HEAD, -6, 0, 0));
    private static final float[][] HOLD_C = with(v(RARM, -55, -25, 10), v(RFORE, -55, 0, 0));
    private static final float[][] WAVEA = with(v(RARM, -151.6f, 15.2f, -15.6f), v(RFORE, -28.8f, 12.8f, 0), v(HEAD, 0, -10, -12));
    private static final float[][] WAVEB = with(v(RARM, -150.6f, 18.5f, -22.4f), v(RFORE, -28.6f, 14.8f, 0), v(HEAD, 0, -10, -12));
    private static final float[][] PATA = with(v(LARM, 1.4f, -43.5f, -98.5f), v(LFORE, -100.5f, -35.3f, 0), v(HEAD, -6, 40, 12));
    private static final float[][] PATB = with(v(LARM, 1.8f, -43.9f, -98.2f), v(LFORE, -103.8f, -34.9f, 0), v(HEAD, -6, 40, 12));
    private static final float[][] TILT = with(v(HEAD, -8, 38, 22)), OTHER = with(v(HEAD, -4, -30, -16));
    private static final float[][] UP = with(v(RARM, -169.2f, 7.1f, -7.5f), v(RFORE, -10.1f, -24.8f, 0), v(LARM, -168.3f, -7.3f, 7.8f), v(LFORE, -11.7f, 24.1f, 0));
    private static final float[][] HOLD = with(v(LARM, -10, 0, -80), v(LFORE, -25, 0, 0), v(RARM, -40, -10, 20), v(HEAD, 10, 20, 0));
    private static final float[][] SWIM = with(v(RARM, -80, -10, 0), v(LARM, -80, 10, 0), v(HEAD, -25, 0, 0));
    private static final float[][] FLY = with(v(RARM, -20, 0, 35), v(LARM, -20, 0, -35), v(HEAD, -15, 0, 0));

    private static float sm(double x) { x = Math.max(0, Math.min(1, x)); return (float) (x * x * (3 - 2 * x)); }
    private static void set(MiniAnim.Pose o, float[][] p) { for (int i = 0; i < 10; i++) System.arraycopy(p[i], 0, o.a[i], 0, 3); }
    private static void mix(MiniAnim.Pose o, float[][] a, float[][] b, float k) { for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) o.a[i][j] = a[i][j] + (b[i][j] - a[i][j]) * k; }
    private static void mixArm(MiniAnim.Pose o, float[][] p, float k, int arm, int fore) { for (int j = 0; j < 3; j++) { o.a[arm][j] += (p[arm][j] - o.a[arm][j]) * k; o.a[fore][j] += (p[fore][j] - o.a[fore][j]) * k; } }
    private static void blend(MiniAnim.Pose o, float[][] p, float k) { if (k <= 0.001f) return; for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) o.a[i][j] += (p[i][j] - o.a[i][j]) * k; }
    private static void add(MiniAnim.Pose o, int i, double p, double y, double r) { o.a[i][0] += (float) p; o.a[i][1] += (float) y; o.a[i][2] += (float) r; }
    private static void track(MiniAnim.Pose o, double t, double[] ts, float[][][] ps) {
        int i = 0; while (i < ts.length - 2 && t >= ts[i + 1]) i++;
        int j = Math.min(i + 1, ts.length - 1);
        mix(o, ps[i], ps[j], ts[j] > ts[i] ? sm((t - ts[i]) / (ts[j] - ts[i])) : 1f);
    }

    // escenas espontaneas (todas empiezan y terminan sentado)
    public static final int WAVE = 0, CURIOUS = 1, PAT = 2, LOOK = 3;
    private static final double[] DUR = {4.3, 4.6, 4.2, 5};

    /** Pose de una escena (sin la galleta). Tambien la usa la vista previa del launcher. */
    public static void scene(int s, double t, MiniAnim.Pose o) {
        switch (s) {
            case WAVE:
                if (t < 0.6) track(o, t, new double[]{0, 0.6}, new float[][][]{SIT, WAVEA});
                else if (t < 3) mix(o, WAVEA, WAVEB, sm((Math.sin((t - 0.6) * 9) + 1) / 2));
                else track(o, t, new double[]{3, 3.8, 4.3}, new float[][][]{WAVEA, SIT, SIT});
                break;
            case CURIOUS: track(o, t, new double[]{0, 0.6, 2.0, 2.6, 3.6, 4.2, 4.6}, new float[][][]{SIT, TILT, TILT, OTHER, OTHER, SIT, SIT}); break;
            case PAT:
                if (t < 0.7) track(o, t, new double[]{0, 0.7}, new float[][][]{SIT, PATA});
                else if (t < 2.9) mix(o, PATA, PATB, sm((Math.sin((t - 0.7) * 11) + 1) / 2));
                else track(o, t, new double[]{2.9, 3.7, 4.2}, new float[][][]{PATA, SIT, SIT});
                o.mouth = t > 0.8 && t < 2.9 && Math.sin(t * 6) > 0; // se rie
                break;
            case LOOK: set(o, SIT); add(o, HEAD, 6 * Math.sin(t * 0.9), 40 * Math.sin(t * 0.7), 6 * Math.sin(t * 1.1)); break;
            default: set(o, SIT);
        }
    }

    private static void alive(MiniAnim.Pose o, double t) {
        add(o, HEAD, 3 * Math.sin(t * 0.9), 10 * Math.sin(t * 0.55), 3 * Math.sin(t * 0.7));
        add(o, RLEG, 3 * Math.sin(t * 1.3), 0, 0); add(o, LLEG, 3 * Math.sin(t * 1.3 + 1.7), 0, 0);
    }

    /** Galleta: brazo derecho, cuanto queda y si mastica. te = segundos desde que empezo a comer. */
    private static void eat(MiniAnim.Pose o, double te) {
        double end = EAT_SECONDS;
        o.pouch = te < 0.9; // la galleta sale de la bolsita
        int bites = (int) Math.max(1, Math.round((end - TAKE - LOWER - 3) / BITE_EVERY));
        double gap = (end - TAKE - LOWER - 3) / bites; // mordidas repartidas en todo el tiempo de comer
        float left;
        if (te < 1.0) { float[][] p = SCR; mixInto(p, SIT, POUCH, sm(te / 0.9)); mixArm(o, p, 1f, RARM, RFORE); o.a[HEAD][0] += p[HEAD][0] * 0.8f; o.cookie = te > 0.9 ? 1f : 0f; return; }
        if (te < TAKE) { float[][] p = SCR; mixInto(p, POUCH, HOLD_C, sm((te - 1.0) / (TAKE - 1.0))); mixArm(o, p, 1f, RARM, RFORE); o.cookie = 1f; return; }
        // mordidas repartidas en el tiempo de comer; entre mordidas, la galleta en el pecho y mastica
        double k = 0; int done = 0;
        for (int i = 0; i < bites; i++) {
            double b = TAKE + 1.2 + i * gap, d = te - b;
            if (d > 0.2) done++;
            if (d > -0.5 && d < 0.6) k = Math.max(k, d < 0 ? sm((d + 0.5) / 0.5) : 1 - sm((d - 0.2) / 0.4));
        }
        left = Math.max(0.12f, 1f - (float) done / bites);
        if (te > end - LOWER) { // termina: el ultimo pedacito y baja el brazo
            float q = sm((te - (end - LOWER)) / LOWER);
            float[][] p = SCR; mixInto(p, HOLD_C, SIT, q); mixArm(o, p, 1f, RARM, RFORE);
            o.cookie = q < 0.4f ? left * (1 - q * 2.5f) : 0f;
            return;
        }
        float[][] p = SCR; mixInto(p, HOLD_C, MOUTH, (float) k); mixArm(o, p, 1f, RARM, RFORE);
        o.a[HEAD][0] += (float) (-6 * k + 2.5 * Math.sin(te * 13));
        o.mouth = Math.sin(te * 13) > 0.2;
        o.cookie = left;
    }
    private static final float[][] SCR = new float[10][3]; // sin crear objetos en cada cuadro
    private static void mixInto(float[][] out, float[][] a, float[][] b, float k) { for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) out[i][j] = a[i][j] + (b[i][j] - a[i][j]) * k; }

    /** Una vez por cuadro y por jugador. now en segundos. */
    public static void update(Brain b, MiniAnim.Input in, double now, MiniAnim.Pose o) {
        double dt = b.lastNow < 0 ? 0.05 : Math.max(0, Math.min(0.2, now - b.lastNow));
        b.lastNow = now;
        o.root[0] = o.root[1] = o.root[2] = 0; o.sx = 7f; o.sy = 24.6f; o.sz = -0.3f; o.book = 0; o.pencil = false; o.lids = false; o.mouth = false; o.cookie = 0; o.pouch = true;
        o.bob = (float) (0.07 * Math.sin(now * 2.0));
        // galleta: ciclo comer / esperar
        if (b.phaseAt < 0) { b.phaseAt = now - COOL_SECONDS * b.rnd.nextDouble(); b.eating = false; }
        if (b.eating && now - b.phaseAt > EAT_SECONDS) { b.eating = false; b.phaseAt = now; }
        else if (!b.eating && now - b.phaseAt > COOL_SECONDS && b.scene < 0) { b.eating = true; b.phaseAt = now; }
        boolean busy = in.moving || in.sprint || in.air || in.swim || in.fly;
        // escenas espontaneas (solo esperando la galleta y con el jugador quieto)
        if (b.scene >= 0 && (busy || now - b.start > DUR[b.scene])) { b.last = b.scene; b.scene = -1; b.next = now + 5 + b.rnd.nextDouble() * 8; }
        if (b.next < 0) b.next = now + 3 + b.rnd.nextDouble() * 5;
        if (!b.eating && !busy && b.scene < 0 && now >= b.next) {
            int s; do s = b.rnd.nextInt(4); while (s == b.last);
            b.scene = s; b.start = now;
        }
        if (b.scene >= 0) scene(b.scene, now - b.start, o); else set(o, SIT);
        alive(o, now);
        if (b.eating) eat(o, now - b.phaseAt);
        o.lids = (now % 3.3) < 0.14 && !o.mouth; // parpadea

        // reaccion: pegar
        if (in.swing) b.swingAt = now;
        double sw = now - b.swingAt;
        if (sw < 0.6 && !b.eating) { float k = sm(Math.min(1, sw / 0.15)) * (1 - sm((sw - 0.35) / 0.25)); add(o, LARM, -100 * k, 0, -10 * k); }

        // movimiento (encima de todo)
        float r = (float) Math.min(1, dt * 6);
        b.sprintW += ((in.sprint ? 1 : 0) - b.sprintW) * r;
        b.airW += ((in.air && !in.swim && !in.fly ? 1 : 0) - b.airW) * r;
        b.swimW += ((in.swim ? 1 : 0) - b.swimW) * r;
        b.flyW += ((in.fly ? 1 : 0) - b.flyW) * r;
        b.sneakW += ((in.sneak ? 1 : 0) - b.sneakW) * r;
        b.react += ((in.moving ? 1 : 0) - b.react) * r;
        if (b.react > 0.01) { o.root[2] += (float) (5 * Math.sin(now * 8) * b.react); o.bob += (float) (0.15 * Math.abs(Math.sin(now * 8)) * b.react); }
        blend(o, HOLD, b.sprintW); if (b.sprintW > 0.01) { o.root[0] += 10 * b.sprintW; o.root[2] += 6 * b.sprintW; }
        blend(o, UP, b.airW * 0.85f); if (b.airW > 0.01) o.bob += (in.rising ? 0.3f : -0.1f) * b.airW;
        blend(o, SWIM, b.swimW); o.root[0] += 25 * b.swimW;
        blend(o, FLY, b.flyW); o.root[0] -= 15 * b.flyW;
        if (b.sneakW > 0.01) { o.root[0] += 10 * b.sneakW; o.sy -= 0.3f * b.sneakW; }
        if (b.sprintW + b.airW + b.swimW + b.flyW > 0.5) { o.cookie = 0; o.mouth = false; } // se agarra: la galleta no se ve
    }

    // ---------------------------------------------------------------- modelo (coordenadas del visor, como los cosmeticos)
    /** Cajas del oso por parte: {x0, y0, z0, x1, y1, z1, color}. Brazos: 0 = arriba del codo, 1 = abajo (gira en el codo). */
    public static final float[][] HEAD_B, BODY_B, RARM_UP, RARM_LO, LARM_UP, LARM_LO, RLEG_B, LLEG_B, LIDS, MOUTH_B, POUCH_C;
    private static final int FUR = 0xFF8B5A33, FUR2 = 0xFF6F4526, FUR3 = 0xFF9C6A40, TAN = 0xFFD8B184, TAN2 = 0xFFBF956A, LIP = 0xFFA77B50, DARK = 0xFF21150F, PAD = 0xFF3A271D, WHITE = 0xFFFFFFFF, CHEEK = 0xFFC98A7A;
    public static final int CK = 0xFFC98A45, CK2 = 0xFFB07436, CHIP = 0xFF4A2A18;
    private static float[] b(float x0, float y0, float z0, float x1, float y1, float z1, int c) { return new float[]{x0, y0, z0, x1, y1, z1, (float) (c & 0xFFFFFF)}; } // color RGB exacto en un float (24 bits)
    /** Color ARGB de una caja del modelo. */
    public static int color(float[] box) { return 0xFF000000 | (int) box[6]; }
    private static float[][] withMirror(float[]... l) {
        float[][] o = new float[l.length * 2][];
        for (int i = 0; i < l.length; i++) { o[i] = l[i]; o[l.length + i] = new float[]{-l[i][3], l[i][1], l[i][2], -l[i][0], l[i][4], l[i][5], l[i][6]}; }
        return o;
    }
    private static float[][] cat(float[][] a, float[][] c) { float[][] o = new float[a.length + c.length][]; System.arraycopy(a, 0, o, 0, a.length); System.arraycopy(c, 0, o, a.length, c.length); return o; }
    private static float[][] mirrorX(float[][] l) { float[][] o = new float[l.length][]; for (int i = 0; i < l.length; i++) o[i] = new float[]{-l[i][3], l[i][1], l[i][2], -l[i][0], l[i][4], l[i][5], l[i][6]}; return o; }
    static {
        HEAD_B = cat(new float[][]{
            b(-4, 22.5f, -3.6f, 4, 29.5f, 3.6f, FUR), b(-4.4f, 23, -3, 4.4f, 27.6f, 3, FUR), b(-3.4f, 29.5f, -3, 3.4f, 30.2f, 3, FUR3),
            b(-2, 22.8f, -5, 2, 25.6f, -3.5f, TAN), b(-1.5f, 25.6f, -4.6f, 1.5f, 26.1f, -3.5f, TAN),
            b(-0.9f, 24.8f, -5.32f, 0.9f, 25.8f, -4.95f, DARK), b(-0.15f, 24.1f, -5.06f, 0.15f, 24.8f, -5.0f, DARK), b(-0.9f, 23.7f, -5.06f, 0.9f, 23.95f, -5.0f, DARK)},
            withMirror(b(2.4f, 29, -1, 4.4f, 31.3f, 0.7f, FUR), b(2.85f, 29.4f, -1.12f, 3.95f, 30.8f, -0.99f, TAN2),
                b(1.2f, 26.2f, -3.72f, 2.4f, 27.6f, -3.56f, DARK), b(1.3f, 27.0f, -3.78f, 1.7f, 27.4f, -3.71f, WHITE), b(0.9f, 25.4f, -3.66f, 2.6f, 25.9f, -3.56f, CHEEK)));
        BODY_B = new float[][]{
            b(-4.5f, 11, -3.2f, 4.5f, 22.5f, 2.8f, FUR), b(-4, 22.3f, -2.8f, 4, 23, 2.4f, FUR3),
            b(-3.4f, 11.5f, -3.7f, 3.4f, 20.5f, -3.2f, TAN), b(-2.6f, 12.5f, -4.0f, 2.6f, 19, -3.7f, TAN),
            b(-2.2f, 13.2f, -4.4f, 2.2f, 16.4f, -4.0f, TAN2), b(-2.3f, 16.3f, -4.55f, 2.3f, 16.8f, -4.0f, LIP), b(-0.8f, 11.5f, 2.8f, 0.8f, 13, 3.6f, FUR2)};
        // brazo derecho en dos mitades (codo en y = 18; la de abajo sube un poco dentro de la de arriba)
        RARM_UP = new float[][]{b(4.3f, 18, -1.6f, 7.1f, 21.8f, 1.6f, FUR)};
        RARM_LO = new float[][]{b(4.33f, 14.2f, -1.57f, 7.07f, 18.8f, 1.57f, FUR), b(4.4f, 13.4f, -1.5f, 7.0f, 14.4f, 1.5f, FUR2), b(4.9f, 13.3f, -1.0f, 6.5f, 13.42f, 1.0f, PAD)};
        LARM_UP = mirrorX(RARM_UP); LARM_LO = mirrorX(RARM_LO);
        RLEG_B = new float[][]{b(0.1f, 6.2f, -2.2f, 3.9f, 12, 2.2f, FUR), b(0.2f, 5, -2.2f, 3.8f, 6.4f, 2.2f, FUR2), b(0.7f, 4.88f, -1.0f, 3.3f, 5.0f, 1.5f, PAD),
            b(0.5f, 4.88f, -2.0f, 1.3f, 5.0f, -1.4f, PAD), b(1.6f, 4.88f, -2.1f, 2.4f, 5.0f, -1.5f, PAD), b(2.7f, 4.88f, -2.0f, 3.5f, 5.0f, -1.4f, PAD)};
        LLEG_B = mirrorX(RLEG_B);
        LIDS = withMirror(b(1.1f, 26.1f, -3.8f, 2.5f, 27.7f, -3.73f, FUR));
        MOUTH_B = new float[][]{b(-0.8f, 23.25f, -5.07f, 0.8f, 23.95f, -5.0f, 0xFF3A1414)};
        POUCH_C = new float[][]{b(-0.9f, 16.5f, -4.35f, 0.7f, 17.1f, -4.1f, CK)};
    }
    /** Galleta en la mano derecha (coordenadas del brazo derecho del visor); k = cuanto queda. */
    public static int cookie(float k, float[][] out) {
        if (k <= 0.02f) return 0;
        float w = 2.3f * k, x0 = 4.6f; int n = 0;
        out[n++] = b(x0, 11.6f, -2.1f, x0 + w, 13.9f, -1.6f, CK);
        out[n++] = b(x0 + 0.1f, 11.7f, -1.6f, x0 + w - 0.1f, 13.8f, -1.45f, CK2);
        float[][] chips = {{0.4f, 13.2f}, {1.3f, 12.3f}, {0.9f, 13.4f}, {1.8f, 13.0f}, {0.5f, 12.2f}};
        for (float[] c : chips) if (c[0] < w - 0.2f) out[n++] = b(x0 + c[0], c[1], -2.16f, x0 + c[0] + 0.35f, c[1] + 0.35f, -2.08f, CHIP);
        return n;
    }

    // ---------------------------------------------------------------- pelajes: pardo (Brown Bear), panda y polar (mismo modelo, otros colores)
    public static final int BROWN = 0, PANDA = 1, POLAR = 2;
    public static final int HEADP = 0, BODYP = 1, ARMP = 2, LEGP = 3, LIDSP = 4;
    /** Color del pelaje kind para un color del oso pardo en esa parte (las orejas van aparte: ear = true). */
    private static int tone(int c, int kind, int part, boolean ear) {
        c |= 0xFF000000;
        if (kind == PANDA) {
            boolean dark = part == ARMP || part == LEGP || ear;
            if (part == LIDSP) return 0xFF17171B;
            if (c == FUR) return dark ? 0xFF17171B : 0xFFF3F2EE;
            if (c == FUR2) return part == BODYP ? 0xFFF3F2EE : 0xFF0F0F12;
            if (c == FUR3) return part == BODYP ? 0xFF17171B : 0xFFFFFFFF;
            if (c == TAN) return 0xFFFFFFFF;
            if (c == TAN2) return part == HEADP ? 0xFF2C2C33 : 0xFFE4E4E0;
            if (c == LIP) return 0xFFCFCFCA;
            if (c == DARK) return 0xFF0B0B0D;
            if (c == PAD) return 0xFF3A3A42;
            if (c == CHEEK) return 0xFFF0B9B9;
            if (c == CK) return 0xFF6FAE3C;
        } else if (kind == POLAR) {
            if (c == FUR) return 0xFFF1EDE3;
            if (c == FUR2) return 0xFFDCD6C8;
            if (c == FUR3) return 0xFFFAF8F2;
            if (c == TAN) return 0xFFFFFDF8;
            if (c == TAN2) return part == HEADP ? 0xFFE6CFC8 : 0xFFE8E2D4;
            if (c == LIP) return 0xFFD6CFBF;
            if (c == DARK) return 0xFF141416;
            if (c == PAD) return 0xFF4A4A52;
            if (c == CHEEK) return 0xFFF2C4BD;
            if (c == CK) return 0xFF8FB4D2;
        }
        return c;
    }
    /** Cajas de una parte con el pelaje kind (el panda lleva ademas sus manchas negras alrededor de los ojos). */
    public static float[][] skin(float[][] l, int kind, int part) {
        if (kind == BROWN) return l;
        boolean patch = kind == PANDA && part == HEADP;
        float[][] o = new float[l.length + (patch ? 2 : 0)][];
        int n = 0;
        for (float[] q : l) {
            boolean ear = part == HEADP && q[1] >= 29f && q[4] > 30.5f;
            float[] r = q.clone(); r[6] = (float) (tone(color(q), kind, part, ear) & 0xFFFFFF); o[n++] = r;
        }
        if (patch) { o[n++] = b(0.7f, 25.6f, -3.68f, 2.9f, 28.0f, -3.6f, 0xFF17171B); o[n] = b(-2.9f, 25.6f, -3.68f, -0.7f, 28.0f, -3.6f, 0xFF17171B); }
        return o;
    }
    /** Lo que come en la mano derecha: galleta (pardo), bambu (panda) o pescado (polar); k = cuanto queda. */
    public static int food(int kind, float k, float[][] out) {
        if (kind == BROWN) return cookie(k, out);
        if (k <= 0.02f) return 0;
        int n = 0;
        if (kind == PANDA) {
            float x0 = 5.0f, y0 = 10.6f, L = 5.6f * k;
            out[n++] = b(x0, y0, -2.25f, x0 + 0.8f, y0 + L, -1.45f, 0xFF6FAE3C);
            for (float y = y0 + 1.4f; y < y0 + L - 0.2f && n < 6; y += 1.6f) out[n++] = b(x0 - 0.06f, y, -2.31f, x0 + 0.86f, y + 0.22f, -1.39f, 0xFF4E8A2A);
            if (k > 0.55f) out[n++] = b(x0 + 0.8f, y0 + L - 1.2f, -1.95f, x0 + 2.0f, y0 + L - 0.7f, -1.75f, 0xFF8BCB52);
            return n;
        }
        float x0 = 4.2f, w = 2.2f * k;
        if (w > 0.15f) { out[n++] = b(x0 + 2.2f - w, 12.0f, -2.2f, x0 + 2.2f, 13.4f, -1.5f, 0xFF8FB4D2); out[n++] = b(x0 + 2.2f - w, 12.0f, -2.24f, x0 + 2.2f, 12.35f, -1.46f, 0xFFD9E6EF); }
        if (k > 0.85f) out[n++] = b(x0 + 0.3f, 12.85f, -2.26f, x0 + 0.6f, 13.15f, -2.2f, 0xFF141416);
        out[n++] = b(x0 + 2.2f, 11.6f, -2.0f, x0 + 2.9f, 13.8f, -1.7f, 0xFF5C84A6);
        return n;
    }
}
