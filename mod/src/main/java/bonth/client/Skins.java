package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Skins de las cuentas (las guarda Bonth Launcher en bonth-skins/): cabeza y mini cuerpo para los menus. */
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
    public static boolean head(DrawContext c, String name, int x, int y, int size) {
        Identifier t = of(name);
        if (t == null) return false;
        Compat.tex(c, t, x, y, size, size, 8f, 8f, 8, 8, 64, 64);
        Compat.tex(c, t, x, y, size, size, 40f, 8f, 8, 8, 64, 64);
        return true;
    }

    /** Mini cuerpo completo (16x32 px por cada s). Los brazos y piernas de la capa izquierda solo existen en skins nuevas (64x64). */
    public static boolean figure(DrawContext c, String name, int x, int y, int s) {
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

    /** Vista previa de un cosmetico (la dibuja el launcher en bonth-skins/cos-ID.png). Null si todavia no esta. */
    public static Thumb thumb(String itemId) {
        if (itemId == null || itemId.isEmpty()) return null;
        String key = itemId.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        Thumb t = THUMBS.get(key);
        if (t != null) return t;
        long now = System.currentTimeMillis();
        Long tried = THUMB_TRIED.get(key);
        if (tried != null && now - tried < 4000) return null;
        THUMB_TRIED.put(key, now);
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-skins").resolve("cos-" + key + ".png");
            if (!Files.exists(f)) return null;
            try (InputStream in = Files.newInputStream(f)) {
                NativeImage img = NativeImage.read(in);
                int w = img.getWidth(), h = img.getHeight();
                Identifier tex = Identifier.tryParse("bonthclient:thumb/" + key.replace('-', '_'));
                Compat.registerImage(tex, img);
                t = new Thumb(tex, w, h);
                THUMBS.put(key, t);
                return t;
            }
        } catch (Throwable e) { System.err.println("[Bonth] No se pudo cargar la vista previa de " + itemId + ": " + e); return null; }
    }

    /** Dibuja la vista previa ajustada dentro del cuadro. Devuelve false si no existe. */
    public static boolean drawThumb(DrawContext c, String itemId, int x, int y, int w, int h) {
        Thumb t = thumb(itemId);
        if (t == null) return false;
        float s = Math.min(w / (float) t.w(), h / (float) t.h());
        int dw = Math.max(1, Math.round(t.w() * s)), dh = Math.max(1, Math.round(t.h() * s));
        Compat.tex(c, t.id(), x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0f, 0f, t.w(), t.h(), t.w(), t.h());
        return true;
    }
}
