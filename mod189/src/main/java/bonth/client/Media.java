package bonth.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;

/** Reproductor de musica: lo que suena en el PC (Spotify, navegador...). El launcher lo lee de Windows y lo deja en
 *  bonth-media.json (y la portada en bonth-media.png); los botones se mandan escribiendo bonth-media-cmd.txt. */
public final class Media {
    private Media() {}
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static String title = "", artist = "";
    private static double pos, dur;
    private static boolean playing;
    private static long at, fileTime, pngTime = -1;
    private static int art = -1, tick;
    private static ResourceLocation cover;

    private static File dir() { return Minecraft.getMinecraft().mcDataDir; }

    public static void tick(Minecraft mc) {
        while (BonthMod.mediaPlayKey != null && BonthMod.mediaPlayKey.isPressed()) send("play");
        while (BonthMod.mediaNextKey != null && BonthMod.mediaNextKey.isPressed()) send("next");
        while (BonthMod.mediaPrevKey != null && BonthMod.mediaPrevKey.isPressed()) send("prev");
        if (!Module.MEDIA.on() || ++tick % 10 != 0) return;
        loadLyrics();
        // la portada a veces llega un poco despues que la cancion: si cambia el archivo (o aun no hay), se vuelve a cargar
        try {
            File png = new File(dir(), "bonth-media.png");
            long pm = png.exists() ? png.lastModified() : 0;
            if (pm != pngTime) { pngTime = pm; loadCover(mc); }
        } catch (Throwable ignored) { }
        try {
            File f = new File(dir(), "bonth-media.json");
            if (!f.exists()) { title = ""; return; }
            long m = f.lastModified();
            if (m == fileTime) return;
            fileTime = m;
            JsonObject o = new JsonParser().parse(new String(Files.readAllBytes(f.toPath()), UTF8)).getAsJsonObject();
            String ot = title + "|" + artist;
            title = str(o, "title"); artist = str(o, "artist");
            if (!ot.equals(title + "|" + artist)) { lyrTime = -1; lines = null; }
            pos = o.has("pos") ? o.get("pos").getAsDouble() : 0; dur = o.has("dur") ? o.get("dur").getAsDouble() : 0;
            playing = o.has("playing") && o.get("playing").getAsBoolean();
            at = o.has("at") ? o.get("at").getAsLong() : System.currentTimeMillis();
            int a = o.has("art") ? o.get("art").getAsInt() : 0;
            if (a != art) { art = a; pngTime = -1; }
        } catch (Throwable t) { }
    }

    // Letra sincronizada (la busca el launcher en LRCLIB y la deja en bonth-media-lyrics.json): [segundo, linea]
    private static Object[][] lines;
    private static long lyrTime = -1;
    private static void loadLyrics() {
        try {
            File f = new File(dir(), "bonth-media-lyrics.json");
            long m = f.exists() ? f.lastModified() : 0;
            if (m == lyrTime) return;
            lyrTime = m;
            lines = null;
            if (m == 0) return;
            JsonObject o = new JsonParser().parse(new String(Files.readAllBytes(f.toPath()), UTF8)).getAsJsonObject();
            lines = parseLyrics(o);
        } catch (Throwable t) { lines = null; }
    }
    private static Object[][] parseLyrics(JsonObject o) {
        if (!o.has("key") || !o.get("key").getAsString().equals(title + "|" + artist) || !o.has("lines")) return null;
        com.google.gson.JsonArray a = o.getAsJsonArray("lines");
        Object[][] r = new Object[a.size()][];
        for (int i = 0; i < a.size(); i++) { com.google.gson.JsonArray e = a.get(i).getAsJsonArray(); r[i] = new Object[]{e.get(0).getAsDouble(), e.get(1).getAsString()}; }
        return r.length == 0 ? null : r;
    }
    /** La linea que toca ahora (-1 si aun no empieza la letra). */
    private static int lyricAt(double now) {
        if (lines == null) return -1;
        int k = -1;
        for (int i = 0; i < lines.length; i++) { if ((Double) lines[i][0] <= now + 0.25) k = i; else break; }
        return k;
    }
    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

    private static void loadCover(Minecraft mc) {
        try {
            if (cover != null) { mc.getTextureManager().deleteTexture(cover); cover = null; }
            File p = new File(dir(), "bonth-media.png");
            if (!p.exists() || p.length() == 0) return;
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(p);
            if (img != null) cover = mc.getTextureManager().getDynamicTextureLocation("bonth_media", new DynamicTexture(img));
        } catch (Throwable t) { System.err.println("[Bonth] media cover: " + t); }
    }

    public static void send(String cmd) {
        try { Files.write(new File(dir(), "bonth-media-cmd.txt").toPath(), (cmd + " " + System.currentTimeMillis()).getBytes(UTF8)); } catch (Throwable ignored) { }
    }

