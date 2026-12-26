package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Emote "f1" (F1): igual que el bote (mismo movimiento real con W/S, girar con el raton, A/D/ESPACIO/agacharse lo terminan;
 * todo eso lo hace BoatEmote), pero aparece un carro de F1 debajo del jugador: salta, se mete en la cabina casi acostado,
 * agarra el volante y maneja. Al terminar se baja de un saltito y el carro se encoge. Las ruedas giran segun lo que avanza
 * (o retrocede) y las de adelante y el volante giran cuando dobla. Solo lo ven los jugadores con Bonth.
 */
public final class KartEmote {
    private KartEmote() { }

    public static final String ID = "f1";
    /** Aparecer y subirse (s): mientras tanto W/S quedan quietas (BoatEmote.preTick). */
    public static final double SUMMON = 1.0;
    /** Bajarse (s): el jugador ya se mueve normal; solo es la animacion. */
    private static final double EXIT = 0.55;
    /** Cuanto baja el jugador para quedar sentado en la cabina (pixeles) y cuanto se recuesta (rad). */
    private static final float SEAT = 6f;
    private static final double RECLINE = 0.42;

    static boolean is(Look.Emote e) { return e != null && ID.equals(e.id); }

    // ---------------------------------------------------------------- modelo (pixeles, cadera del jugador en y = 0, el frente es -z)
    private static final float[][] BODY = {{-7.5f, -5.5f, -22f, 7.5f, -4.7f, 19f}, {-1.5f, -5.7f, -20f, 1.5f, -5.5f, 17f}, {-7f, -5.5f, 19f, 7f, -2.5f, 23f}, {-5.15f, -5.5f, 19.5f, -4.85f, -2.6f, 23.2f}, {-2.65f, -5.5f, 19.5f, -2.35f, -2.6f, 23.2f}, {-0.15f, -5.5f, 19.5f, 0.15f, -2.6f, 23.2f}, {2.35f, -5.5f, 19.5f, 2.65f, -2.6f, 23.2f}, {4.85f, -5.5f, 19.5f, 5.15f, -2.6f, 23.2f}, {-0.6f, -2.2f, 22.6f, 0.6f, -1.2f, 23.1f}, {-4.5f, -4.7f, -19f, 4.5f, 2.5f, 4f}, {-1.2f, 2.5f, -19f, 1.2f, 2.6f, -7f}, {3.5f, 2.5f, -7f, 4.7f, 3.4f, 5.5f}, {-4.7f, 2.5f, -7f, -3.5f, 3.4f, 5.5f}, {-4.7f, 2.5f, -8f, 4.7f, 3.6f, -7f}, {-3.5f, 2.2f, -7f, 3.5f, 2.5f, 5f}, {-3.6f, -4f, -25f, 3.6f, 1.5f, -19f}, {-2.6f, -4f, -29f, 2.6f, 0f, -25f}, {-1.6f, -3.8f, -32f, 1.6f, -1.4f, -29f}, {-1.2f, -3.6f, -33f, 1.2f, -2f, -32f}, {-0.8f, 1.5f, -25f, 0.8f, 1.6f, -19f}, {-0.6f, 0f, -29f, 0.6f, 0.1f, -25f}, {3.6f, -2.5f, -24f, 3.7f, 0.5f, -20f}, {-3.7f, -2.5f, -24f, -3.6f, 0.5f, -20f}, {-13.5f, -5f, -35f, 13.5f, -4.4f, -29.5f}, {-13f, -4.1f, -33f, 13f, -3.6f, -30.5f}, {-12.5f, -3.3f, -32f, 12.5f, -2.9f, -30f}, {13.5f, -5.2f, -35.5f, 14.1f, -1.4f, -28.5f}, {-14.1f, -5.2f, -35.5f, -13.5f, -1.4f, -28.5f}, {0.6f, -4.4f, -32f, 1.2f, -3.6f, -30f}, {-1.2f, -4.4f, -32f, -0.6f, -3.6f, -30f}, {4.5f, -4.7f, -5f, 8.8f, 0.2f, 8f}, {-8.8f, -4.7f, -5f, -4.5f, 0.2f, 8f}, {4.7f, -3.5f, -5.2f, 8.6f, -0.2f, -4.8f}, {-8.6f, -3.5f, -5.2f, -4.7f, -0.2f, -4.8f}, {4.5f, -4.7f, 8f, 7.5f, -1.8f, 14f}, {-7.5f, -4.7f, 8f, -4.5f, -1.8f, 14f}, {4.6f, 0.2f, -3f, 8.7f, 0.3f, 6f}, {-8.7f, 0.2f, -3f, -4.6f, 0.3f, 6f}, {5f, 2.5f, -7f, 5.3f, 3.6f, -6.7f}, {-5.3f, 2.5f, -7f, -5f, 3.6f, -6.7f}, {5f, 3.4f, -7.2f, 7.5f, 4.6f, -6.4f}, {-7.5f, 3.4f, -7.2f, -5f, 4.6f, -6.4f}, {5.1f, 3.6f, -7.3f, 7.4f, 4.4f, -7.2f}, {-7.4f, 3.6f, -7.3f, -5.1f, 4.4f, -7.2f}, {-4f, -4.7f, 6f, 4f, 3f, 12f}, {-3.2f, -4.7f, 12f, 3.2f, 2f, 16f}, {-2.2f, -4.7f, 16f, 2.2f, 0f, 19f}, {-2f, 3f, 12f, 2f, 13f, 16f}, {-1.6f, 9.6f, 11.8f, 1.6f, 12.4f, 12.1f}, {-2.1f, 13f, 12f, 2.1f, 13.6f, 16f}, {2f, 7f, 12.5f, 2.1f, 11f, 15.5f}, {-2.1f, 7f, 12.5f, -2f, 11f, 15.5f}, {-0.3f, 3f, 16f, 0.3f, 8.5f, 21f}, {8.9f, -1f, 18.5f, 9.5f, 9.5f, 24.5f}, {-9.5f, -1f, 18.5f, -8.9f, 9.5f, 24.5f}, {-8.9f, 6.5f, 19f, 8.9f, 7.4f, 24f}, {-8.9f, 7.9f, 19.5f, 8.9f, 8.6f, 22.5f}, {-8.9f, 8.6f, 19.5f, 8.9f, 8.7f, 20.4f}, {-0.4f, 0f, 20f, 0.4f, 6.5f, 22f}, {-8.9f, 0.5f, 20f, 8.9f, 1f, 23f}, {9.5f, 3f, 19f, 9.6f, 8f, 23f}, {-9.6f, 3f, 19f, -9.5f, 8f, 23f}, {4.5f, -0.5f, -21.6f, 8.6f, -0.1f, -20.4f}, {-8.6f, -0.5f, -21.6f, -4.5f, -0.1f, -20.4f}, {4.5f, -2.8f, -21.4f, 8.6f, -2.4f, -20.6f}, {-8.6f, -2.8f, -21.4f, -4.5f, -2.4f, -20.6f}, {4f, 0f, 12.4f, 8.2f, 0.4f, 13.6f}, {-8.2f, 0f, 12.4f, -4f, 0.4f, 13.6f}, {4f, -2.4f, 12.6f, 8.2f, -2f, 13.4f}, {-8.2f, -2.4f, 12.6f, -4f, -2f, 13.4f}, {-0.5f, 3.4f, -7.8f, 0.5f, 13.4f, -7.1f}, {-5.3f, 12.8f, -7.8f, 5.3f, 13.4f, -7.1f}, {4.7f, 12.8f, -7f, 5.3f, 13.4f, 12f}, {-5.3f, 12.8f, -7f, -4.7f, 13.4f, 12f}, {-5.3f, 12.8f, 11.4f, 5.3f, 13.4f, 12.2f}};
    private static final int[] BODY_C = {0xFF1D1D23, 0xFF8A6A3A, 0xFF1D1D23, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31, 0xFFFF3B3B, 0xFFE0262F, 0xFFF4F4F6, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF2A2A31, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF16161A, 0xFFF4F4F6, 0xFFF4F4F6, 0xFFF4F4F6, 0xFFF4F4F6, 0xFF1D1D23, 0xFFE0262F, 0xFFF4F4F6, 0xFFE0262F, 0xFFE0262F, 0xFF1D1D23, 0xFF1D1D23, 0xFFE0262F, 0xFFE0262F, 0xFF16161A, 0xFF16161A, 0xFFE0262F, 0xFFE0262F, 0xFFF4F4F6, 0xFFF4F4F6, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFFC3C6CD, 0xFFC3C6CD, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF16161A, 0xFF16161A, 0xFFF4F4F6, 0xFFF4F4F6, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF1D1D23, 0xFFE0262F, 0xFFF4F4F6, 0xFF1D1D23, 0xFF1D1D23, 0xFFF4F4F6, 0xFFF4F4F6, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF16161A, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31, 0xFF2A2A31};
    private static final float[][] STEER = {{-2.8f, 5.2f, -6f, 2.8f, 7.4f, -5.4f}, {2.6f, 4.6f, -6.1f, 3.8f, 7.6f, -5.3f}, {-3.8f, 4.6f, -6.1f, -2.6f, 7.6f, -5.3f}, {-1.2f, 6f, -6.15f, 1.2f, 7f, -6.05f}, {1.6f, 6.2f, -6.12f, 2.1f, 6.7f, -6.05f}, {-2.1f, 6.2f, -6.12f, -1.6f, 6.7f, -6.05f}, {1.6f, 5.5f, -6.12f, 2.1f, 5.9f, -6.05f}, {-2.1f, 5.5f, -6.12f, -1.6f, 5.9f, -6.05f}, {-0.4f, 3.4f, -9f, 0.4f, 5.6f, -5.8f}};
    private static final int[] STEER_C = {0xFF1D1D23, 0xFFE0262F, 0xFFE0262F, 0xFF3FD0FF, 0xFFFFD34D, 0xFFFFD34D, 0xFFF4F4F6, 0xFFF4F4F6, 0xFF1D1D23};
    private static final float[][] WFR = {{8.6f, -6f, -22.764f, 12.6f, 2.4f, -19.236f}, {8.6f, -3.564f, -25.2f, 12.6f, -0.036f, -16.8f}, {8.6f, -5.412f, -24.024f, 12.6f, 1.812f, -17.976f}, {8.6f, -4.824f, -24.612f, 12.6f, 1.224f, -17.388f}, {12.58f, -2.3f, -18.392f, 12.66f, -1.3f, -17.392f}, {12.58f, -0.102f, -19.302f, 12.66f, 0.898f, -18.302f}, {12.58f, 0.808f, -21.5f, 12.66f, 1.808f, -20.5f}, {12.58f, -0.102f, -23.698f, 12.66f, 0.898f, -22.698f}, {12.58f, -2.3f, -24.608f, 12.66f, -1.3f, -23.608f}, {12.58f, -4.498f, -23.698f, 12.66f, -3.498f, -22.698f}, {12.58f, -5.408f, -21.5f, 12.66f, -4.408f, -20.5f}, {12.58f, -4.498f, -19.302f, 12.66f, -3.498f, -18.302f}, {12.55f, -4.152f, -23.352f, 12.72f, 0.552f, -18.648f}, {12.7f, -2.556f, -21.756f, 13f, -1.044f, -20.244f}, {12.7f, -3.816f, -21.25f, 12.85f, 0.216f, -20.75f}, {12.7f, -2.05f, -23.016f, 12.85f, -1.55f, -18.984f}};
    private static final int[] WFR_C = {0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF2C2C33, 0xFFC9A14A, 0xFF2A2A31, 0xFF2A2A31};
    private static final float[][] WFL = {{-12.6f, -6f, -22.764f, -8.6f, 2.4f, -19.236f}, {-12.6f, -3.564f, -25.2f, -8.6f, -0.036f, -16.8f}, {-12.6f, -5.412f, -24.024f, -8.6f, 1.812f, -17.976f}, {-12.6f, -4.824f, -24.612f, -8.6f, 1.224f, -17.388f}, {-12.66f, -2.3f, -18.392f, -12.58f, -1.3f, -17.392f}, {-12.66f, -0.102f, -19.302f, -12.58f, 0.898f, -18.302f}, {-12.66f, 0.808f, -21.5f, -12.58f, 1.808f, -20.5f}, {-12.66f, -0.102f, -23.698f, -12.58f, 0.898f, -22.698f}, {-12.66f, -2.3f, -24.608f, -12.58f, -1.3f, -23.608f}, {-12.66f, -4.498f, -23.698f, -12.58f, -3.498f, -22.698f}, {-12.66f, -5.408f, -21.5f, -12.58f, -4.408f, -20.5f}, {-12.66f, -4.498f, -19.302f, -12.58f, -3.498f, -18.302f}, {-12.72f, -4.152f, -23.352f, -12.55f, 0.552f, -18.648f}, {-13f, -2.556f, -21.756f, -12.7f, -1.044f, -20.244f}, {-12.85f, -3.816f, -21.25f, -12.7f, 0.216f, -20.75f}, {-12.85f, -2.05f, -23.016f, -12.7f, -1.55f, -18.984f}};
    private static final int[] WFL_C = {0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF2C2C33, 0xFFC9A14A, 0xFF2A2A31, 0xFF2A2A31};
    private static final float[][] WRR = {{8.2f, -6f, 10.942f, 13.4f, 3.8f, 15.058f}, {8.2f, -3.158f, 8.1f, 13.4f, 0.958f, 17.9f}, {8.2f, -5.314f, 9.472f, 13.4f, 3.114f, 16.528f}, {8.2f, -4.628f, 8.786f, 13.4f, 2.428f, 17.214f}, {13.38f, -1.6f, 16.126f, 13.46f, -0.6f, 17.126f}, {13.38f, 0.964f, 15.064f, 13.46f, 1.964f, 16.064f}, {13.38f, 2.026f, 12.5f, 13.46f, 3.026f, 13.5f}, {13.38f, 0.964f, 9.936f, 13.46f, 1.964f, 10.936f}, {13.38f, -1.6f, 8.874f, 13.46f, -0.6f, 9.874f}, {13.38f, -4.164f, 9.936f, 13.46f, -3.164f, 10.936f}, {13.38f, -5.226f, 12.5f, 13.46f, -4.226f, 13.5f}, {13.38f, -4.164f, 15.064f, 13.46f, -3.164f, 16.064f}, {13.35f, -3.844f, 10.256f, 13.52f, 1.644f, 15.744f}, {13.5f, -1.982f, 12.118f, 13.8f, -0.218f, 13.882f}, {13.5f, -3.452f, 12.75f, 13.65f, 1.252f, 13.25f}, {13.5f, -1.35f, 10.648f, 13.65f, -0.85f, 15.352f}};
    private static final int[] WRR_C = {0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF2C2C33, 0xFFC9A14A, 0xFF2A2A31, 0xFF2A2A31};
    private static final float[][] WRL = {{-13.4f, -6f, 10.942f, -8.2f, 3.8f, 15.058f}, {-13.4f, -3.158f, 8.1f, -8.2f, 0.958f, 17.9f}, {-13.4f, -5.314f, 9.472f, -8.2f, 3.114f, 16.528f}, {-13.4f, -4.628f, 8.786f, -8.2f, 2.428f, 17.214f}, {-13.46f, -1.6f, 16.126f, -13.38f, -0.6f, 17.126f}, {-13.46f, 0.964f, 15.064f, -13.38f, 1.964f, 16.064f}, {-13.46f, 2.026f, 12.5f, -13.38f, 3.026f, 13.5f}, {-13.46f, 0.964f, 9.936f, -13.38f, 1.964f, 10.936f}, {-13.46f, -1.6f, 8.874f, -13.38f, -0.6f, 9.874f}, {-13.46f, -4.164f, 9.936f, -13.38f, -3.164f, 10.936f}, {-13.46f, -5.226f, 12.5f, -13.38f, -4.226f, 13.5f}, {-13.46f, -4.164f, 15.064f, -13.38f, -3.164f, 16.064f}, {-13.52f, -3.844f, 10.256f, -13.35f, 1.644f, 15.744f}, {-13.8f, -1.982f, 12.118f, -13.5f, -0.218f, 13.882f}, {-13.65f, -3.452f, 12.75f, -13.5f, 1.252f, 13.25f}, {-13.65f, -1.35f, 10.648f, -13.5f, -0.85f, 15.352f}};
    private static final int[] WRL_C = {0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFF18181B, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFFE0262F, 0xFF2C2C33, 0xFFC9A14A, 0xFF2A2A31, 0xFF2A2A31};
    /** Pivotes (cadera en y = 0): ruedas, volante. */
    private static final float[][] PIV = {{10.6f, -1.8f, -21f}, {-10.6f, -1.8f, -21f}, {10.8f, -1.1f, 13f}, {-10.8f, -1.1f, 13f}};
    private static final float[] SW_PIV = {0f, 6.2f, -5.7f};
    /** De "cadera en 0" a la vista del modelo: el piso del carro queda en los pies (y = 0). */
    private static final float UP = 6f;

