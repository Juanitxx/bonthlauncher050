package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import java.util.function.DoubleSupplier;

/**
 * Sonidos en bucle con el motor de sonido de Minecraft (assets/bonthclient/sounds.json).
 * En 26.3+ (SDL) el audio de Java (javax.sound) corre en hilos nativos que pueden tumbar el juego sin dejar rastro, asi que ahi se usa esto.
 */
final class McSound {
    private McSound() { }

    static final class Loop extends AbstractTickableSoundInstance {
        private final DoubleSupplier vol;
        Loop(String id, DoubleSupplier vol) {
            super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("bonthclient", id)), SoundSource.MASTER, RandomSource.create());
            this.vol = vol;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = clamp(vol.getAsDouble());
        }
        private static float clamp(double v) { return (float) Math.max(0.0001, Math.min(1.0, v)); }
        @Override public void tick() {
            double v = vol.getAsDouble();
            if (v < 0) { this.stop(); return; }
            this.volume = clamp(v);
        }
        void end() { this.stop(); }
    }

    /** vol: volumen 0..1 en cada tick; negativo = se detiene. Devuelve null si no se pudo. */
    static Loop play(String id, DoubleSupplier vol) {
        try { Loop l = new Loop(id, vol); Minecraft.getInstance().getSoundManager().play(l); return l; }
        catch (Throwable t) { System.err.println("[Bonth] sonido " + id + " no disponible: " + t); return null; }
    }

    static void stop(Loop l) {
        if (l == null) return;
        try { l.end(); Minecraft.getInstance().getSoundManager().stop(l); } catch (Throwable ignored) { }
    }
}
