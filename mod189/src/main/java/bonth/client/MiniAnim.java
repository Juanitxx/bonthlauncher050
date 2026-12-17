package bonth.client;

import java.util.Random;

/**
 * Mini-Me: las poses y la "personalidad" (sin nada de Minecraft: el mismo archivo va en todas las versiones, tambien Java 8).
 * Angulos en grados con la convencion de las partes de Minecraft [pitch, yaw, roll]; codos y rodillas en RFORE/LFORE/RSHIN/LSHIN.
 * Las poses que tocan algo (la barbilla, la libreta, la boca) son de cinematica inversa (iguales a las de la vista previa del launcher).
 * Prioridades: 1) moverse (correr, saltar, caer, nadar, volar, agacharse), 2) reacciones (pegar), 3) animaciones espontaneas, 4) sentado.
 */
public final class MiniAnim {
    private MiniAnim() { }

    public static final int HEAD = 0, BODY = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5, RFORE = 6, LFORE = 7, RSHIN = 8, LSHIN = 9;

    /** Lo que se dibuja en este cuadro. sx/sy/sz = asiento en el hombro derecho (px del visor: x a la derecha del jugador, y arriba). */
    public static final class Pose {
        public final float[][] a = new float[10][3];
        public final float[] root = new float[3];
        public float bob, sx = 7f, sy = 24.75f, sz = -0.4f, book;
        public boolean lids, mouth, pencil;
        /** Brown Bear: cuanto queda de la galleta en su mano (0 = no tiene) y si se ve la galleta en la bolsita. */
        public float cookie;
        public boolean pouch;
    }

    /** Lo que esta haciendo el jugador (lo llena cada version del mod). */
    public static final class Input {
        public boolean moving, sprint, sneak, air, rising, swim, fly, swing;
    }

    /** Estado de un Mini-Me (uno por jugador). */
    public static final class Brain {
        int scene = -1, last = -1;
        double start, next = -1, idleSince = -1, swingAt = -9, lastNow = -1;
        float react, sprintW, airW, swimW, flyW, sneakW;
        final Random rnd;
        public Brain(long seed) { rnd = new Random(seed); }
    }

    // ---------------------------------------------------------------- poses
    private static float[][] base() {
        return new float[][]{{0, 0, 0}, {0, 0, 0}, {-26, -14, -6}, {-26, 14, 6}, {-88, 6, 2}, {-88, -6, -2}, {-8, -25, 0}, {-8, 25, 0}, {82, 0, 0}, {82, 0, 0}};
    }
    private static final float[][] SIT = base();
    private static float[][] with(float[]... kv) { // kv: {indice, p, y, r}
        float[][] p = base();
        for (float[] e : kv) { int i = (int) e[0]; p[i] = new float[]{e[1], e[2], e[3]}; }
        return p;
    }
    private static float[] v(int i, float p, float y, float r) { return new float[]{i, p, y, r}; }
    // cinematica inversa (brazo, antebrazo)
    private static final float[] THINK_R = {-72.0f, -8.5f, 4.2f}, THINK_RF = {-87.5f, -39.3f, 0};
    private static final float[] WRITE_L = {-93.4f, 18.1f, -114.1f}, WRITE_LF = {-63.4f, 27.6f, 0}, WRITE_R = {-93.2f, -16.4f, 114.5f}, WRITE_RF = {-63.6f, -19.7f, 0};
    private static final float[] WAVE_A = {-170.1f, 2.0f, -4.5f}, WAVE_AF = {-13.5f, 85.2f, 0}, WAVE_B = {-166.2f, 15.3f, -19.8f}, WAVE_BF = {-14.0f, 85.0f, 0};
    private static final float[] UP_R = {-175.4f, -7.0f, -2.2f}, UP_RF = {-0.3f, 1.5f, 0}, UP_L = {-175.5f, 7.2f, 2.2f}, UP_LF = {-0.1f, -1.3f, 0};
    private static final float[] YAWN_L = {-71.9f, 7.4f, -2.5f}, YAWN_LF = {-86.7f, 40.1f, 0};
    private static final float[] SLEEP_R = {-24.3f, -20.5f, -7.7f}, SLEEP_RF = {0, -28.5f, 0}, SLEEP_L = {-1.7f, 26.1f, -12.6f}, SLEEP_LF = {-53.7f, 25.9f, 0};
    private static float[] a(int i, float[] q) { return new float[]{i, q[0], q[1], q[2]}; }

