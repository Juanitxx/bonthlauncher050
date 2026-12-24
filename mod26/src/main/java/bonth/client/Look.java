package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Cosmeticos y emotes de un jugador (datos que escribe Bonth Client o que llegan del servidor). Todo se valida y se limita. */
public class Look {
    public static final Set<String> PARTS = Set.of("Head", "Body", "RightArm", "LeftArm", "RightLeg", "LeftLeg");
    /** Pistas extra de un emote: Root (mueve todo el cuerpo, pixeles), Waist (dobla el torso desde la cadera), Ball / BallK (pelota). */
    public static final Set<String> EMOTE_EXTRA = Set.of("Root", "RootR", "Waist", "Ball", "BallK");
    public static final Set<String> PARTICLES = Set.of("minecraft:flame", "minecraft:soul_fire_flame", "minecraft:end_rod", "minecraft:heart", "minecraft:snowflake", "minecraft:note", "minecraft:totem_of_undying", "minecraft:enchant", "minecraft:happy_villager", "minecraft:witch", "minecraft:electric_spark", "minecraft:firework", "minecraft:portal", "minecraft:cloud", "minecraft:soul", "minecraft:crit");

    /** Caja en coordenadas de Blockbench (pixeles, y hacia arriba desde los pies). */
    /** spin: grados por segundo alrededor del eje vertical del modelo; bob: cuanto sube y baja (px) mientras flota. */
    public record Cube(float x0, float y0, float z0, float x1, float y1, float z1, int color, float spin, float bob, int kind, float[] poly, int[] pcol) {
        public Cube(float x0, float y0, float z0, float x1, float y1, float z1, int color, float spin, float bob, int kind) { this(x0, y0, z0, x1, y1, z1, color, spin, bob, kind, null, null); }
        public Cube(float x0, float y0, float z0, float x1, float y1, float z1, int color) { this(x0, y0, z0, x1, y1, z1, color, 0f, 0f, 0); }
        public Cube(float x0, float y0, float z0, float x1, float y1, float z1, int color, float spin, float bob) { this(x0, y0, z0, x1, y1, z1, color, spin, bob, 0); }
    }
    /** tracks: por parte, 3 ejes (pitch, yaw, roll) de {base, amplitud, frecuencia, fase, grados/s}. */
    /** intro: segundos que van una sola vez antes del bucle (0 = sin intro); props: objetos del emote (sax, cuerda, luz...). */
    public record Emote(String id, String name, double dur, boolean loop, Map<String, double[][]> tracks, double intro, List<Prop> props, int variants) {}
    /** Objeto de un emote: malla propia; glass = lleva caras transparentes (luz). */
    public record Prop(String id, List<Cube> cubes, boolean glass) {}
    /** Marca de las caras transparentes (luz) en Cube.kind. */
    public static final int GLASS = 1 << 26;

    /** Limite de cajas por jugador (los modelos detallados usan muchas, pero se fusionan y se ocultan las caras interiores). */
    public static final int MAX_CUBES = 8000;
    public final Map<String, List<Cube>> byPart = new LinkedHashMap<>();
    public final List<Emote> emotes = new ArrayList<>();
    public String particle;
    public int cubeCount;
    /** Lleva una capa de Bonth: se oculta la de Minecraft. */
    public boolean cape;
    /** Capa con imagen: nombre de la imagen, cuantos cuadros y ms por cuadro (null = capa normal de cubos). */
    /** Lleva el Mini-Me (marca "minime" en los cubos): una copia pequena de su skin en el hombro derecho. */
    public boolean minime;
    /** Lleva el Brown Bear (marca "brownbear"): el osito en el hombro derecho. */
    public boolean bear;
    /** Pelaje del oso: 0 pardo (brownbear), 1 panda (pandabear), 2 polar (polarbear). */
    public int bearKind;
    /** Lleva el Ghost (marca "minighost"): el fantasmita enojado con cuchillo junto a su cabeza. */
    public boolean ghost;
    public String capeImg; public int capeFrames = 1, capeMs = 180;
    public List<Cube> imgCube;

