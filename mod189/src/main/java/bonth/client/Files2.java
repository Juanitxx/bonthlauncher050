package bonth.client;

import net.minecraft.client.Minecraft;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Lectura y escritura de archivos de texto (Java 8) y la carpeta del juego. */
public final class Files2 {
    private Files2() {}

    public static File gameDir() { return Minecraft.getMinecraft().mcDataDir; }
    public static File game(String name) { return new File(gameDir(), name); }

    public static String read(File f) throws java.io.IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
    public static void write(File f, String s) throws java.io.IOException {
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        Files.write(f.toPath(), s.getBytes(StandardCharsets.UTF_8));
    }
}
