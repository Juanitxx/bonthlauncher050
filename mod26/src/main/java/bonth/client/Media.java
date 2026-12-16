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
            title = str(o, "title"); artist = str(o, "artist");
            pos = o.has("pos") ? o.get("pos").getAsDouble() : 0; dur = o.has("dur") ? o.get("dur").getAsDouble() : 0;
            playing = o.has("playing") && o.get("playing").getAsBoolean();
            at = o.has("at") ? o.get("at").getAsLong() : System.currentTimeMillis();
            int a = o.has("art") ? o.get("art").getAsInt() : 0;
            if (a != art) { art = a; pngTime = -1; }
        } catch (Throwable t) { }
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
        int w = 200, h = 52, tx = showCover ? 54 : 8, tw = w - tx - 8;
        if (bg) Hud.panel(c, m, w, h, 8);
        if (showCover) {
            Draw.round(c, 4, 4, 44, 44, 6, 0xFF20232F);
            if (cover != null) Compat.tex(c, cover, 4, 4, 44, 44, 0f, 0f, 1, 1, 1, 1);
            else Draw.item(c, net.minecraft.world.item.Items.JUKEBOX, 14, 14, 1.5f);
        }
        int bw = buttons ? 46 : 0;
        Draw.textShadow(c, Draw.trim(t, tw - bw), tx, 7, Config.pick(m.num("color")));
        Draw.text(c, Draw.trim(a, tw - bw), tx, 18, Config.pick(m.num("acolor")));
        if (buttons) controls(c, w - 50, 6);
        int by = 32;
        Draw.round(c, tx, by, tw, 3, 1, 0x40FFFFFF);
        if (dur > 0) Draw.round(c, tx, by, Math.max(2, (int) (tw * now / dur)), 3, 1, Config.pick(m.num("barcolor")));
        String l = time(now), r = time(dur);
        Draw.text(c, l, tx, 39, 0xFFB8BCCB);
        Draw.text(c, r, tx + tw - Draw.width(r), 39, 0xFFB8BCCB);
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
