package bonth.client;

/** Estado del fullbright para los mixins (se lee muchisimas veces por frame: solo campos simples). */
public final class Bright {
    public static volatile boolean on, saving;
    private Bright() { }
}
