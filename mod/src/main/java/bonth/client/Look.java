package bonth.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Cosmeticos y emotes de un jugador (datos que escribe Bonth Launcher o que llegan del servidor). Todo se valida y se limita. */
public class Look {
    public static final Set<String> PARTS = Set.of("Head", "Body", "RightArm", "LeftArm", "RightLeg", "LeftLeg");
    public static final Set<String> PARTICLES = Set.of("minecraft:flame", "minecraft:soul_fire_flame", "minecraft:end_rod", "minecraft:heart", "minecraft:snowflake", "minecraft:note");

    /** Caja en coordenadas de Blockbench (pixeles, y hacia arriba desde los pies). */
    public record Cube(float x0, float y0, float z0, float x1, float y1, float z1, int color) {}
    /** tracks: por parte, 3 ejes (pitch, yaw, roll) de {base, amplitud, frecuencia, fase, grados/s}. */
    public record Emote(String id, String name, double dur, boolean loop, Map<String, double[][]> tracks) {}

    public final Map<String, List<Cube>> byPart = new LinkedHashMap<>();
    public final List<Emote> emotes = new ArrayList<>();
    public String particle;
    public int cubeCount;
    /** Lleva una capa de Bonth: se oculta la de Minecraft. */
    public boolean cape;

    public boolean isEmpty() { return cubeCount == 0 && particle == null; }

    /** Un emote suelto (como lo escribe el launcher): null si no tiene movimientos validos. */
    public static Emote parseEmote(JsonObject eo) {
        try {
            if (!eo.has("parts")) return null;
            Map<String, double[][]> tracks = new LinkedHashMap<>();
            for (Map.Entry<String, JsonElement> p : eo.getAsJsonObject("parts").entrySet()) {
                if (!PARTS.contains(p.getKey())) continue;
                JsonArray axes = p.getValue().getAsJsonArray();
                double[][] t = new double[3][5];
                for (int a = 0; a < 3 && a < axes.size(); a++) for (int k = 0; k < 5 && k < axes.get(a).getAsJsonArray().size(); k++) t[a][k] = num(axes.get(a).getAsJsonArray().get(k), 3600f);
                tracks.put(p.getKey(), t);
            }
            if (tracks.isEmpty()) return null;
            double dur = Math.max(0.5, Math.min(30, eo.has("dur") ? eo.get("dur").getAsDouble() : 3));
            String name = eo.has("name") ? eo.get("name").getAsString() : eo.get("id").getAsString();
            return new Emote(eo.get("id").getAsString(), name.length() > 24 ? name.substring(0, 24) : name, dur, eo.has("loop") && eo.get("loop").getAsBoolean(), tracks);
        } catch (Exception e) { return null; }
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
            if (o.has("particle") && !o.get("particle").isJsonNull() && PARTICLES.contains(o.get("particle").getAsString())) l.particle = o.get("particle").getAsString();
            if (o.has("cubes")) {
                for (JsonElement e : o.getAsJsonArray("cubes")) {
                    if (l.cubeCount >= 500) break;
                    JsonObject c = e.getAsJsonObject();
                    String part = c.get("p").getAsString();
                    if (!PARTS.contains(part)) continue;
                    JsonArray f = c.getAsJsonArray("f"), t = c.getAsJsonArray("t");
                    int rgb = 0x9696A5;
                    try { rgb = Integer.parseInt(c.get("c").getAsString().replace("#", ""), 16) & 0xFFFFFF; } catch (Exception ignored) {}
                    l.byPart.computeIfAbsent(part, k -> new ArrayList<>()).add(new Cube(num(f.get(0), 64), num(f.get(1), 64), num(f.get(2), 64), num(t.get(0), 64), num(t.get(1), 64), num(t.get(2), 64), 0xFF000000 | rgb));
                    l.cubeCount++;
                }
            }
            if (o.has("emotes")) {
                for (JsonElement e : o.getAsJsonArray("emotes")) {
                    if (l.emotes.size() >= 8) break;
                    JsonObject eo = e.getAsJsonObject();
                    Map<String, double[][]> tracks = new LinkedHashMap<>();
                    for (Map.Entry<String, JsonElement> p : eo.getAsJsonObject("parts").entrySet()) {
                        if (!PARTS.contains(p.getKey())) continue;
                        JsonArray axes = p.getValue().getAsJsonArray();
                        double[][] t = new double[3][5];
                        for (int a = 0; a < 3 && a < axes.size(); a++) for (int k = 0; k < 5 && k < axes.get(a).getAsJsonArray().size(); k++) t[a][k] = num(axes.get(a).getAsJsonArray().get(k), 3600f);
                        tracks.put(p.getKey(), t);
                    }
                    if (tracks.isEmpty()) continue;
                    double dur = Math.max(0.5, Math.min(30, eo.has("dur") ? eo.get("dur").getAsDouble() : 3));
                    String name = eo.has("name") ? eo.get("name").getAsString() : eo.get("id").getAsString();
                    l.emotes.add(new Emote(eo.get("id").getAsString(), name.length() > 24 ? name.substring(0, 24) : name, dur, eo.has("loop") && eo.get("loop").getAsBoolean(), tracks));
                }
            }
        } catch (Exception ex) { System.err.println("[Bonth] Look invalido: " + ex); }
        return l;
    }

    public Emote emote(String id) {
        for (Emote e : emotes) if (e.id().equals(id)) return e;
        return null;
    }
}
