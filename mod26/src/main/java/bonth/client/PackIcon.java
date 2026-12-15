package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Icono (pack.png) del texture pack que el jugador puso a mano (carpeta resourcepacks). Se carga una vez y se guarda. */
public final class PackIcon {
    private PackIcon() {}
    public record Icon(Identifier id, int w, int h) {}
    private static final Map<String, Icon> CACHE = new HashMap<>();
    private static final Icon NONE = new Icon(null, 0, 0);

    /** id del perfil ("file/Mi Pack.zip"). Devuelve null si no tiene icono. */
    public static Icon get(String id) {
        Icon c = CACHE.get(id);
        if (c != null) return c == NONE ? null : c;
        Icon r = NONE;
        try {
            String name = id.startsWith("file/") ? id.substring(5) : id;
            Path p = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(name);
            NativeImage img = null;
            if (Files.isDirectory(p)) {
                Path png = p.resolve("pack.png");
                if (Files.exists(png)) try (InputStream in = Files.newInputStream(png)) { img = NativeImage.read(in); }
            } else if (Files.exists(p)) {
                try (ZipFile z = new ZipFile(p.toFile())) {
                    ZipEntry e = z.getEntry("pack.png");
                    if (e != null) try (InputStream in = z.getInputStream(e)) { img = NativeImage.read(in); }
                }
            }
            if (img != null) {
                Identifier tex = Identifier.tryParse("bonthclient:packicon/" + Integer.toHexString(id.hashCode()));
                int w = img.getWidth(), h = img.getHeight();
                Compat.registerImage(tex, img);
                r = new Icon(tex, w, h);
            }
        } catch (Throwable t) { System.err.println("[Bonth] pack icon " + id + ": " + t); }
        CACHE.put(id, r);
        return r == NONE ? null : r;
    }
}