    private static final float[][] THINK = with(a(RARM, THINK_R), a(RFORE, THINK_RF), v(HEAD, -15, -10, 8), v(LARM, -30, 10, 8));
    private static final float[][] WRITE = with(a(LARM, WRITE_L), a(LFORE, WRITE_LF), a(RARM, WRITE_R), a(RFORE, WRITE_RF), v(HEAD, 24, -4, 0));
    private static final float[][] WAVEA = with(a(RARM, WAVE_A), a(RFORE, WAVE_AF), v(HEAD, 0, -12, -10)), WAVEB = with(a(RARM, WAVE_B), a(RFORE, WAVE_BF), v(HEAD, 0, -12, -10));
    private static final float[][] SLEEP = with(a(RARM, SLEEP_R), a(RFORE, SLEEP_RF), a(LARM, SLEEP_L), a(LFORE, SLEEP_LF), v(HEAD, 30, -6, 18));
    private static final float[][] YAWN = with(a(LARM, YAWN_L), a(LFORE, YAWN_LF), v(HEAD, -14, 0, 0));
    private static final float[][] STRETCH = with(a(RARM, UP_R), a(RFORE, UP_RF), a(LARM, UP_L), a(LFORE, UP_LF), v(HEAD, -10, 0, 0));
    private static final float[][] UP = with(a(RARM, UP_R), a(RFORE, UP_RF), a(LARM, UP_L), a(LFORE, UP_LF));
    private static final float[][] AWAY = with(v(HEAD, 0, -50, -6)), TOWARD = with(v(HEAD, 0, 50, 6)), PEEK = with(v(HEAD, -6, 55, 10), v(LARM, -70, 30, 20), v(LFORE, -40, 10, 0));
    // reacciones al movimiento
    private static final float[][] HOLD = with(v(LARM, -10, 0, -85), v(LFORE, -30, 0, 0), v(RARM, -40, -10, 15), v(RFORE, -20, 0, 0), v(RSHIN, 100, 0, 0), v(LSHIN, 100, 0, 0), v(HEAD, 8, 20, 0));
    private static final float[][] SWIM = with(v(RARM, -80, -10, 0), v(LARM, -80, 10, 0), v(RFORE, -10, 0, 0), v(LFORE, -10, 0, 0), v(HEAD, -25, 0, 0));
    private static final float[][] FLY = with(v(RARM, -20, 0, 35), v(LARM, -20, 0, -35), v(HEAD, -15, 0, 0), v(RSHIN, 40, 0, 0), v(LSHIN, 40, 0, 0));

