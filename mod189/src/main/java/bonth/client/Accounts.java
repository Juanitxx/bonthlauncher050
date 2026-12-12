package bonth.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Cuentas que el launcher deja en bonth-accounts.json para cambiar sin cerrar el juego. */
public final class Accounts {
    public static final class Acc { public final String name, uuid, token; Acc(String n, String u, String t) { name = n; uuid = u; token = t; } }
    public static final List<Acc> LIST = new ArrayList<Acc>();
    private Accounts() {}

    public static boolean linked() { return Files2.game("bonth-accounts.json").exists(); }

    public static void load() {
        List<Acc> fresh = new ArrayList<Acc>();
        try {
            File f = Files2.game("bonth-accounts.json");
            JsonObject o = f.exists() ? Config.json(f) : null;
            if (o != null && o.has("accounts")) for (JsonElement e : o.getAsJsonArray("accounts")) {
                JsonObject a = e.getAsJsonObject();
                fresh.add(new Acc(a.get("name").getAsString(), a.get("uuid").getAsString(), a.get("token").getAsString()));
            }
            LIST.clear(); LIST.addAll(fresh);
        } catch (Exception e) { System.err.println("[Bonth] Could not read accounts: " + e); }
    }

    public static String current() { Minecraft mc = Minecraft.getMinecraft(); return mc.getSession() == null ? "" : mc.getSession().getUsername(); }

    /** Cambia la sesion del juego (la que se usa para entrar a los servidores). */
    public static boolean switchTo(Acc a) {
        try {
            Session s = new Session(a.name, a.uuid.replace("-", ""), a.token, "mojang");
            Minecraft mc = Minecraft.getMinecraft();
            for (java.lang.reflect.Field f : Minecraft.class.getDeclaredFields()) {
                if (f.getType() != Session.class) continue;
                f.setAccessible(true);
                java.lang.reflect.Field mods = java.lang.reflect.Field.class.getDeclaredField("modifiers");
                mods.setAccessible(true);
                mods.setInt(f, f.getModifiers() & ~java.lang.reflect.Modifier.FINAL);
                f.set(mc, s);
                return true;
            }
        } catch (Throwable t) { System.err.println("[Bonth] Could not switch account: " + t); }
        return false;
    }
}
