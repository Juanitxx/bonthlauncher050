package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

/** Imagenes que deja Bonth Client en bonth-skins/: skins de las cuentas y vistas previas de cosmeticos y emotes. */
public final class Skins {
    private Skins() {}

    public static final class Thumb { final ResourceLocation id; final int w, h; Thumb(ResourceLocation id, int w, int h) { this.id = id; this.w = w; this.h = h; } }
    private static final Map<String, Thumb> THUMBS = new HashMap<String, Thumb>();
    private static final Map<String, Long> STAMP = new HashMap<String, Long>(), CHECKED = new HashMap<String, Long>(), TRIED = new HashMap<String, Long>();
    private static int version;
    private static long fastUntil;
    public static void fast() { fastUntil = System.currentTimeMillis() + 12000; }

    private static File dir() { return Files2.game("bonth-skins"); }

    private static Thumb load(String key, File f, String kind) {
        try {
            BufferedImage img = ImageIO.read(f);
            if (img == null) return null;
            ResourceLocation rl = new ResourceLocation("bonthclient", kind + "/" + key.replaceAll("[^a-z0-9_]", "_") + "_v" + (version++));
            Minecraft.getMinecraft().getTextureManager().loadTexture(rl, new DynamicTexture(img));
            return new Thumb(rl, img.getWidth(), img.getHeight());
        } catch (Throwable e) { System.err.println("[Bonth] Could not load image " + f.getName() + ": " + e); return null; }
    }

    /** Imagen bonth-skins/cos-ID.png (se recarga si el launcher la cambia). Null si todavia no esta. */
    public static Thumb thumb(String itemId) {
        if (itemId == null || itemId.isEmpty()) return null;
        String key = itemId.toLowerCase().replaceAll("[^a-z0-9_-]", "_");
        File f = new File(dir(), "cos-" + key + ".png");
        long now = System.currentTimeMillis();
        boolean fast = now < fastUntil;
        Thumb t = THUMBS.get(key);
        if (t != null) {
            Long chk = CHECKED.get(key);
            if (chk != null && now - chk < (fast ? 400 : 3000)) return t;
            CHECKED.put(key, now);
            long m = f.exists() ? f.lastModified() : -1;
            Long old = STAMP.get(key);
            if (m < 0 || (old != null && old == m)) return t;
            Minecraft.getMinecraft().getTextureManager().deleteTexture(t.id);
            THUMBS.remove(key);
        }
        Long tried = TRIED.get(key);
        if (tried != null && now - tried < (fast ? 400 : 4000)) return null;
        TRIED.put(key, now);
        if (!f.exists()) return null;
        Thumb n = load(key, f, "thumb");
        if (n == null) return null;
        THUMBS.put(key, n); STAMP.put(key, f.lastModified()); CHECKED.put(key, now);
        return n;
    }

    private static final Map<String, Thumb> SKINS = new HashMap<String, Thumb>();
    /** Skin 64x64 de una cuenta (bonth-skins/nombre.png), o null. */
    public static Thumb skin(String name) {
        if (name == null || name.isEmpty()) return null;
        String key = name.toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (SKINS.containsKey(key)) return SKINS.get(key);
        Long tried = TRIED.get("skin:" + key);
        long now = System.currentTimeMillis();
        if (tried != null && now - tried < 15000) return null;
        TRIED.put("skin:" + key, now);
        File f = new File(dir(), key + ".png");
        if (!f.exists()) return null;
        Thumb t = load(key, f, "skin");
        if (t != null && t.w == 64) SKINS.put(key, t);
        return t != null && t.w == 64 ? t : null;
    }

    public static void tex(ResourceLocation rl, int x, int y, int w, int h, float u, float v, int uw, int vh, int tw, int th) {
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1f, 1f, 1f, 1f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(rl);
        Gui.drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, tw, th);
    }

    /** Cabeza (con el sombrero) de la cuenta. False si no hay skin. */
    public static boolean head(String name, int x, int y, int size) {
        Thumb t = skin(name);
        if (t == null) return false;
        tex(t.id, x, y, size, size, 8, 8, 8, 8, 64, 64);
        tex(t.id, x, y, size, size, 40, 8, 8, 8, 64, 64);
        return true;
    }

    /** Vista previa ajustada al cuadro. False si no existe. */
    public static boolean drawThumb(String itemId, int x, int y, int w, int h) {
        Thumb t = thumb(itemId);
        if (t == null) return false;
        float s = Math.min(w / (float) t.w, h / (float) t.h);
        int dw = Math.max(1, Math.round(t.w * s)), dh = Math.max(1, Math.round(t.h * s));
        tex(t.id, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, 0, 0, t.w, t.h, t.w, t.h);
        return true;
    }

    /** Un fotograma de una hoja (cols x rows). False si la hoja no esta. */
    public static boolean drawSheet(String id, int cols, int rows, int frame, int x, int y, int w, int h) {
        Thumb t = thumb(id);
        if (t == null) return false;
        int fw = t.w / cols, fh = t.h / rows;
        if (fw <= 0 || fh <= 0) return false;
        int f = Math.floorMod(frame, cols * rows);
        float s = Math.min(w / (float) fw, h / (float) fh);
        int dw = Math.max(1, Math.round(fw * s)), dh = Math.max(1, Math.round(fh * s));
        tex(t.id, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh, (f % cols) * fw, (f / cols) * fh, fw, fh, t.w, t.h);
        return true;
    }

    /** Fotograma de un emote segun el tiempo (la hoja trae 12 fotogramas de un ciclo). */
    public static int emoteFrame(Look.Emote e, double t) {
        double dur = e == null || e.dur <= 0.2 ? 3 : e.dur;
        double tc = e != null && e.loop ? t % dur : Math.min(t % (dur + 0.9), dur - 0.001);
        return (int) Math.floor(tc / dur * 12);
    }
}