    /** Cajas de una parte ya separadas (fijas / capa / ala izquierda / ala derecha) para no crear listas en cada fotograma. */
    public static final class Parts {
        public final List<Cube> fixed = new ArrayList<>(), cape = new ArrayList<>(), left = new ArrayList<>(), right = new ArrayList<>();
        /** Alas que aletean (k = 2), separadas por lado. */
        public final List<Cube> wingL = new ArrayList<>(), wingR = new ArrayList<>();
    }
    private Map<String, Parts> prepared;

    public Map<String, Parts> parts() {
        Map<String, Parts> r = prepared;
        if (r != null) return r;
        r = new LinkedHashMap<>();
        for (Map.Entry<String, List<Cube>> e : byPart.entrySet()) {
            Parts p = new Parts();
            for (Cube c : e.getValue()) {
                if ((c.kind() & 3) == 2) { if (c.x0() + c.x1() >= 0) p.wingR.add(c); else p.wingL.add(c); continue; }
                if ((c.kind() & 3) != 1) { p.fixed.add(c); continue; }
                p.cape.add(c);
                if (c.poly() != null) { if ((c.x0() + c.x1()) >= 0) p.right.add(c); else p.left.add(c); }
                else if (c.x0() >= 0) p.right.add(c);
                else if (c.x1() <= 0) p.left.add(c);
                else {
                    p.left.add(new Cube(c.x0(), c.y0(), c.z0(), 0f, c.y1(), c.z1(), c.color(), c.spin(), c.bob(), c.kind()));
                    p.right.add(new Cube(0f, c.y0(), c.z0(), c.x1(), c.y1(), c.z1(), c.color(), c.spin(), c.bob(), c.kind()));
                }
            }
            r.put(e.getKey(), p);
        }
        prepared = r;
        return r;
    }

    public boolean hasCape() { for (Parts p : parts().values()) if (!p.cape.isEmpty()) return true; return false; }
    public boolean hasWings() { for (Parts p : parts().values()) if (!p.wingL.isEmpty() || !p.wingR.isEmpty()) return true; return false; }

    public boolean isEmpty() { return cubeCount == 0 && particle == null && !minime && !bear && !ghost; }

