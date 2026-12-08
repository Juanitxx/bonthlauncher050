package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Skins de las cuentas (las guarda Bonth Client en bonth-skins/): cabeza y mini cuerpo para los menus. */
public class Skins {
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static final Map<String, Long> TRIED = new HashMap<>();

    /** Textura 64x64 de la skin del jugador, o null si el launcher no la dejo. */
    public static Identifier of(String name) {
        if (name == null || name.isEmpty()) return null;
        String key = name.toLowerCase().replaceAll("[^a-z0-9_]", "");
        Identifier id = CACHE.get(key);
        if (id != null) return id;
        long now = System.currentTimeMillis();
        Long tried = TRIED.get(key);
        if (tried != null && now - tried < 15000) return null;
        TRIED.put(key, now);
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-skins").resolve(key + ".png");
            if (!Files.exists(f)) return null;
            try (InputStream in = Files.newInputStream(f)) {
                NativeImage img = NativeImage.read(in);
                if (img.getWidth() != 64 || img.getHeight() < 32) { img.close(); return null; }
                Identifier tex = Identifier.tryParse("bonthclient:skin/" + key);
                Compat.registerImage(tex, img);
                CACHE.put(key, tex);
                return tex;
            }
        } catch (Throwable e) { System.err.println("[Bonth] No se pudo cargar la skin de " + name + ": " + e); return null; }
    }

    /** Cabeza (con la capa del sombrero) en un cuadrado de size px. Devuelve false si no hay skin. */
    public static boolean head(GuiGraphicsExtractor c, String name, int x, int y, int size) {
        Identifier t = of(name);
        if (t == null) return false;
        Compat.tex(c, t, x, y, size, size, 8f, 8f, 8, 8, 64, 64);
        Compat.tex(c, t, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
        return true;
    }

    /** Mini cuerpo completo (16x32 px por cada s). Los brazos y piernas de la capa izquierda solo existen en skins nuevas (64x64). */
    public static boolean figure(GuiGraphicsExtractor c, String name, int x, int y, int s) {
        Identifier t = of(name);
        if (t == null) return false;
        boolean modern = true;
        Compat.tex(c, t, x + 4 * s, y, 8 * s, 8 * s, 8f, 8f, 8, 8, 64, 64);
        Compat.tex(c, t, x + 4 * s, y + 8 * s, 8 * s, 12 * s, 20f, 20f, 8, 12, 64, 64);
        Compat.tex(c, t, x, y + 8 * s, 4 * s, 12 * s, 44f, 20f, 4, 12, 64, 64);
        Compat.tex(c, t, x + 12 * s, y + 8 * s, 4 * s, 12 * s, 36f, 52f, 4, 12, 64, 64);
        Compat.tex(c, t, x + 4 * s, y + 20 * s, 4 * s, 12 * s, 4f, 20f, 4, 12, 64, 64);
        Compat.tex(c, t, x + 8 * s, y + 20 * s, 4 * s, 12 * s, 20f, 52f, 4, 12, 64, 64);
        Compat.tex(c, t, x + 4 * s, y, 8 * s, 8 * s, 40f, 8f, 8, 8, 64, 64);
        return modern;
    }

    public record Thumb(Identifier id, int w, int h) {}
    private static final Map<String, Thumb> THUMBS = new HashMap<>();
    private static final Map<String, Long> THUMB_TRIED = new HashMap<>();
    private static final Map<String, Long> THUMB_STAMP = new HashMap<>();
    private static final Map<String, Long> THUMB_CHECKED = new HashMap<>();
    private static int thumbVersion;
    /** Tras equipar algo se mira el archivo del preview cada 0.4 s durante unos segundos (normalmente cada 3 s). */
    private static long fastUntil;
    public static void fast() { fastUntil = System.currentTimeMillis() + 12000; }
    private static boolean isFast(long now) { return now < fastUntil; }

    /** Imagen que dibuja el launcher en bonth-skins/cos-ID.png (vista previa de un cosmetico, un emote o tu outfit girando). Se recarga si el launcher la cambia. Null si todavia no esta. */
    public static Thumb thumb(String itemId) {
        if (itemId == null || itemId.isEmpty()) return null;
        String key = itemId.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        Thumb t = THUMBS.get(key);
        long now = System.currentTimeMillis();
        if (t != null) {
            Long chk = THUMB_CHECKED.get(key);
            if (chk != null && now - chk < (isFast(now) ? 400 : 3000)) return t;
            THUMB_CHECKED.put(key, now);
            try {
                Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-skins").resolve("cos-" + key + ".png");
                long m = Files.exists(f) ? Files.getLastModifiedTime(f).toMillis() : -1;
                Long old = THUMB_STAMP.get(key);
                if (m < 0 || (old != null && old == m)) return t;
            } catch (Throwable ignored) { return t; }
            THUMBS.remove(key);
        }
        Long tried = THUMB_TRIED.get(key);
        if (tried != null && now - tried < (isFast(now) ? 400 : 4000)) return t;
        THUMB_TRIED.put(key, now);
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-skins").resolve("cos-" + key + ".png");
            if (!Files.exists(f)) return t;
            long stamp = Files.getLastModifiedTime(f).toMillis();
            try (InputStream in = Files.newInputStream(f)) {
                NativeImage img = NativeImage.read(in);
                int w = img.getWidth(), h = img.getHeight();
                Identifier tex = Identifier.tryParse("bonthclient:thumb/" + key.replace('-', '_') + "_v" + (thumbVersion++));
                Compat.registerImage(tex, img);
                t = new Thumb(tex, w, h);
                THUMBS.put(key, t);
                THUMB_STAMP.put(key, stamp);
                THUMB_CHECKED.put(key, now);
                return t;
            }
        } catch (Throwable e) { System.err.println("[Bonth] No se pudo cargar la vista previa de " + itemId + ": " + e); return t; }
    }

    /** Un fotograma de una hoja de imagenes (cols x rows) dibujado ajustado dentro del cuadro. False si la hoja todavia no esta. */
    public static boolean drawSheet(GuiGraphicsExtractor c, String id, int cols, int rows, int frame, int x, int y, int w, int h) {
        Thumb t = thumb(id);
        if (t == null) return false;
        int fw = t.w() / cols, fh = t.h() / rows;
        if (fw <= 0 || fh <= 0) return false;
        int f = Math.floorMod(frame, cols * rows);
        float u = (f % cols) * fw, v = (f / cols) * fh;
        float s = Math.min(w / (float) fw, h / (float) fh);
        int dw = Math.max(1, Math.round(fw * s)), dh = Math.max(1, Math.round(fh * s));
        Compat.tex(c, t.id(), x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, u, v, fw, fh, t.w(), t.h());
        return true;
    }

    /** Fotograma de un emote segun el tiempo (la hoja trae 12 fotogramas de un ciclo). */
    public static int emoteFrame(Look.Emote e, double t) {
        double dur = e == null || e.dur() <= 0.2 ? 3 : e.dur();
        double tc = e != null && e.loop() ? t % dur : Math.min(t % (dur + 0.9), dur - 0.001);
        return (int) Math.floor(tc / dur * 12);
    }

    /** Dibuja la vista previa ajustada dentro del cuadro. Devuelve false si no existe. */
    public static boolean drawThumb(GuiGraphicsExtractor c, String itemId, int x, int y, int w, int h) {
        Thumb t = thumb(itemId);
        if (t == null) return false;
        float s = Math.min(w / (float) t.w(), h / (float) t.h());
        int dw = Math.max(1, Math.round(t.w() * s)), dh = Math.max(1, Math.round(t.h() * s));
        Compat.tex(c, t.id(), x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0f, 0f, t.w(), t.h(), t.w(), t.h());
        return true;
    }

    /** Angulo de un eje de una pista del emote en el instante t (grados). */
    private static double ang(double[] tr, double t) { return tr[0] + tr[1] * Math.sin(2 * Math.PI * tr[2] * t + tr[3]) + tr[4] * t; }

    /**
     * Mini cuerpo en 2D con el emote en marcha (vista de frente): cada parte gira alrededor de su articulacion.
     * Es una vista previa sencilla: el giro de lado (roll) se ve como giro, y el de adelante/atras (pitch) como acortamiento.
     * e == null deja al personaje quieto. Mide 16s x 32s px.
     */
    public static boolean pose(GuiGraphicsExtractor c, String name, int x, int y, int s, Look.Emote e, double t) {
        Identifier tex = of(name);
        if (tex == null) return false;
        double tc = e == null ? 0 : e.loop() ? t : (t % (e.dur() + 0.9));
        if (e != null && !e.loop() && tc > e.dur()) tc = e.dur();
        // parte, u, v, w, h, x, y destino, pivote (px relativo a la parte)
        Object[][] parts = {
            {"Body", 20, 20, 8, 12, 4, 8, 0.0, 0.0},
            {"RightLeg", 4, 20, 4, 12, 4, 20, 0.0, 0.0},
            {"LeftLeg", 20, 52, 4, 12, 8, 20, 0.0, 0.0},
            {"RightArm", 44, 20, 4, 12, 0, 8, 0.0, 0.0},
            {"LeftArm", 36, 52, 4, 12, 12, 8, 0.0, 0.0},
            {"Head", 8, 8, 8, 8, 4, 0, 0.0, 8.0},
        };
        for (Object[] p : parts) {
            String nm = (String) p[0];
            int u = (Integer) p[1], v = (Integer) p[2], w = (Integer) p[3], h = (Integer) p[4], dx = (Integer) p[5], dy = (Integer) p[6];
            double roll = 0, pitch = 0;
            if (e != null) { double[][] tr = e.tracks().get(nm); if (tr != null) { pitch = ang(tr[0], tc); roll = ang(tr[2], tc); } }
            double fore = Math.max(0.25, Math.abs(Math.cos(Math.toRadians(pitch))));
            // articulacion: arriba de brazos y piernas, abajo de la cabeza
            float px = x + (dx + w / 2f) * s, py = y + (nm.equals("Head") ? dy + h : dy) * s;
            Compat.push(c, px, py, 1f);
            Compat.rotate(c, (float) roll);
            int dh = Math.max(1, (int) Math.round(h * s * fore)), dw = w * s;
            int top = nm.equals("Head") ? -dh : 0;
            Compat.tex(c, tex, -dw / 2, top, dw, dh, (float) u, (float) v, w, h, 64, 64);
            // capa exterior (sombrero, mangas, pantalones, chaqueta)
            int ou = nm.equals("Head") ? 40 : nm.equals("Body") ? 20 : nm.equals("RightArm") ? 44 : nm.equals("LeftArm") ? 52 : nm.equals("RightLeg") ? 4 : 4;
            int ov = nm.equals("Head") ? 8 : nm.equals("Body") ? 36 : nm.equals("RightArm") ? 36 : nm.equals("LeftArm") ? 52 : nm.equals("RightLeg") ? 36 : 52;
            Compat.tex(c, tex, -dw / 2, top, dw, dh, (float) ou, (float) ov, w, h, 64, 64);
            Compat.pop(c);
        }
        return true;
    }
}
