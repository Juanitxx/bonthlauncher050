package bonth.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Musica del menu de Bonth (javax.sound). Se controla desde los ajustes del launcher (bonth-settings.json). */
public class Music26 {
    public static boolean on = true; public static float volume = 0.5f;
    private static Clip clip; private static boolean starting, failed; private static long stamp = -1; private static int ticks;

    public static void tick(Minecraft mc) {
        if (ticks++ % 40 == 0) readSettings();
        boolean want = mc.level == null && on && volume > 0f;
        if (want) start(); else if (clip != null) stop();
    }
    private static void readSettings() {
        try {
            Path f = FabricLoader.getInstance().getGameDir().resolve("bonth-settings.json");
            if (!Files.exists(f)) return;
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == stamp) return;
            stamp = m;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            if (o.has("music")) on = o.get("music").getAsBoolean();
            if (o.has("musicVolume")) volume = Math.max(0f, Math.min(1f, o.get("musicVolume").getAsFloat()));
            applyVolume();
        } catch (Exception e) { System.err.println("[Bonth] bonth-settings.json: " + e); }
    }
    private static void start() {
        if (clip != null || starting || failed) return;
        starting = true;
        Thread t = new Thread(() -> {
            try (InputStream raw = Music26.class.getResourceAsStream("/assets/bonthclient/music/menu.wav")) {
                if (raw == null) throw new IllegalStateException("menu.wav no encontrado");
                AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
                Clip c = AudioSystem.getClip();
                c.open(in);
                clip = c;
                applyVolume();
                c.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Throwable e) { failed = true; System.err.println("[Bonth] Musica no disponible: " + e); }
            finally { starting = false; }
        }, "bonth-music");
        t.setDaemon(true);
        t.start();
    }
    private static void stop() {
        Clip c = clip; clip = null;
        if (c != null) { try { c.stop(); c.close(); } catch (Throwable ignored) { } }
    }
    private static void applyVolume() {
        Clip c = clip;
        if (c == null) return;
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20.0 * Math.log10(Math.max(0.0001, volume)));
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
            }
        } catch (Throwable ignored) { }
    }
}
