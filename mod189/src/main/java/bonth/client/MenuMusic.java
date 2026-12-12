package bonth.client;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MusicTicker;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;

/** Musica del menu y de la pantalla de carga (la misma de las otras versiones). Usa bonth-settings.json del launcher (musica y volumen). */
public final class MenuMusic {
    private static volatile Clip clip;
    private static volatile boolean starting, failed;
    private static int ticks;
    private static boolean on = true;
    private static float volume = 0.5f;
    private static long settingsAt;

    private MenuMusic() {}

    private static void settings() {
        try {
            File f = Files2.game("bonth-settings.json");
            if (!f.exists() || f.lastModified() == settingsAt) return;
            settingsAt = f.lastModified();
            JsonObject o = Config.json(f);
            if (o == null) return;
            if (o.has("music")) on = o.get("music").getAsBoolean();
            if (o.has("musicVolume")) volume = o.get("musicVolume").getAsFloat();
            applyVolume();
        } catch (Throwable ignored) {}
    }

    public static void start() {
        settings();
        if (clip != null || starting || failed || !on || volume <= 0f) return;
        starting = true;
        Thread t = new Thread(new Runnable() { public void run() {
            InputStream raw = null;
            try {
                raw = MenuMusic.class.getResourceAsStream("/assets/bonthclient/music/menu.wav");
                if (raw == null) throw new IllegalStateException("menu.wav no encontrado");
                AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
                Clip c = AudioSystem.getClip();
                c.open(in);
                clip = c;
                applyVolume();
                c.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Throwable e) { failed = true; System.err.println("[Bonth] Music unavailable: " + e); }
            finally { starting = false; try { if (raw != null) raw.close(); } catch (Exception ignored) {} }
        } }, "bonth-music");
        t.setDaemon(true);
        t.start();
    }

    public static void stop() {
        Clip c = clip;
        clip = null;
        if (c != null) { try { c.stop(); c.close(); } catch (Throwable ignored) {} }
    }

    static void applyVolume() {
        Clip c = clip;
        if (c == null) return;
        try {
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20.0 * Math.log10(Math.max(0.0001, volume)));
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
            }
        } catch (Throwable ignored) {}
    }

    /** Suena mientras no haya mundo cargado, y calla la musica de Minecraft en esos menus. */
    public static void tick(Minecraft mc) {
        if (++ticks % 40 == 0) settings();
        boolean want = mc.theWorld == null && on && volume > 0f;
        if (want) {
            start();
            if (ticks % 20 == 0 && clip != null) stopVanilla(mc);
        } else if (clip != null) stop();
    }

    private static void stopVanilla(Minecraft mc) {
        try {
            MusicTicker mt = null;
            for (java.lang.reflect.Field f : Minecraft.class.getDeclaredFields()) if (f.getType() == MusicTicker.class) { f.setAccessible(true); mt = (MusicTicker) f.get(mc); }
            if (mt == null) return;
            for (java.lang.reflect.Field f : MusicTicker.class.getDeclaredFields()) {
                if (f.getType() != ISound.class) continue;
                f.setAccessible(true);
                ISound s = (ISound) f.get(mt);
                if (s != null) mc.getSoundHandler().stopSound(s);
            }
        } catch (Throwable ignored) {}
    }
}
