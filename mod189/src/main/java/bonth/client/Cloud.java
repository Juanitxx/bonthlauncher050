package bonth.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.player.EntityPlayer;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Habla con el servidor de Bonth para ver los cosmeticos, emotes y la B de los demas jugadores. */
public class Cloud {
    private static volatile boolean busy;
    private static int ticks, reload;

    public static void sendEmote(final String id) {
        if (Looks.url.isEmpty() || Looks.token.isEmpty()) return;
        final JsonObject o = new JsonObject();
        o.addProperty("id", id);
        Http.POOL.submit(new Runnable() { public void run() { try { Http.send("POST", Looks.url + "/emote", o.toString(), Looks.token); } catch (Exception ignored) {} } });
    }

    private static boolean valid(String n) { return n != null && n.matches("[A-Za-z0-9_]{3,16}"); }

    /** Cada ~2 segundos pregunta por los jugadores cercanos; cada ~10 s tambien por todos los del tab. */
    public static void tick(Minecraft mc) {
        if (++reload % 200 == 0) Looks.reloadIfChanged();
        if (Looks.url.isEmpty() || mc.theWorld == null || mc.thePlayer == null || busy || ++ticks % 40 != 0) return;
        final List<String> names = new ArrayList<String>();
        List<String> have = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        String self = mc.thePlayer.getName();
        if (ticks % 200 == 0 && mc.getNetHandler() != null) {
            for (NetworkPlayerInfo e : mc.getNetHandler().getPlayerInfoMap()) {
                String n = e.getGameProfile().getName();
                if (valid(n) && !n.equalsIgnoreCase(self) && names.size() < 200 && seen.add(n)) names.add(n);
            }
        }
        for (EntityPlayer p : mc.theWorld.playerEntities) {
            if (p == mc.thePlayer) continue;
            String n = p.getName();
            if (!valid(n) || names.size() >= 200) continue;
            if (seen.add(n)) names.add(n);
            Looks.Remote r = Looks.REMOTE.get(n.toLowerCase());
            if (r != null && r.look != null) have.add(n.toLowerCase() + ":" + r.version);
        }
        // Tu propio nombre tambien (cada ~10 s): asi el servidor dice si tienes Bonth+ aunque el launcher no lo haya pasado
        if (ticks % 200 == 0) { try { String me = mc.getSession().getUsername(); if (me != null && me.matches("[A-Za-z0-9_]{3,16}") && seen.add(me)) names.add(me); } catch (Throwable t) { } }
        if (names.isEmpty()) return;
        busy = true;
        final String url;
        try { url = Looks.url + "/players?names=" + URLEncoder.encode(join(names), "UTF-8") + "&have=" + URLEncoder.encode(join(have), "UTF-8"); }
        catch (Exception e) { busy = false; return; }
        Http.POOL.submit(new Runnable() { public void run() {
            try { Object[] r = Http.send("GET", url, null, null); if ((Integer) r[0] == 200) handle((String) r[1], names); }
            catch (Exception ignored) {}
            finally { busy = false; }
        } });
    }

    private static String join(List<String> l) { StringBuilder b = new StringBuilder(); for (String s : l) { if (b.length() > 0) b.append(','); b.append(s); } return b.toString(); }

    private static void handle(String body, List<String> asked) {
        try {
            JsonObject players = new JsonParser().parse(body).getAsJsonObject().getAsJsonObject("players");
            long now = System.currentTimeMillis();
            for (String n : asked) {
                String key = n.toLowerCase(Locale.ROOT);
                JsonElement pe = players.get(key);
                Looks.Remote r = Looks.REMOTE.get(key);
                if (r == null) { r = new Looks.Remote(); Looks.REMOTE.put(key, r); }
                if (pe == null || !pe.isJsonObject()) { r.emoteId = null; r.bonth = false; r.plus = 0; continue; }
                JsonObject p = pe.getAsJsonObject();
                r.bonth = true;
                r.plus = p.has("plus") ? p.get("plus").getAsInt() : 0;
                if (p.has("look") && p.get("look").isJsonObject()) { Look nl = Look.parse(p.getAsJsonObject("look")); nl.parts(); r.look = nl; r.version = p.get("v").getAsInt(); }
                JsonElement em = p.get("emote");
                if (em != null && em.isJsonObject()) { String eid = em.getAsJsonObject().get("id").getAsString(); int vi = eid.indexOf('~'); r.emoteVar = 0; if (vi > 0) { try { r.emoteVar = Integer.parseInt(eid.substring(vi + 1)); } catch (Exception ignored) {} eid = eid.substring(0, vi); } r.emoteId = eid; r.emoteStart = now - em.getAsJsonObject().get("age").getAsLong(); }
                else r.emoteId = null;
            }
        } catch (Exception e) { System.err.println("[Bonth] Invalid server response: " + e); }
    }
}