    /** Un emote suelto (como lo escribe el launcher): null si no tiene movimientos validos. */
    public static Emote parseEmote(JsonObject eo) {
        try {
            if (!eo.has("parts")) return null;
            Map<String, double[][]> tracks = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> p : eo.getAsJsonObject("parts").entrySet()) {
                if (!PARTS.contains(p.getKey()) && !java.util.Arrays.asList(Limbs.JOINT).contains(p.getKey()) && !EMOTE_EXTRA.contains(p.getKey()) && !p.getKey().matches("[PRK]_[a-z0-9]{1,12}")) continue; // + codos y rodillas (+ cuerpo, cintura y pelota)
                JsonArray axes = p.getValue().getAsJsonArray();
                double[][] t = new double[3][5];
                for (int a = 0; a < 3 && a < axes.size(); a++) { JsonArray ax = axes.get(a).getAsJsonArray(); int len = ax.size() >= 9 ? Math.min(ax.size(), 5 + 2 * 400) : 5; t[a] = new double[len]; for (int k = 0; k < len && k < ax.size(); k++) t[a][k] = num(ax.get(k), 3600f); } // mas de 8 numeros = fotogramas clave
                tracks.put(p.getKey(), t);
            }
            if (tracks.isEmpty()) return null;
            double dur = Math.max(0.5, Math.min(30, eo.has("dur") ? eo.get("dur").getAsDouble() : 3));
            String name = eo.has("name") ? eo.get("name").getAsString() : eo.get("id").getAsString();
            double intro = eo.has("intro") ? Math.max(0, Math.min(dur - 0.1, eo.get("intro").getAsDouble())) : 0;
            return new Emote(eo.get("id").getAsString(), name.length() > 24 ? name.substring(0, 24) : name, dur, eo.has("loop") && eo.get("loop").getAsBoolean(), tracks, intro, parseProps(eo), eo.has("variants") ? Math.max(0, Math.min(9, eo.get("variants").getAsInt())) : 0);
        } catch (Exception e) { return null; }
    }


    /** Objetos de un emote (Saxophone: sax, cuerda, luz, notas): mallas en pixeles alrededor de su origen. polys con transparencia = luz. */
    static List<Prop> parseProps(JsonObject eo) {
        List<Prop> out = new ArrayList<>();
        try {
            if (!eo.has("props") || !eo.get("props").isJsonArray()) return out;
            List<Integer> pal = new ArrayList<>();
            if (eo.has("pal")) for (JsonElement c : eo.getAsJsonArray("pal")) { int rgb = 0xFFFFFF; try { rgb = Integer.parseInt(c.getAsString().replace("#", ""), 16) & 0xFFFFFF; } catch (Exception ignored) {} pal.add(rgb); }
            for (JsonElement pe : eo.getAsJsonArray("props")) {
                if (out.size() >= 32) break;
                JsonObject po = pe.getAsJsonObject();
                String id = po.get("id").getAsString();
                if (!id.matches("[a-z0-9]{1,12}")) continue;
                List<Cube> cubes = new ArrayList<>(); boolean glass = false;
                if (po.has("cubes")) for (JsonElement ce : po.getAsJsonArray("cubes")) {
                    if (cubes.size() >= 1500) break;
                    JsonArray a = ce.getAsJsonArray(); if (a.size() < 7) continue;
                    int ci = (int) num(a.get(6), 4096f), rgb = ci >= 0 && ci < pal.size() ? pal.get(ci) : 0x9696A5;
                    cubes.add(new Cube(num(a.get(0), 200f), num(a.get(1), 200f), num(a.get(2), 200f), num(a.get(3), 200f), num(a.get(4), 200f), num(a.get(5), 200f), 0xFF000000 | rgb, 0f, 0f, 0));
                }
                if (po.has("polys")) for (JsonElement ce : po.getAsJsonArray("polys")) {
                    if (cubes.size() >= 1700) break;
                    JsonArray a = ce.getAsJsonArray(); if (a.size() < 20) continue;
                    float[] pv = new float[12]; int[] cols = new int[4];
                    float mnx = 1e9f, mxx = -1e9f, mny = 1e9f, mxy = -1e9f, mnz = 1e9f, mxz = -1e9f;
                    for (int i = 0; i < 12; i++) pv[i] = num(a.get(i), 200f);
                    for (int i = 0; i < 4; i++) {
                        mnx = Math.min(mnx, pv[i * 3]); mxx = Math.max(mxx, pv[i * 3]); mny = Math.min(mny, pv[i * 3 + 1]); mxy = Math.max(mxy, pv[i * 3 + 1]); mnz = Math.min(mnz, pv[i * 3 + 2]); mxz = Math.max(mxz, pv[i * 3 + 2]);
                        int ci = (int) num(a.get(12 + i), 4096f), rgb = ci >= 0 && ci < pal.size() ? pal.get(ci) : 0xFFFFFF;
                        int al = Math.max(1, Math.min(255, Math.round(num(a.get(16 + i), 1f) * 255f)));
                        cols[i] = (al << 24) | rgb;
                    }
                    cubes.add(new Cube(mnx, mny, mnz, mxx, mxy, mxz, cols[0], 0f, 0f, GLASS, pv, cols)); glass = true;
                }
                if (!cubes.isEmpty() && (po.has("item") || po.has("block"))) { // item del juego (Rock Paper Scissors): la textura sale del Minecraft del jugador
                    boolean blk = po.has("block"); List<float[]> vx = ItemVox.get(blk ? "block" : "item", po.get(blk ? "block" : "item").getAsString());
                    if (vx != null) { cubes = new ArrayList<>(); for (float[] v : vx) cubes.add(new Cube(v[0], v[1], v[2], v[3], v[4], v[5], Float.floatToRawIntBits(v[6]), 0f, 0f, 0)); }
                }
                if (!cubes.isEmpty()) out.add(new Prop(id, cubes, glass));
            }
        } catch (Exception ignored) { }
        return out;
    }

    /** Cuadro de animacion (a) de cuantos (n), cada uno dura d ms (en pasos de 25 ms): para cajas y para poligonos. */
    private static int anim(JsonObject c) {
        if (!c.has("n") || !c.has("a")) return 0;
        return (Math.max(0, Math.min(63, (int) num(c.get("a"), 63f))) << 8) | (Math.max(0, Math.min(63, (int) num(c.get("n"), 63f))) << 14)
            | (Math.max(1, Math.min(255, (int) ((c.has("d") ? num(c.get("d"), 6000f) : 125f) / 25f))) << 20);
    }

    /** Ventanas de tiempo de una pieza ("w": [periodo, desde, hasta, desde, hasta...] en ms): solo se dibuja dentro de alguna. */
    static int[] win(JsonObject c) {
        if (!c.has("w") || !c.get("w").isJsonArray()) return null;
        JsonArray a = c.getAsJsonArray("w"); int n = Math.min(a.size(), 13);
        if (n < 3 || n % 2 == 0) return null;
        int[] w = new int[n];
        try { for (int i = 0; i < n; i++) w[i] = (int) Math.max(0, Math.min(600000, a.get(i).getAsDouble())); } catch (Exception e) { return null; }
        return w[0] < 1000 ? null : w;
    }

    private static float num(JsonElement e, float lim) {
        float v = e != null && e.isJsonPrimitive() ? e.getAsFloat() : 0f;
        if (Float.isNaN(v) || Float.isInfinite(v)) return 0f;
        return Math.max(-lim, Math.min(lim, v));
    }

    public static Look parse(JsonObject o) {
        Look l = new Look();
        if (o == null) return l;
        try {
            if (o.has("cape") && !o.get("cape").isJsonNull()) l.cape = o.get("cape").getAsBoolean();
            if (o.has("particle") && !o.get("particle").isJsonNull() && java.util.Arrays.stream(o.get("particle").getAsString().split("\\+")).allMatch(PARTICLES::contains)) l.particle = o.get("particle").getAsString();
            if (o.has("cubes")) {
                for (JsonElement e : o.getAsJsonArray("cubes")) {
                    if (l.cubeCount >= MAX_CUBES) break;
                    JsonObject c = e.getAsJsonObject();
                    String part = c.get("p").getAsString();
                    if (c.has("x")) { // capa con imagen: "nombre:cuadros:ms"
                        String[] xs = c.get("x").getAsString().split(":");
                        if (xs.length > 0 && "minime".equals(xs[0])) { l.minime = true; continue; }
                        if (xs.length > 0 && "brownbear".equals(xs[0])) { l.bear = true; continue; }
                        if (xs.length > 0 && "minighost".equals(xs[0])) { l.ghost = true; continue; }
                        if (xs.length > 0 && "pandabear".equals(xs[0])) { l.bear = true; l.bearKind = 1; continue; }
                        if (xs.length > 0 && "polarbear".equals(xs[0])) { l.bear = true; l.bearKind = 2; continue; }
                        if (xs.length == 3 && xs[0].matches("[a-z0-9-]{1,40}")) {
                            try {
                                l.capeImg = xs[0]; l.capeFrames = Math.max(1, Math.min(64, Integer.parseInt(xs[1]))); l.capeMs = Math.max(30, Math.min(5000, Integer.parseInt(xs[2])));
                                // Tamano de la imagen: el que trae la capa (f/t) o el de una capa normal
                                float ix0 = -5f, iy0 = 8f, ix1 = 5f, iy1 = 24f;
                                if (c.has("f") && c.has("t") && c.getAsJsonArray("f").size() >= 2 && c.getAsJsonArray("t").size() >= 2) { JsonArray jf = c.getAsJsonArray("f"), jt = c.getAsJsonArray("t"); float a0 = num(jf.get(0), 16), b0 = num(jf.get(1), 32), a1 = num(jt.get(0), 16), b1 = num(jt.get(1), 32); if (a1 - a0 > 1f && b1 - b0 > 1f) { ix0 = a0; iy0 = b0; ix1 = a1; iy1 = b1; } }
                                l.imgCube = java.util.List.of(new Cube(ix0, iy0, 4.05f, ix1, iy1, 4.06f, 0xFFFFFFFF, l.capeFrames, l.capeMs, 1 | (1 << 30)));
                            } catch (NumberFormatException ignored) { l.capeImg = null; }
                        }
                        continue;
                    }
                    if (!PARTS.contains(part)) continue;
                    if (c.has("v")) { // poligono (cuadrilatero) con color por vertice
                        JsonArray v = c.getAsJsonArray("v"), pc = c.getAsJsonArray("c");
                        if (v.size() < 12 || pc.size() < 4) continue;
                        float[] pv = new float[12]; int[] cols = new int[4];
                        float mnx = 1e9f, mxx = -1e9f, mny = 1e9f, mxy = -1e9f, mnz = 1e9f, mxz = -1e9f;
                        for (int i = 0; i < 12; i++) pv[i] = num(v.get(i), 64);
                        for (int i = 0; i < 4; i++) {
                            mnx = Math.min(mnx, pv[i * 3]); mxx = Math.max(mxx, pv[i * 3]); mny = Math.min(mny, pv[i * 3 + 1]); mxy = Math.max(mxy, pv[i * 3 + 1]); mnz = Math.min(mnz, pv[i * 3 + 2]); mxz = Math.max(mxz, pv[i * 3 + 2]);
                            int rgbv = 0x9696A5;
                            try { rgbv = Integer.parseInt(pc.get(i).getAsString().replace("#", ""), 16) & 0xFFFFFF; } catch (Exception ignored) {}
                            cols[i] = 0xFF000000 | rgbv;
                        }
                        l.byPart.computeIfAbsent(part, k -> new ArrayList<>()).add(new Cube(mnx, mny, mnz, mxx, mxy, mxz, cols[0],
                            c.has("s") ? Math.max(-720f, Math.min(720f, num(c.get("s"), 720f))) : 0f, c.has("b") ? Math.max(0f, Math.min(4f, num(c.get("b"), 4f))) : 0f,
                            (c.has("k") ? Math.max(0, Math.min(2, (int) num(c.get("k"), 2f))) : 0) | anim(c), pv, cols));
                        l.cubeCount++;
                        continue;
                    }
                    JsonArray f = c.getAsJsonArray("f"), t = c.getAsJsonArray("t");
                    int rgb = 0x9696A5;
                    try { rgb = Integer.parseInt(c.get("c").getAsString().replace("#", ""), 16) & 0xFFFFFF; } catch (Exception ignored) {}
                    l.byPart.computeIfAbsent(part, k -> new ArrayList<>()).add(new Cube(num(f.get(0), 64), num(f.get(1), 64), num(f.get(2), 64), num(t.get(0), 64), num(t.get(1), 64), num(t.get(2), 64), 0xFF000000 | rgb,
                        c.has("s") ? Math.max(-720f, Math.min(720f, num(c.get("s"), 720f))) : 0f, c.has("b") ? Math.max(0f, Math.min(4f, num(c.get("b"), 4f))) : 0f,
                        (c.has("k") ? Math.max(0, Math.min(2, (int) num(c.get("k"), 2f))) : 0) | (c.has("m") ? (Math.max(0, Math.min(63, (int) num(c.get("m"), 63f))) << 2) : 0)
                        // Capa animada: cuadro (a) de cuantos (n), cada uno dura d ms; solo se dibuja cuando le toca.
                        | (c.has("n") && c.has("a") ? ((Math.max(0, Math.min(63, (int) num(c.get("a"), 63f))) << 8) | (Math.max(0, Math.min(63, (int) num(c.get("n"), 63f))) << 14)
                            | (Math.max(1, Math.min(255, (int) ((c.has("d") ? num(c.get("d"), 6000f) : 125f) / 25f))) << 20)) : 0), null, win(c)));
                    l.cubeCount++;
                }
            }
            if (o.has("emotes")) {
                for (JsonElement e : o.getAsJsonArray("emotes")) {
                    if (l.emotes.size() >= 16) break; // 16 con Bonth+
                    Emote em = parseEmote(e.getAsJsonObject()); // mismo lector que el armario: incluye codos y rodillas
                    if (em != null) l.emotes.add(em);
                }
            }
        } catch (Exception ex) { System.err.println("[Bonth] Invalid look: " + ex); }
        return l;
    }

    public Emote emote(String id) {
        for (Emote e : emotes) if (e.id().equals(id)) return e;
        return null;
    }
}
