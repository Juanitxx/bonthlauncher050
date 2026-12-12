package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Capas con imagen (ilustraciones animadas): la tira de cuadros se baja una vez a bonth-capes/ y se usa como textura. */
public final class CapeImages {
    private static final String BASE = "https://raw.githubusercontent.com/Juanitxx/bonthlauncher050/main/launcher/ui/capes/";
    private static final Map<String, ResourceLocation> READY = new HashMap<String, ResourceLocation>();
    private static final Map<String, Long> TRIED = new ConcurrentHashMap<String, Long>();
    private static final Set<String> LOADING = ConcurrentHashMap.newKeySet();

    private CapeImages() {}

    private static File file(String key) { return new File(Files2.gameDir(), "bonth-capes/" + key + ".png"); }

    /** Textura de la capa, o null mientras se descarga. Se llama desde el render. */
    public static ResourceLocation get(String key) {
        ResourceLocation id = READY.get(key);
        if (id != null) return id;
        long now = System.currentTimeMillis();
        Long t = TRIED.get(key);
        if (t != null && now - t < 10000) return null;
        TRIED.put(key, now);
        File f = file(key);
        try {
            if (f.exists() && f.length() > 0) {
                BufferedImage img = ImageIO.read(f);
                if (img != null) {
                    id = Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("bonthcape_" + key.replace('-', '_'), new DynamicTexture(img));
                    READY.put(key, id);
                    return id;
                }
                f.delete();
            }
        } catch (Throwable e) { System.err.println("[Bonth] Could not load cape image " + key + ": " + e); f.delete(); }
        download(key, f);
        return null;
    }

    private static void download(final String key, final File f) {
        if (!LOADING.add(key)) return;
        Http.POOL.submit(new Runnable() { public void run() {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(BASE + key + ".png").openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(30000);
                if (c.getResponseCode() == 200) {
                    byte[] b = Http.readAll(c.getInputStream());
                    f.getParentFile().mkdirs();
                    FileOutputStream o = new FileOutputStream(f);
                    o.write(b); o.close();
                }
            } catch (Exception ignored) {}
            finally { LOADING.remove(key); TRIED.remove(key); }
        } });
    }
}
