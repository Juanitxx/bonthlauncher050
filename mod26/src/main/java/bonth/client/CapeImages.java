package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/** Capas con imagen de verdad (ilustraciones animadas). La imagen es una tira vertical con todos los cuadros;
 *  se baja una vez del repo de Bonth a bonth-capes/ y se registra como textura. */
public final class CapeImages {
    private static final String BASE = "https://raw.githubusercontent.com/Juanitxx/bonthlauncher050/main/launcher/ui/capes/";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static final Map<String, Identifier> READY = new HashMap<>();
    private static final Map<String, Long> TRIED = new HashMap<>();
    private static final java.util.Set<String> LOADING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private CapeImages() {}

    private static Path file(String key) { return FabricLoader.getInstance().getGameDir().resolve("bonth-capes").resolve(key + ".png"); }

    /** Textura de la capa, o null mientras se descarga (entonces se dibuja solo la tela lisa). Se llama desde el render. */
    public static Identifier get(String key) {
        Identifier id = READY.get(key);
        if (id != null) return id;
        Path f = file(key);
        long now = System.currentTimeMillis();
        Long t = TRIED.get(key);
        if (t != null && now - t < 10000) return null;
        TRIED.put(key, now);
        try {
            if (Files.exists(f) && Files.size(f) > 0) {
                try (InputStream in = Files.newInputStream(f)) {
                    NativeImage img = NativeImage.read(in);
                    Identifier tex = Identifier.tryParse("bonthclient:cape/" + key);
                    Compat.registerImage(tex, img);
                    READY.put(key, tex);
                    return tex;
                }
            }
        } catch (Throwable e) { System.err.println("[Bonth] Could not load cape image " + key + ": " + e); try { Files.deleteIfExists(f); } catch (Throwable ignored) {} }
        download(key, f);
        return null;
    }

    private static void download(String key, Path f) {
        if (!LOADING.add(key)) return;
        try {
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling(key + ".part");
            HTTP.sendAsync(HttpRequest.newBuilder(URI.create(BASE + key + ".png")).timeout(Duration.ofSeconds(30)).GET().build(), HttpResponse.BodyHandlers.ofFile(tmp))
                .whenComplete((r, e) -> {
                    try { if (e == null && r.statusCode() == 200) Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); else Files.deleteIfExists(tmp); } catch (Throwable ignored) {}
                    LOADING.remove(key); TRIED.remove(key);
                });
        } catch (Throwable e) { LOADING.remove(key); }
    }
}
