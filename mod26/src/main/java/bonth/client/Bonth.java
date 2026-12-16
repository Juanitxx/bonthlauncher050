package bonth.client;

import net.minecraft.client.KeyMapping;

/** Teclas y datos comunes de Bonth Client (igual que la clase Bonth de 1.21.11). El arranque del mod esta en Bonth26. */
public class Bonth {
    public static final String NAME = "Bonth Client";
    public static volatile boolean titleFailed, splashFailed;

    public static KeyMapping timeUpKey, timeDownKey, mediaPlayKey, mediaNextKey, mediaPrevKey, shotOpenKey, shotCopyKey, shotDelKey, chatCopyKey, menuKey, zoomKey, lookKey, stopwatchKey, emoteKey, wpMenuKey, wpAddKey, wpModKey;

    /** La tecla de cada opcion de tipo tecla de los mods (ver Module.Opt.key). */
    public static KeyMapping binding(String id) {
        return switch (id) {
            case "zoom" -> zoomKey;
            case "look" -> lookKey;
            case "stopwatch" -> stopwatchKey;
            case "wpmenu" -> wpMenuKey;
            case "wpadd" -> wpAddKey;
            case "wpmod" -> wpModKey;
            case "shotopen" -> shotOpenKey;
            case "shotcopy" -> shotCopyKey;
            case "shotdel" -> shotDelKey;
            case "chatcopy" -> chatCopyKey;
            case "mplay" -> mediaPlayKey;
            case "mnext" -> mediaNextKey;
            case "mprev" -> mediaPrevKey;
            case "tinc" -> timeUpKey;
            case "tdec" -> timeDownKey;
            default -> null;
        };
    }
}
