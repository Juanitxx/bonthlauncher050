package bonth.client;

import net.minecraft.client.Minecraft;

/** Fullbright como Fullbright UB: el paquete "fullbright" del mod cambia el shader de la tabla de luz por uno que da todo
 *  blanco (sin partes oscuras de noche ni en cuevas). Se prende y apaga con el modulo; al cambiarlo se recargan los recursos.
 *  26.x no esta ofuscado: todo se busca por nombre (asi no se rompe si cambia algun detalle entre versiones). */
public final class FullbrightPack {
    private FullbrightPack() {}
    private static Boolean applied;

    public static void register() {
        try {
            Object mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("bonthclient").orElse(null);
            if (mod == null) return;
            Object id = net.minecraft.resources.Identifier.tryParse("bonthclient:fullbright");
            Class<?> helper = Class.forName("net.fabricmc.fabric.api.resource.ResourceManagerHelper");
            Class<?> type = Class.forName("net.fabricmc.fabric.api.resource.ResourcePackActivationType");
            Object normal = type.getField("NORMAL").get(null);
            for (java.lang.reflect.Method m : helper.getMethods()) {
                if (!m.getName().equals("registerBuiltinResourcePack")) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 3 && p[1].isInstance(mod)) { m.invoke(null, id, mod, normal); return; }
                if (p.length == 4 && p[1].isInstance(mod) && p[2] != String.class) { m.invoke(null, id, mod, net.minecraft.network.chat.Component.literal("Bonth Fullbright"), normal); return; }
            }
        } catch (Throwable t) { System.err.println("[Bonth] fullbright pack: " + t); }
    }

    /** Pone o quita el paquete segun el modulo (solo con el juego ya cargado). */
    public static void tick(Minecraft mc) {
        boolean on = Bright.on;
        if (applied != null && applied == on) return;
        if (R26.call(mc, "getOverlay") != null) return; // aun cargando
        applied = on;
        try {
            Object repo = R26.call(mc, "getResourcePackRepository");
            if (repo == null) return;
            Object ids = R26.call(repo, "getAvailableIds");
            String id = null;
            if (ids instanceof java.util.Collection<?> c) for (Object x : c) if (String.valueOf(x).contains("bonthclient") && String.valueOf(x).contains("fullbright")) id = String.valueOf(x);
            if (id == null) return;
            Object sel = R26.call(repo, "getSelectedIds");
            if (sel instanceof java.util.Collection<?> c && c.contains(id) == on) return;
            R26.call(repo, on ? "addPack" : "removePack", id);
            Object opts = R26.field(mc, "options");
            if (opts != null) R26.call(opts, "updateResourcePacks", repo); // guarda la lista y recarga los recursos
        } catch (Throwable t) { System.err.println("[Bonth] fullbright pack: " + t); }
    }
}
