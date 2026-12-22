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
    public static void play(UUID who, String emoteId, long start, double dist) {
        Voice v = VOICES.get(who);
        if (v != null && (!v.id.equals(emoteId) || v.start != start)) { close(v); VOICES.remove(who); v = null; }
        // otro emote sin audio, o ya esta muy lejos: el audio anterior ya se corto y no suena nada
        if (MISSING.contains(emoteId) || dist > RANGE) { if (v != null) { close(v); VOICES.remove(who); } return; }
        if (v == null) {
            byte[] data = CACHE.get(emoteId);
            if (data == null) { load(emoteId); return; }
            try {
                AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(new java.io.ByteArrayInputStream(data)));
                Clip c = AudioSystem.getClip();
                c.open(in);
                v = new Voice(); v.clip = c; v.id = emoteId; v.start = start;
                VOICES.put(who, v);
                c.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Throwable e) { MISSING.add(emoteId); return; }
        }
        setGain(v.clip, dist);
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
        Iterator<Map.Entry<UUID, Voice>> it = VOICES.entrySet().iterator();
        while (it.hasNext()) { Map.Entry<UUID, Voice> e = it.next(); if (!keep.contains(e.getKey())) { close(e.getValue()); it.remove(); } }
    }

    public static void stopAll() { retain(java.util.Collections.emptySet()); }

    private static void close(Voice v) { try { v.clip.stop(); v.clip.close(); } catch (Throwable ignored) {} }
}