    private static List<Look.Cube> body, steer;
    @SuppressWarnings("unchecked") private static final List<Look.Cube>[] WHEELS = new List[4];

    private static List<Look.Cube> cubes(float[][] b, int[] c) {
        List<Look.Cube> o = new ArrayList<Look.Cube>(b.length);
        for (int i = 0; i < b.length; i++) o.add(new Look.Cube(b[i][0], b[i][1] + UP, b[i][2], b[i][3], b[i][4] + UP, b[i][5], c[i], 0f, 0f, 0));
        return Collections.unmodifiableList(o);
    }
    private static void load() {
        if (body != null) return;
        List<Look.Cube> b = new ArrayList<Look.Cube>(cubes(BODY, BODY_C));
        steer = cubes(STEER, STEER_C);
        WHEELS[0] = cubes(WFR, WFR_C); WHEELS[1] = cubes(WFL, WFL_C); WHEELS[2] = cubes(WRR, WRR_C); WHEELS[3] = cubes(WRL, WRL_C);
        body = Collections.unmodifiableList(b);
    }

    // ---------------------------------------------------------------- estado por jugador
    /** [0]=inicio del emote (ms), [1]=cuando termino (ms, 0 = sigue), [2..3]=ultima x,z, [4]=edad de esa posicion, [5]=avance por tick,
     *  [6]=giro de las ruedas (rad), [7]=volante (-1..1), [8]=ultimo yaw, [9]=ultimo nanoTime */
    private static final Map<UUID, double[]> ST = new HashMap<UUID, double[]>();

