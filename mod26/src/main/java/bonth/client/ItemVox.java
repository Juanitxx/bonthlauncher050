package bonth.client;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Items de Minecraft hechos cubitos para los objetos de los emotes (Rock Paper Scissors): la textura sale del propio
 * juego del jugador (assets/minecraft/textures/...), no se trae ninguna. Cada cubo = {x0, y0, z0, x1, y1, z1, color}
 * en pixeles del modelo (como el visor); el color va como bits de float. null si no se encuentra la textura.
 */
final class ItemVox {
    private static final Map<String, List<float[]>> CACHE = new HashMap<String, List<float[]>>();
    private ItemVox() {}

    static synchronized List<float[]> get(String kind, String name) {
        if (name == null || !name.matches("[a-z0-9_]{1,40}")) return null;
        String key = kind + "/" + name;
        if (CACHE.containsKey(key)) return CACHE.get(key);
        List<float[]> out = null;
        try {
            BufferedImage img = read(kind, name);
            if (img != null) out = "block".equals(kind) ? block(img) : item(img);
        } catch (Throwable ignored) {}
        CACHE.put(key, out);
        return out;
    }

    private static BufferedImage read(String kind, String name) throws Exception {
        String[] paths = { "assets/minecraft/textures/" + kind + "/" + name + ".png", "assets/minecraft/textures/" + kind + "s/" + name + ".png" };
        ClassLoader[] cls = { ItemVox.class.getClassLoader(), Thread.currentThread().getContextClassLoader() };
        for (ClassLoader cl : cls) {
            if (cl == null) continue;
            for (String p : paths) {
                InputStream in = cl.getResourceAsStream(p);
                if (in == null) continue;
                try { BufferedImage img = javax.imageio.ImageIO.read(in); if (img != null) return img; } finally { in.close(); }
            }
        }
        return null;
    }

    private static float c(int argb) { return Float.intBitsToFloat(argb | 0xFF000000); }

    /** Item plano: un voxel por pixel (8 px de ancho en total, como un item en la mano), se juntan los seguidos del mismo color. */
    private static List<float[]> item(BufferedImage img) {
        int w = Math.min(64, img.getWidth()), h = Math.min(64, img.getWidth()); // texturas animadas: solo el primer cuadro
        float px = 8f / w, th = 0.45f;
        List<float[]> out = new ArrayList<float[]>();
        for (int y = 0; y < h; y++) {
            int x = 0;
            while (x < w) {
                int a = img.getRGB(x, y);
                if ((a >>> 24) < 128) { x++; continue; }
                int e = x;
                while (e + 1 < w && img.getRGB(e + 1, y) == a) e++;
                out.add(new float[]{ (x - w / 2f) * px, (h / 2f - y - 1) * px, -th / 2, (e + 1 - w / 2f) * px, (h / 2f - y) * px, th / 2, c(a) });
                x = e + 1;
            }
        }
        return out.isEmpty() ? null : out;
    }

    /** Bloque pequeno (5.8 px): las 6 caras con la textura reducida a 8x8. */
    private static List<float[]> block(BufferedImage img) {
        int n = 8, w = img.getWidth(), s = Math.max(1, w / n);
        int[][] col = new int[n][n];
        for (int gy = 0; gy < n; gy++) for (int gx = 0; gx < n; gx++) {
            long r = 0, g = 0, b = 0; int k = 0;
            for (int yy = 0; yy < s; yy++) for (int xx = 0; xx < s; xx++) {
                int px = Math.min(w - 1, gx * s + xx), py = Math.min(w - 1, gy * s + yy), a = img.getRGB(px, py);
                r += (a >> 16) & 255; g += (a >> 8) & 255; b += a & 255; k++;
            }
            col[gy][gx] = (int) (r / k) << 16 | (int) (g / k) << 8 | (int) (b / k);
        }
        float S = 5.8f, h = S / 2, cs = S / n;
        List<float[]> out = new ArrayList<float[]>();
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            float u0 = -h + i * cs, u1 = u0 + cs, v0 = h - (j + 1) * cs, v1 = v0 + cs;
            float cc = c(col[j][i]);
            out.add(new float[]{ u0, v0, -h, u1, v1, -h + cs, cc });        // frente
            out.add(new float[]{ -u1, v0, h - cs, -u0, v1, h, cc });        // atras
            out.add(new float[]{ -h, v0, -u1, -h + cs, v1, -u0, cc });      // izquierda
            out.add(new float[]{ h - cs, v0, u0, h, v1, u1, cc });          // derecha
            out.add(new float[]{ u0, h - cs, -v1, u1, h, -v0, cc });        // arriba
            out.add(new float[]{ u0, -h, v0, u1, -h + cs, v1, cc });        // abajo
        }
        return out;
    }
}
