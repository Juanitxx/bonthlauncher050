package bonth.client;

import net.minecraft.client.Minecraft;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.InputStream;

/** Musica del menu y de la pantalla de carga (javax.sound, independiente del sistema de sonido de Minecraft). */
public class MenuMusic {
    private static volatile Clip clip;
    private static volatile boolean starting, failed;
    private static int ticks;

    private static volatile McSound.Loop mc;
    public static boolean playing() { return clip != null || mc != null; }

    public static void start() {
        if (clip != null || starting || failed || !Config.data.music || Config.data.musicVolume <= 0f) return;
        // 26.3+ (SDL): el audio de Java (DirectSound) arrancando a la vez que SDL carga el juego puede tumbarlo de forma nativa; ahi la musica empieza al terminar la carga.
        if (R26.sdl() && BonthSplash.loading(net.minecraft.client.Minecraft.getInstance())) return;
        if (R26.sdl()) { // 26.3+: con el motor de sonido de Minecraft (javax.sound puede tumbar el juego con SDL)
            if (mc == null) mc = McSound.play("music.menu", () -> Minecraft.getInstance().level == null && Config.data.music ? Config.data.musicVolume : -1);
            if (mc == null) failed = true;
            return;
        }
        starting = true;
        Thread t = new Thread(() -> {
            try (InputStream raw = MenuMusic.class.getResourceAsStream("/assets/bonthclient/music/menu.wav")) {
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

    public static void stop() {
        McSound.Loop m = mc; mc = null; McSound.stop(m);
        Clip c = clip;
        clip = null;
        if (c != null) { try { c.stop(); c.close(); } catch (Throwable ignored) {} }
    }

    public static void applyVolume() {
        Clip c = clip;
        if (c == null) return;
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20.0 * Math.log10(Math.max(0.0001, Config.data.musicVolume)));
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
            }
        } catch (Throwable ignored) {}
    }

    /** Suena mientras no haya mundo cargado. Tambien silencia la musica de Minecraft en esos menus. */
    public static void tick(Minecraft mc) {
        boolean want = mc.level == null && Config.data.music && Config.data.musicVolume > 0f;
        if (want) {
            start();
            ticks++;
        } else if (clip != null || mc != null) stop();
    }
}
