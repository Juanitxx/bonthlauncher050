package bonth.client;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Audio de los emotes (67, Scubbaaa...): se repite en bucle mientras dura el emote y lo oyen los jugadores cercanos (mas bajo cuanto mas lejos).
 * Archivos: assets/bonthclient/emotesfx/<id del emote>.wav. Se puede apagar en Config (emoteSound) o con el volumen en 0.
 */
public class EmoteSound {
    private static final class Voice { Clip clip; String id; long start; }
    private static final Map<UUID, Voice> VOICES = new HashMap<>();
    private static final Set<String> MISSING = new HashSet<>();
    private static final Set<String> LOADING = new HashSet<>();
    private static final Map<String, byte[]> CACHE = new HashMap<>();
    private static final double RANGE = 25; // mas lejos de 25 bloques no se oye

    /** Pide que el jugador suene con ese emote a esa distancia (se llama cada tick mientras dure el emote). */
    // 26.3+ (SDL): con el motor de sonido de Minecraft
    private static final class McVoice { McSound.Loop loop; String id; long start; volatile double dist; volatile boolean on = true; }
    private static final Map<UUID, McVoice> MC = new HashMap<>();
    private static final Set<String> MC_IDS = Set.of("jamal", "scooba", "saxophone"); // los que estan en sounds.json (el 67 va sin sonido)

    /** Emotes que no llevan sonido aunque su archivo este en el mod (el 67). */
    private static final java.util.Set<String> SILENT = new java.util.HashSet<String>(java.util.Arrays.asList("sesenta-siete"));

    public static void play(UUID who, String emoteId, long start, double dist) { play(who, emoteId, start, dist, 0, 0); }

    /** Con intro (Saxophone): el archivo trae la intro en silencio y despues el bucle; se repite solo el bucle y empieza
     *  en el punto que toca segun cuanto lleva el emote (asi suena igual para todos, aunque llegues tarde). */
    public static void play(UUID who, String emoteId, long start, double dist, double intro, double dur) {
        if (R26.sdl()) { playMc(who, emoteId, start, dist, intro); return; }
        Voice v = VOICES.get(who);
        if (v != null && (!v.id.equals(emoteId) || v.start != start)) { close(v); VOICES.remove(who); v = null; }
        // otro emote sin audio, o ya esta muy lejos: el audio anterior ya se corto y no suena nada
        if (MISSING.contains(emoteId) || SILENT.contains(emoteId) || dist > RANGE) { if (v != null) { close(v); VOICES.remove(who); } return; }
        if (v == null) {
            byte[] data = CACHE.get(emoteId);
            if (data == null) { load(emoteId); return; }
            try {
                AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(new java.io.ByteArrayInputStream(data)));
                Clip c = AudioSystem.getClip();
                c.open(in);
                v = new Voice(); v.clip = c; v.id = emoteId; v.start = start;
                VOICES.put(who, v);
                startAt(c, start, intro, dur);
            } catch (Throwable e) { MISSING.add(emoteId); return; }
        }
        setGain(v.clip, dist);
    }

    private static void playMc(UUID who, String emoteId, long start, double dist, double intro) {
        McVoice v = MC.get(who);
        if (v != null && (!v.id.equals(emoteId) || v.start != start || dist > RANGE)) { v.on = false; McSound.stop(v.loop); MC.remove(who); v = null; }
        if (!MC_IDS.contains(emoteId) || dist > RANGE) return; // otro emote sin audio o muy lejos: el anterior ya se corto
        if (v == null && intro > 0 && (System.currentTimeMillis() - start) / 1000.0 < intro) return; // con intro (Saxophone): la musica (solo el bucle) empieza al terminar la intro
        if (v == null) {
            McVoice nv = new McVoice(); nv.id = emoteId; nv.start = start; nv.dist = dist;
            nv.loop = McSound.play("emote." + emoteId, () -> { if (!nv.on) return -1; double k = Math.max(0, 1 - nv.dist / RANGE); return Config.data.emoteVolume * k * k; });
            if (nv.loop == null) return;
            MC.put(who, nv);
            v = nv;
        }
        v.dist = dist;
    }

    private static void setGain(Clip c, double dist) {
        try {
            double k = Math.max(0, 1 - dist / RANGE);
            double vol = Config.data.emoteVolume * k * k;
            FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
            float db = vol <= 0.0005 ? g.getMinimum() : (float) Math.max(g.getMinimum(), Math.min(g.getMaximum(), 20 * Math.log10(vol)));
            g.setValue(db);
        } catch (Throwable ignored) {}
    }

    private static void startAt(Clip c, long start, double intro, double dur) {
        if (intro > 0 && dur > intro + 0.05) {
            try {
                float rate = c.getFormat().getFrameRate(); int len = c.getFrameLength();
                int f0 = Math.max(0, Math.min(len - 2, (int) (intro * rate)));
                c.setLoopPoints(f0, -1);
                double t = Math.max(0, (System.currentTimeMillis() - start) / 1000.0);
                double pos = t < intro ? t : intro + (t - intro) % (dur - intro);
                c.setFramePosition(Math.max(0, Math.min(len - 1, (int) (pos * rate))));
            } catch (Throwable ignored) { }
        }
        c.loop(Clip.LOOP_CONTINUOUSLY);
    }

    private static void load(String id) {
        if (!LOADING.add(id)) return;
        Thread t = new Thread(() -> {
            try (InputStream raw = EmoteSound.class.getResourceAsStream("/assets/bonthclient/emotesfx/" + id + ".wav")) {
                if (raw == null) { MISSING.add(id); return; }
                CACHE.put(id, raw.readAllBytes());
            } catch (Throwable e) { MISSING.add(id); }
            finally { LOADING.remove(id); }
        }, "bonth-emotesfx");
        t.setDaemon(true);
        t.start();
    }

    /** Silencia a quien ya no esta haciendo el emote. */
    public static void retain(Set<UUID> keep) {
        Iterator<Map.Entry<UUID, McVoice>> im = MC.entrySet().iterator();
        while (im.hasNext()) { Map.Entry<UUID, McVoice> e = im.next(); if (!keep.contains(e.getKey())) { e.getValue().on = false; McSound.stop(e.getValue().loop); im.remove(); } }
        Iterator<Map.Entry<UUID, Voice>> it = VOICES.entrySet().iterator();
        while (it.hasNext()) { Map.Entry<UUID, Voice> e = it.next(); if (!keep.contains(e.getKey())) { close(e.getValue()); it.remove(); } }
    }

    public static void stopAll() { retain(java.util.Collections.emptySet()); }

    private static void close(Voice v) { try { v.clip.stop(); v.clip.close(); } catch (Throwable ignored) {} }
}