    private static String time(double s) { int t = (int) Math.max(0, s); return String.format("%02d:%02d", t / 60, t % 60); }

    public static int[] draw(Module m, boolean editing, boolean bg) {
        boolean has = !title.isEmpty();
        if (!has && !editing) return new int[]{0, 0};
        String t = has ? title : Tr.t("Nada sonando");
        String a = has ? artist : "Spotify";
        double now = pos + (playing ? (System.currentTimeMillis() - at) / 1000.0 : 0);
        if (dur > 0) now = Math.min(now, dur);
        boolean showCover = m.flag("cover"), buttons = m.flag("buttons");
        int li = lyricAt(now);
        boolean lyr = m.flag("lyrics") && ((has && lines != null && lines.length > 0) || (editing && !has));
        int w = 210, top = 54, h = top + (lyr ? 28 : 0), tx = showCover ? 56 : 9, tw = w - tx - 9;
        int accent = Config.pick(m.num("barcolor"));
        if (bg) Hud.panel(m, w, h, 9);
        if (showCover) {
            Draw.round(5, 5, 44, 44, 7, 0xFF1A1C26);
            if (cover != null) Draw.image(cover, 5, 5, 44, 44);
            else Draw.item(new ItemStack(Blocks.jukebox), 15, 15, 1.5f);
            // ecualizador animado en la esquina de la portada mientras suena
            Draw.round(35, 37, 12, 10, 3, 0xB0000000);
            long ms = System.currentTimeMillis();
            for (int i = 0; i < 3; i++) {
                int bh = playing ? 2 + (int) Math.round(3 * (1 + Math.sin(ms / (150.0 + i * 47) + i * 1.7))) : 2;
                Draw.fill(37 + i * 3, 45 - bh, 39 + i * 3, 45, accent | 0xFF000000);
            }
        }
        int bw = buttons ? 48 : 0;
        Draw.textShadow(Draw.trim(t, tw - bw), tx, 8, Config.pick(m.num("color")));
        Draw.text(Draw.trim(a, tw - bw), tx, 19, Config.pick(m.num("acolor")));
        if (buttons) controls(w - 52, 8);
        int by = 33;
        Draw.round(tx, by, tw, 3, 1, 0x30FFFFFF);
        if (dur > 0) {
            int fw = Math.max(3, (int) (tw * now / dur));
            Draw.round(tx, by, fw, 3, 1, accent);
            Draw.round(tx + fw - 3, by - 1, 5, 5, 2, 0xFFFFFFFF);
        }
        String l = time(now), r = time(dur);
        Draw.text(l, tx, 40, 0xFF9AA0B4);
        Draw.text(r, tx + tw - Draw.width(r), 40, 0xFF9AA0B4);
        if (lyr) {
            Draw.fill(9, top - 1, w - 9, top, 0x18FFFFFF);
            String cur, next;
            if (!has || lines == null) { cur = Tr.t("Letra de la cancion"); next = "..."; }
            else { cur = li >= 0 ? (String) lines[li][1] : "..."; next = li + 1 < lines.length ? (String) lines[li + 1][1] : ""; }
            if (cur.isEmpty()) cur = "...";
            // la linea nueva entra con un pequeno fundido
            double since = has && lines != null && li >= 0 ? now - (Double) lines[li][0] : 9;
            int alpha = (int) (255 * Math.max(0.35, Math.min(1, since / 0.25)));
            int cw = Draw.width(Draw.trim(cur, w - 18));
            Draw.textShadow(Draw.trim(cur, w - 18), (w - cw) / 2, top + 5, (alpha << 24) | 0xFFFFFF);
            if (!next.isEmpty()) { String n2 = Draw.trim(next, w - 18); Draw.text(n2, (w - Draw.width(n2)) / 2, top + 16, 0x70FFFFFF); }
        }
        return new int[]{w, h};
    }

    private static void controls(int x, int y) {
        int col = 0xFFE6E8F0;
        Draw.fill(x, y + 2, x + 1, y + 9, col); tri(x + 7, y + 2, -1, col);
        Draw.round(x + 14, y - 1, 16, 14, 4, 0x40FFFFFF);
        if (playing) { Draw.fill(x + 19, y + 2, x + 21, y + 9, col); Draw.fill(x + 23, y + 2, x + 25, y + 9, col); }
        else tri(x + 19, y + 2, 1, col);
        tri(x + 36, y + 2, 1, col); Draw.fill(x + 42, y + 2, x + 43, y + 9, col);
    }
    private static void tri(int x, int y, int dir, int col) {
        for (int i = 0; i < 7; i++) {
            int len = 4 - Math.abs(3 - i);
            if (dir > 0) Draw.fill(x, y + i, x + len + 1, y + i + 1, col);
            else Draw.fill(x - len, y + i, x + 1, y + i + 1, col);
        }
    }
}