    /** El kart de este jugador se ve (manejando o bajandose). Se llama una vez por cuadro antes de dibujarlo. */
    static boolean visible(AbstractClientPlayer p) {
        long st = Emotes.kartStart(p);
        double[] s = ST.get(p.getUniqueID());
        long now = System.currentTimeMillis();
        if (st >= 0) {
            if (s == null || s[0] != st) {
                s = new double[]{st, 0, p.posX, p.posZ, p.ticksExisted, 0, 0, 0, p.renderYawOffset, System.nanoTime()};
                ST.put(p.getUniqueID(), s);
                if (ST.size() > 64) { Minecraft mc = Minecraft.getMinecraft(); for (Iterator<UUID> it = ST.keySet().iterator(); it.hasNext(); ) { UUID u = it.next(); if (!u.equals(p.getUniqueID()) && (mc.theWorld == null || mc.theWorld.getPlayerEntityByUUID(u) == null)) it.remove(); } }
            }
            s[1] = 0;
            return true;
        }
        if (s == null) return false;
        if (s[1] == 0) s[1] = now;
        if (now - s[1] > EXIT * 1000) { ST.remove(p.getUniqueID()); return false; }
        return true;
    }

    /** Ruedas y volante: lo que avanzo y lo que giro desde el ultimo cuadro. */
    private static double[] update(AbstractClientPlayer p, double[] s) {
        long now = System.nanoTime();
        double dt = Math.max(0, Math.min(0.1, (now - s[9]) / 1e9));
        s[9] = now;
        if (p.ticksExisted != (int) s[4]) {
            int ticks = Math.max(1, Math.min(10, p.ticksExisted - (int) s[4]));
            double dx = (p.posX - s[2]) / ticks, dz = (p.posZ - s[3]) / ticks, yaw = Math.toRadians(p.renderYawOffset);
            s[5] = dx * -Math.sin(yaw) + dz * Math.cos(yaw);
            s[2] = p.posX; s[3] = p.posZ; s[4] = p.ticksExisted;
        }
        if (s[1] != 0) s[5] *= Math.exp(-dt * 8); // bajandose: frena
        s[6] += s[5] * 20 * 16 / 4.55 * dt; // bloques/s -> pixeles/s -> radianes (radio medio de las ruedas)
        double dyaw = p.renderYawOffset - s[8];
        while (dyaw > 180) dyaw -= 360; while (dyaw < -180) dyaw += 360;
        s[8] = p.renderYawOffset;
        double rate = dt > 0 ? dyaw / dt : 0; // grados por segundo
        double want = Math.max(-1, Math.min(1, rate / 120.0));
        s[7] += (want - s[7]) * (1 - Math.exp(-dt * 6));
        return s;
    }

