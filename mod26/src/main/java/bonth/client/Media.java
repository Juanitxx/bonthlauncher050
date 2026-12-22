package bonth.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reproductor de musica: lo que suena en el PC (Spotify, navegador...). El launcher lo lee de Windows y lo deja en
 *  bonth-media.json (y la portada en bonth-media.png); los botones se mandan escribiendo bonth-media-cmd.txt. */
public final class Media {
    private Media() {}
    private static String title = "", artist = "";
    private static double pos, dur;
    private static boolean playing;
    private static long at, fileTime, pngTime = -1;
    private static int art = -1, tick;
    private static Identifier cover, oldCover;
    private static int coverN;

    private static Path dir() { return FabricLoader.getInstance().getGameDir(); }

    public static void tick(Minecraft mc) {
        while (Bonth.mediaPlayKey != null && Bonth.mediaPlayKey.consumeClick()) send("play");
        while (Bonth.mediaNextKey != null && Bonth.mediaNextKey.consumeClick()) send("next");
        while (Bonth.mediaPrevKey != null && Bonth.mediaPrevKey.consumeClick()) send("prev");
        if (!Module.MEDIA.on() || ++tick % 10 != 0) return;
        loadLyrics();
        // la portada a veces llega un poco despues que la cancion: si cambia el archivo (o aun no hay), se vuelve a cargar
        try {
            Path png = dir().resolve("bonth-media.png");
            long pm = Files.exists(png) ? Files.getLastModifiedTime(png).toMillis() : 0;
            if (pm != pngTime) { pngTime = pm; loadCover(mc); }
        } catch (Throwable ignored) { }
        try {
            Path f = dir().resolve("bonth-media.json");
            if (!Files.exists(f)) { title = ""; return; }
            long m = Files.getLastModifiedTime(f).toMillis();
            if (m == fileTime) return;
            fileTime = m;
            JsonObject o = JsonParser.parseString(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)).getAsJsonObject();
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
            Path f = dir().resolve("bonth-media-lyrics.json");
            long m = Files.exists(f) ? Files.getLastModifiedTime(f).toMillis() : 0;
            if (m == lyrTime) return;
            lyrTime = m;
            lines = null;
            if (m == 0) return;
            JsonObject o = JsonParser.parseString(new String(Files.readAllBytes(f), StandardCharsets.UTF_8)).getAsJsonObject();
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
            Path p = dir().resolve("bonth-media.png");
            if (oldCover != null) { try { mc.getTextureManager().release(oldCover); } catch (Throwable ignored) { } oldCover = null; }
            if (!Files.exists(p) || Files.size(p) == 0) { oldCover = cover; cover = null; return; }
            try (InputStream in = Files.newInputStream(p)) {
                NativeImage img = NativeImage.read(in);
                Identifier id = Identifier.tryParse("bonthclient:media/cover" + (++coverN));
                Compat.registerImage(id, img);
                oldCover = cover; cover = id;
            }
        } catch (Throwable t) { System.err.println("[Bonth] media cover: " + t); }
    }

    /** Boton o tecla: el launcher lo lee y se lo pasa a Windows (pausar, siguiente, anterior). */
    public static void send(String cmd) {
        try { Files.write(dir().resolve("bonth-media-cmd.txt"), (cmd + " " + System.currentTimeMillis()).getBytes(StandardCharsets.UTF_8)); } catch (Throwable ignored) { }
    }

    private static String time(double s) { int t = (int) Math.max(0, s); return String.format("%02d:%02d", t / 60, t % 60); }

    public static int[] draw(GuiGraphicsExtractor c, Module m, boolean editing, boolean bg) {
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
        if (bg) Hud.panel(c, m, w, h, 9);
        if (showCover) {
            Draw.round(c, 5, 5, 44, 44, 7, 0xFF1A1C26);
            if (cover != null) Compat.tex(c, cover, 5, 5, 44, 44, 0f, 0f, 1, 1, 1, 1);
            else Draw.item(c, net.minecraft.world.item.Items.JUKEBOX, 15, 15, 1.5f);
            // ecualizador animado en la esquina de la portada mientras suena
            Draw.round(c, 35, 37, 12, 10, 3, 0xB0000000);
            long ms = System.currentTimeMillis();
            for (int i = 0; i < 3; i++) {
                int bh = playing ? 2 + (int) Math.round(3 * (1 + Math.sin(ms / (150.0 + i * 47) + i * 1.7))) : 2;
                c.fill(37 + i * 3, 45 - bh, 39 + i * 3, 45, accent | 0xFF000000);
            }
        }
        int bw = buttons ? 48 : 0;
        Draw.textShadow(c, Draw.trim(t, tw - bw), tx, 8, Config.pick(m.num("color")));
        Draw.text(c, Draw.trim(a, tw - bw), tx, 19, Config.pick(m.num("acolor")));
        if (buttons) controls(c, w - 52, 8);
        int by = 33;
        Draw.round(c, tx, by, tw, 3, 1, 0x30FFFFFF);
        if (dur > 0) {
            int fw = Math.max(3, (int) (tw * now / dur));
            Draw.round(c, tx, by, fw, 3, 1, accent);
            Draw.round(c, tx + fw - 3, by - 1, 5, 5, 2, 0xFFFFFFFF);
        }
        String l = time(now), r = time(dur);
        Draw.text(c, l, tx, 40, 0xFF9AA0B4);
        Draw.text(c, r, tx + tw - Draw.width(r), 40, 0xFF9AA0B4);
        if (lyr) {
            c.fill(9, top - 1, w - 9, top, 0x18FFFFFF);
            String cur, next;
            if (!has || lines == null) { cur = Tr.t("Letra de la cancion"); next = "..."; }
            else { cur = li >= 0 ? (String) lines[li][1] : "..."; next = li + 1 < lines.length ? (String) lines[li + 1][1] : ""; }
            if (cur.isEmpty()) cur = "...";
            // la linea nueva entra con un pequeno fundido
            double since = has && lines != null && li >= 0 ? now - (Double) lines[li][0] : 9;
            int alpha = (int) (255 * Math.max(0.35, Math.min(1, since / 0.25)));
            int cw = Draw.width(Draw.trim(cur, w - 18));
            Draw.textShadow(c, Draw.trim(cur, w - 18), (w - cw) / 2, top + 5, (alpha << 24) | 0xFFFFFF);
            if (!next.isEmpty()) { String n2 = Draw.trim(next, w - 18); Draw.text(c, n2, (w - Draw.width(n2)) / 2, top + 16, 0x70FFFFFF); }
        }
        return new int[]{w, h};
    }

    /** Anterior, pausa/seguir y siguiente, dibujados con rectangulos (la letra de Minecraft no tiene esos simbolos). */
    private static void controls(GuiGraphicsExtractor c, int x, int y) {
        int col = 0xFFE6E8F0;
        c.fill(x, y + 2, x + 1, y + 9, col); tri(c, x + 7, y + 2, -1, col);
        Draw.round(c, x + 14, y - 1, 16, 14, 4, 0x40FFFFFF);
        if (playing) { c.fill(x + 19, y + 2, x + 21, y + 9, col); c.fill(x + 23, y + 2, x + 25, y + 9, col); }
        else tri(c, x + 19, y + 2, 1, col);
        tri(c, x + 36, y + 2, 1, col); c.fill(x + 42, y + 2, x + 43, y + 9, col);
    }
    /** Triangulo de 7 px de alto: dir 1 apunta a la derecha, -1 a la izquierda. */
    private static void tri(GuiGraphicsExtractor c, int x, int y, int dir, int col) {
        for (int i = 0; i < 7; i++) {
            int len = 4 - Math.abs(3 - i);
            if (dir > 0) c.fill(x, y + i, x + len + 1, y + i + 1, col);
            else c.fill(x - len, y + i, x + 1, y + i + 1, col);
        }
    }
}
