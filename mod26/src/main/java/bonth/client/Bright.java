package bonth.client;

/** Estado del fullbright para los mixins (se lee muchisimas veces por frame: solo campos simples). */
public final class Bright {
    public static volatile boolean on, saving;
    /** Ultima vez que el fullbright entro como vision nocturna (si es reciente, el gamma no hace falta). */
    public static volatile long nvMs;
    public static boolean nightVision() { return System.currentTimeMillis() - nvMs < 1500; }
    private Bright() { }
}