    private static double clamp01(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    private static double ease(double x) { x = clamp01(x); return x * x * (3 - 2 * x); }
    private static double seg(double t, double a, double b) { return ease((t - a) / (b - a)); }
    private static double lerp(double a, double b, double k) { return a + (b - a) * k; }
    private static double pop(double x) { x = clamp01(x); double c1 = 1.9, c3 = c1 + 1; return 1 + c3 * Math.pow(x - 1, 3) + c1 * Math.pow(x - 1, 2); }

    /** t = segundos manejando; te = segundos desde que se bajo (-1 = sigue arriba). sit 0..1, salto 0..1. */
    private static double sitOf(double t, double te) { return te >= 0 ? 1 - seg(te, 0.05, 0.4) : seg(t, 0.4, 0.8); }
    private static double hopOf(double t, double te) { return te >= 0 ? Math.sin(Math.PI * clamp01(te / 0.45)) : Math.sin(Math.PI * clamp01((t - 0.3) / 0.5)); }

    // ---------------------------------------------------------------- pose del jugador
    /** Sentado con las manos en el volante (se llama despues de que Minecraft coloque el modelo, mientras dura el emote). */
    static void pose(AbstractClientPlayer p, ModelPlayer m, float armY) {
        double[] s = ST.get(p.getUniqueID());
        double t = (System.currentTimeMillis() - Emotes.kartStart(p)) / 1000.0;
        poseAt(m, armY, t, -1, s == null ? 0 : s[7], s == null ? 0 : s[5]);
    }

    /** Bajandose: el emote ya termino (el jugador camina normal) y se ve como se baja de un saltito. */
    static boolean exitPose(AbstractClientPlayer p, ModelPlayer m, float armY) {
        double[] s = ST.get(p.getUniqueID());
        if (s == null || s[1] == 0) return false;
        double te = (System.currentTimeMillis() - s[1]) / 1000.0;
        if (te > EXIT) return false;
        poseAt(m, armY, 99, te, 0, 0);
        return true;
    }

    private static void poseAt(ModelPlayer m, float armY, double t, double te, double steer, double vel) {
        double sit = sitOf(t, te), hop = hopOf(t, te), rec = RECLINE * sit;
        // piernas: rectas hacia adelante, metidas en la nariz (encogidas en el salto)
        float legP = (float) (lerp(0, -1.536, sit) - 0.5 * hop), legY = (float) (0.05 * sit);
        m.bipedRightLeg.rotateAngleX = legP; m.bipedRightLeg.rotateAngleY = legY; m.bipedRightLeg.rotateAngleZ = 0;
        m.bipedLeftLeg.rotateAngleX = legP; m.bipedLeftLeg.rotateAngleY = -legY; m.bipedLeftLeg.rotateAngleZ = 0;
        // brazos: un poco arriba en el salto y despues al volante (siguen el giro)
        double hold = te >= 0 ? 1 - seg(te, 0, 0.25) : seg(t, 0.55, 0.9);
        double st = steer * 0.35 * hold;
        float armP = (float) (lerp(0, -1.50, hold) - 0.7 * hop * (1 - hold));
        m.bipedRightArm.rotateAngleX = armP; m.bipedRightArm.rotateAngleY = 0; m.bipedRightArm.rotateAngleZ = (float) (-0.21 * hold + st);
        m.bipedLeftArm.rotateAngleX = armP; m.bipedLeftArm.rotateAngleY = 0; m.bipedLeftArm.rotateAngleZ = (float) (0.21 * hold + st);
        // torso recostado hacia atras desde la cadera (como en un F1); en las curvas se inclina un poco
        m.bipedBody.rotateAngleX = (float) -rec;
        m.bipedBody.rotateAngleZ = (float) (-steer * 0.08 * hold);
        m.bipedHead.rotateAngleX += (float) (-0.1 * sit);
        if (te < 0 && t > SUMMON) m.bipedHead.rotateAngleX += (float) (Math.sin(t * 1.4) * 0.02);
        // altura: sube en el salto, sentado queda mas abajo (en la cabina) con un rebote al caer
        double land = te < 0 ? 0.8 * Math.sin(Math.PI * clamp01((t - 0.8) / 0.2)) : 0;
        float dy = (float) (SEAT * sit - 8 * hop + land);
        // cuello y hombros siguen al torso recostado (las partes del modelo no van encadenadas)
        // en 1.8.9 los pivotes se ponen en valor absoluto (Minecraft no los reinicia todos)
        float c = (float) Math.cos(rec), sn = (float) Math.sin(rec), neckY = dy + 12f - 12f * c, neckZ = 12f * sn;
        m.bipedHead.rotationPointX = 0f; m.bipedHead.rotationPointY = neckY; m.bipedHead.rotationPointZ = neckZ;
        m.bipedBody.rotationPointX = 0f; m.bipedBody.rotationPointY = neckY; m.bipedBody.rotationPointZ = neckZ;
        m.bipedRightArm.rotationPointX = -5f; m.bipedRightArm.rotationPointY = neckY + armY * c; m.bipedRightArm.rotationPointZ = neckZ - armY * sn;
        m.bipedLeftArm.rotationPointX = 5f; m.bipedLeftArm.rotationPointY = neckY + armY * c; m.bipedLeftArm.rotationPointZ = neckZ - armY * sn;
        m.bipedRightLeg.rotationPointY = 12f + dy; m.bipedLeftLeg.rotationPointY = 12f + dy;
        m.bipedRightLeg.rotationPointZ = 0.1f - (float) (0.5 * sit); m.bipedLeftLeg.rotationPointZ = 0.1f - (float) (0.5 * sit);
    }

    // ---------------------------------------------------------------- el carro (cajas de color, como los cosmeticos)
    /** Dibuja el carro de este jugador (en el espacio del modelo del jugador: y hacia abajo, pies en y = 1.5). */
    static void render(AbstractClientPlayer p) {
        double[] s = ST.get(p.getUniqueID());
        if (s == null) return;
        load();
        update(p, s);
        double t = (System.currentTimeMillis() - s[0]) / 1000.0, te = s[1] == 0 ? -1 : (System.currentTimeMillis() - s[1]) / 1000.0;
        double scale = te >= 0 ? 1 - seg(te, 0.15, EXIT) : pop(t / 0.45);
        if (scale <= 0.01) return;
        double land = te < 0 ? 0.03 * Math.sin(Math.PI * clamp01((t - 0.8) / 0.2)) : 0; // se hunde un poquito al caer el jugador
        GlStateManager.pushMatrix();
        GlStateManager.translate(0f, 1.5f, 0f);
        GlStateManager.scale((float) scale, (float) scale, (float) scale);
        GlStateManager.translate(0f, (float) (-1.5 + land), 0f);
        CosmeticsRender.boxes(body, 0f, 24f);
        float spin = (float) Math.toDegrees(s[6] % (Math.PI * 2)), steerDeg = (float) (s[7] * 30);
        for (int i = 0; i < 4; i++) {
            float[] pv = PIV[i];
            float mx = -pv[0] / 16f, my = (24f - (pv[1] + UP)) / 16f, mz = pv[2] / 16f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(mx, my, mz);
            if (i < 2) GlStateManager.rotate(steerDeg, 0f, 1f, 0f); // adelante: doblan con el volante (a la derecha = yaw sube)
            GlStateManager.rotate(spin, 1f, 0f, 0f);
            GlStateManager.translate(-mx, -my, -mz);
            CosmeticsRender.boxes(WHEELS[i], 0f, 24f);
            GlStateManager.popMatrix();
        }
        {
            float mx = -SW_PIV[0] / 16f, my = (24f - (SW_PIV[1] + UP)) / 16f, mz = SW_PIV[2] / 16f;
            GlStateManager.pushMatrix();
            GlStateManager.translate(mx, my, mz);
            GlStateManager.rotate((float) (-s[7] * 70), 0f, 0f, 1f);
            GlStateManager.translate(-mx, -my, -mz);
            CosmeticsRender.boxes(steer, 0f, 24f);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
    }
}