    private static float sm(double x) { x = Math.max(0, Math.min(1, x)); return (float) (x * x * (3 - 2 * x)); }
    private static void set(Pose o, float[][] p) { for (int i = 0; i < 10; i++) System.arraycopy(p[i], 0, o.a[i], 0, 3); }
    private static void mix(Pose o, float[][] a, float[][] b, float k) { for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) o.a[i][j] = a[i][j] + (b[i][j] - a[i][j]) * k; }
    private static void add(Pose o, int i, double p, double y, double r) { o.a[i][0] += (float) p; o.a[i][1] += (float) y; o.a[i][2] += (float) r; }
    /** Claves (tiempos y poses): pose suave en t. */
    private static void track(Pose o, double t, double[] ts, float[][][] ps) {
        int i = 0; while (i < ts.length - 2 && t >= ts[i + 1]) i++;
        int j = Math.min(i + 1, ts.length - 1);
        float k = ts[j] > ts[i] ? sm((t - ts[i]) / (ts[j] - ts[i])) : 1f;
        mix(o, ps[i], ps[j], k);
    }
    private static float breathe(double t) { return (float) (0.06 * Math.sin(t * 2.2)); }

    // ---------------------------------------------------------------- escenas
    public static final int SIT_S = 0, THINKING = 1, WRITING = 2, LEGS = 3, WAVING = 4, SLEEPING = 5, CURIOUS = 6, EXCITED = 7, YAWNING = 8, LOOK = 9;
    private static final double[] DUR = {3, 5, 5.5, 4.5, 4.5, 7.6, 5, 4.4, 3.6, 5};

    private static void reset(Pose o) { o.root[0] = o.root[1] = o.root[2] = 0; o.bob = 0; o.sx = 7f; o.sy = 24.75f; o.sz = -0.4f; o.book = 0; o.lids = o.mouth = o.pencil = false; }

    /** Pose de una escena en el segundo t (todas empiezan y terminan sentado, asi se pasa de una a otra sin saltos). */
    public static void scene(int s, double t, Pose o) {
        reset(o);
        o.bob = breathe(t);
        switch (s) {
            case THINKING: {
                track(o, t, new double[]{0, 0.8, 3.4, 4.3, 5}, new float[][][]{SIT, THINK, THINK, SIT, SIT});
                if (t > 0.8 && t < 3.4) add(o, HEAD, 2 * Math.sin(t * 2), 6 * Math.sin(t * 1.3), 0);
                break;
            }
            case WRITING: {
                track(o, t, new double[]{0, 0.7, 4.3, 5.0, 5.5}, new float[][][]{SIT, WRITE, WRITE, SIT, SIT});
                if (t > 0.8 && t < 4.2) {
                    double sw = Math.sin(t * 14), k = (Math.sin(t * 3.1) + 1) / 2;
                    add(o, RARM, 3 * sw, -4 * k, 0); add(o, RFORE, 4 * sw, 6 * k, 0); add(o, HEAD, 3 * Math.sin(t * 2.5), 4 * Math.sin(t * 1.7), 0);
                }
                o.book = (float) (t < 0.5 ? sm(t / 0.5) : t > 4.3 ? Math.max(0, 1 - (t - 4.3) / 0.4) : 1);
                o.pencil = o.book > 0.02;
                break;
            }
            case LEGS: {
                set(o, SIT);
                add(o, RSHIN, 26 * Math.sin(t * 4.2), 0, 0); add(o, LSHIN, 26 * Math.sin(t * 4.2 + 2.2), 0, 0);
                add(o, RLEG, 4 * Math.sin(t * 4.2), 0, 0); add(o, LLEG, 4 * Math.sin(t * 4.2 + 2.2), 0, 0);
                add(o, HEAD, 5 * Math.sin(t * 1.1), 35 * Math.sin(t * 0.8), 6 * Math.sin(t * 1.6));
                o.root[2] = (float) (3 * Math.sin(t * 1.6));
                break;
            }
            case WAVING: {
                if (t < 0.6) track(o, t, new double[]{0, 0.6}, new float[][][]{SIT, WAVEA});
                else if (t < 3.0) mix(o, WAVEA, WAVEB, sm((Math.sin((t - 0.6) * 9) + 1) / 2));
                else track(o, t, new double[]{3.0, 3.8, 4.5}, new float[][][]{WAVEA, SIT, SIT});
                break;
            }
            case SLEEPING: {
                track(o, t, new double[]{0, 0.9, 4.0, 4.6, 5.4, 6.0, 6.6, 7.3, 7.6}, new float[][][]{SIT, SLEEP, SLEEP, YAWN, YAWN, STRETCH, STRETCH, SIT, SIT});
                o.root[2] = (float) (t < 0.9 ? 10 * sm(t / 0.9) : t < 4 ? 10 : Math.max(0, 10 * (1 - (t - 4) / 0.6)));
                boolean asleep = t > 0.7 && t < 4.1;
                o.lids = asleep || (t > 4.5 && t < 5.5);
                o.mouth = t > 4.5 && t < 5.5;
                if (asleep) o.bob = (float) (0.12 * Math.sin(t * 1.6));
                break;
            }
            case YAWNING: {
                track(o, t, new double[]{0, 0.6, 1.5, 2.1, 2.8, 3.6}, new float[][][]{SIT, YAWN, YAWN, STRETCH, SIT, SIT});
                o.mouth = t > 0.5 && t < 1.6; o.lids = o.mouth;
                break;
            }
            case CURIOUS: {
                track(o, t, new double[]{0, 0.6, 1.4, 2.0, 2.6, 3.1, 3.9, 4.5, 5}, new float[][][]{SIT, AWAY, AWAY, TOWARD, TOWARD, PEEK, PEEK, SIT, SIT});
                float r = (float) (t < 2.6 ? 0 : t < 3.1 ? sm((t - 2.6) / 0.5) : t < 3.9 ? 1 : t < 4.5 ? 1 - sm((t - 3.9) / 0.6) : 0);
                o.root[0] = -12 * r; o.root[1] = -20 * r; o.root[2] = 16 * r;
                o.sx = 7.0f + 0.4f * r; o.sz = -0.4f + 3.2f * r; // se desliza hacia atras del hombro y se asoma detras de la cabeza
                break;
            }
            case EXCITED: {
                track(o, t, new double[]{0, 0.4, 3.4, 4.0, 4.4}, new float[][][]{SIT, UP, UP, SIT, SIT});
                int on = t > 0.4 && t < 3.4 ? 1 : 0;
                add(o, RARM, 0, 0, -12 * on * Math.sin(t * 12)); add(o, LARM, 0, 0, 12 * on * Math.sin(t * 12));
                add(o, RSHIN, on * 30 * Math.sin(t * 10), 0, 0); add(o, LSHIN, on * 30 * Math.sin(t * 10 + 3), 0, 0);
                add(o, HEAD, on * 12 * Math.sin(t * 10), 0, on * 8 * Math.sin(t * 5));
                o.bob = (float) (on * 0.55 * Math.abs(Math.sin(t * 6)));
                break;
            }
            case LOOK: { // mira alrededor
                set(o, SIT);
                add(o, HEAD, 6 * Math.sin(t * 0.9), 40 * Math.sin(t * 0.7), 4 * Math.sin(t * 0.7));
                break;
            }
            default: { // sentado
                set(o, SIT);
                add(o, HEAD, 4 * Math.sin(t * 0.5), 12 * Math.sin(t * 0.3), 0);
                add(o, RSHIN, 4 * Math.sin(t * 0.8), 0, 0); add(o, LSHIN, 4 * Math.sin(t * 0.8 + 1.5), 0, 0);
            }
        }
    }

    // ---------------------------------------------------------------- personalidad
    private static final int[] SPONT = {THINKING, WRITING, LEGS, LOOK, WAVING, CURIOUS, EXCITED, YAWNING};

    /** Una vez por cuadro y por jugador: elige que hace el mini y devuelve su pose en o. now en segundos. */
    public static void update(Brain b, Input in, double now, Pose o) {
        double dt = b.lastNow < 0 ? 0.05 : Math.max(0, Math.min(0.2, now - b.lastNow));
        b.lastNow = now;
        boolean busy = in.moving || in.sprint || in.air || in.swim || in.fly;
        // 4) y 3): sentado o una animacion espontanea (solo con el jugador quieto; si se mueve, la escena se termina)
        if (busy) { b.idleSince = -1; if (b.scene >= 0) { b.scene = -1; b.next = now + 4 + b.rnd.nextDouble() * 6; } }
        else if (b.idleSince < 0) { b.idleSince = now; if (b.next < now) b.next = now + 4 + b.rnd.nextDouble() * 6; }
        if (b.scene >= 0 && now - b.start > DUR[b.scene]) { b.last = b.scene; b.scene = -1; b.next = now + 6 + b.rnd.nextDouble() * 9; }
        if (!busy && b.scene < 0 && now >= b.next) {
            int s;
            if (now - b.idleSince > 40 && b.last != SLEEPING && b.rnd.nextInt(3) == 0) s = SLEEPING; // quieto mucho rato: se duerme
            else { do s = SPONT[b.rnd.nextInt(SPONT.length)]; while (s == b.last); }
            b.scene = s; b.start = now;
        }
        if (b.scene >= 0) scene(b.scene, now - b.start, o); else scene(SIT_S, now, o);

        // 2) reaccion: pega (levanta el puno)
        if (in.swing) b.swingAt = now;
        double sw = now - b.swingAt;
        if (sw < 0.6) { float k = sm(Math.min(1, sw / 0.15)) * (1 - sm((sw - 0.35) / 0.25)); add(o, RARM, -110 * k, 0, 10 * k); add(o, RFORE, -40 * k, 0, 0); }

        // 1) movimiento (se mezcla encima con suavidad)
        float r = (float) Math.min(1, dt * 6);
        b.sprintW += ((in.sprint ? 1 : 0) - b.sprintW) * r;
        b.airW += ((in.air && !in.swim && !in.fly ? 1 : 0) - b.airW) * r;
        b.swimW += ((in.swim ? 1 : 0) - b.swimW) * r;
        b.flyW += ((in.fly ? 1 : 0) - b.flyW) * r;
        b.sneakW += ((in.sneak ? 1 : 0) - b.sneakW) * r;
        b.react += ((in.moving ? 1 : 0) - b.react) * r;
        if (b.react > 0.01) { // caminando: se mece con el paso
            o.root[2] += (float) (4 * Math.sin(now * 8) * b.react);
            o.bob += (float) (0.12 * Math.abs(Math.sin(now * 8)) * b.react);
            add(o, HEAD, 3 * Math.sin(now * 8) * b.react, 0, 0);
        }
        blend(o, HOLD, b.sprintW); if (b.sprintW > 0.01) { o.root[0] += 10 * b.sprintW; o.root[2] += 6 * b.sprintW; }
        blend(o, UP, b.airW * 0.85f); if (b.airW > 0.01) { add(o, RSHIN, 25 * Math.sin(now * 12) * b.airW, 0, 0); add(o, LSHIN, 25 * Math.sin(now * 12 + 2) * b.airW, 0, 0); o.bob += (in.rising ? 0.3f : -0.1f) * b.airW; }
        blend(o, SWIM, b.swimW); o.root[0] += 25 * b.swimW;
        blend(o, FLY, b.flyW); o.root[0] -= 15 * b.flyW;
        if (b.sneakW > 0.01) { o.root[0] += 10 * b.sneakW; o.sy -= 0.3f * b.sneakW; }
        if (b.sprintW + b.airW + b.swimW + b.flyW > 0.3) { o.book = 0; o.pencil = false; o.lids = false; o.mouth = false; }
    }

    private static void blend(Pose o, float[][] p, float k) {
        if (k <= 0.001f) return;
        for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) o.a[i][j] += (p[i][j] - o.a[i][j]) * k;
    }
}
