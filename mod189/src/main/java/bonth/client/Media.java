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
        int w = 200, h = 52, tx = showCover ? 54 : 8, tw = w - tx - 8;
        if (bg) Hud.panel(m, w, h, 8);
        if (showCover) {
            Draw.round(4, 4, 44, 44, 6, 0xFF20232F);
            if (cover != null) Draw.image(cover, 4, 4, 44, 44);
            else Draw.item(new ItemStack(Blocks.jukebox), 14, 14, 1.5f);
        }
        int bw = buttons ? 46 : 0;
        Draw.textShadow(Draw.trim(t, tw - bw), tx, 7, Config.pick(m.num("color")));
        Draw.text(Draw.trim(a, tw - bw), tx, 18, Config.pick(m.num("acolor")));
        if (buttons) controls(w - 50, 6);
        int by = 32;
        Draw.round(tx, by, tw, 3, 1, 0x40FFFFFF);
        if (dur > 0) Draw.round(tx, by, Math.max(2, (int) (tw * now / dur)), 3, 1, Config.pick(m.num("barcolor")));
        String l = time(now), r = time(dur);
        Draw.text(l, tx, 39, 0xFFB8BCCB);
        Draw.text(r, tx + tw - Draw.width(r), 39, 0xFFB8BCCB);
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
