package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Ayudante de capturas (como el de Lunar): al sacar una captura con F2 aparece un cuadro con Abrir, Copiar y Borrar.
 * Detecta el archivo nuevo en la carpeta screenshots, asi funciona igual en todas las versiones.
 * Tambien guarda los ultimos mensajes del chat para la pantalla de copiar chat.
 */
public class Capturas {
    public static final Deque<String> CHAT = new ArrayDeque<>();
    public static void addChat(String s) {
        if (s == null || s.isBlank()) return;
        synchronized (CHAT) { CHAT.addLast(s); while (CHAT.size() > 200) CHAT.removeFirst(); }
    }

    private static File last;
    private static long shownAt, dirStamp = -1, checkAt;
    private static volatile String status = "";

    private static boolean visible() {
        return last != null && System.currentTimeMillis() - shownAt < (long) Module.SCREENSHOTS.num("secs") * 1000L;
    }

    public static void tick(MinecraftClient mc) {
        KeyBinding ko = Bonth.binding("shotopen"), kc = Bonth.binding("shotcopy"), kd = Bonth.binding("shotdel"), kt = Bonth.binding("chatcopy");
        if (kt != null) while (kt.wasPressed()) if (Module.CHATCOPY.on() && mc.player != null) mc.setScreen(new ChatCopyScreen(mc.currentScreen));
        boolean on = Module.SCREENSHOTS.on();
        boolean vis = on && visible();
        if (ko != null) while (ko.wasPressed()) if (vis) open(last);
        if (kc != null) while (kc.wasPressed()) if (vis) copy(mc, last);
        if (kd != null) while (kd.wasPressed()) if (vis) {
            boolean ok = last.delete();
            status = ok ? "Captura borrada" : "No se pudo borrar la captura"; shownAt = System.currentTimeMillis();
            if (ok) last = null;
            vis = false;
        }
        if (!on) return;
        long now = System.currentTimeMillis();
        if (now - checkAt < 1000) return;
        checkAt = now;
        File dir = FabricLoader.getInstance().getGameDir().resolve("screenshots").toFile();
        long st = dir.lastModified();
        if (dirStamp < 0) { dirStamp = st; return; }
        if (st == dirStamp) return;
        dirStamp = st;
        File[] fs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        if (fs == null) return;
        File best = null;
        for (File f : fs) if (best == null || f.lastModified() > best.lastModified()) best = f;
        if (best != null && now - best.lastModified() < 6000 && !best.equals(last)) { last = best; shownAt = now; status = ""; }
    }

    private static void open(File f) {
        new Thread(() -> {
            try { java.awt.Desktop.getDesktop().open(f); }
            catch (Throwable t) {
                try { new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", f.getAbsolutePath()).start(); } catch (Throwable ignored) { status = "No se pudo abrir la captura"; }
            }
        }, "bonth-shot-open").start();
    }

    private static class ImgSel implements java.awt.datatransfer.Transferable {
        private final java.awt.Image img;
        ImgSel(java.awt.Image i) { img = i; }
        public java.awt.datatransfer.DataFlavor[] getTransferDataFlavors() { return new java.awt.datatransfer.DataFlavor[]{java.awt.datatransfer.DataFlavor.imageFlavor}; }
        public boolean isDataFlavorSupported(java.awt.datatransfer.DataFlavor f) { return java.awt.datatransfer.DataFlavor.imageFlavor.equals(f); }
        public Object getTransferData(java.awt.datatransfer.DataFlavor f) throws java.awt.datatransfer.UnsupportedFlavorException {
            if (!isDataFlavorSupported(f)) throw new java.awt.datatransfer.UnsupportedFlavorException(f);
            return img;
        }
    }

    /** Copia la imagen al portapapeles (Windows); si no se puede, copia la ruta del archivo. */
    private static void copy(MinecraftClient mc, File f) {
        new Thread(() -> {
            try {
                if (copyImageNative(f)) { status = "Captura copiada"; shownAt = System.currentTimeMillis(); return; }
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(f);
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImgSel(img), null);
                status = "Captura copiada";
            } catch (Throwable t) {
                mc.execute(() -> mc.keyboard.setClipboard(f.getAbsolutePath()));
                status = "Ruta de la captura copiada";
            }
            shownAt = System.currentTimeMillis();
        }, "bonth-shot-copy").start();
    }

    public static void render(DrawContext c) {
        if (!Module.SCREENSHOTS.on() || !visible() && System.currentTimeMillis() - shownAt > 3000) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int W = c.getScaledWindowWidth(), H = c.getScaledWindowHeight();
        String title = !status.isEmpty() ? status : "Captura guardada";
        KeyBinding ko = Bonth.binding("shotopen"), kc = Bonth.binding("shotcopy"), kd = Bonth.binding("shotdel");
        String keys = Tr.t("Abrir") + " [" + ko.getBoundKeyLocalizedText().getString() + "]   " + Tr.t("Copiar") + " [" + kc.getBoundKeyLocalizedText().getString() + "]   " + Tr.t("Borrar") + " [" + kd.getBoundKeyLocalizedText().getString() + "]";
        int w = Math.max(Draw.width(title), Draw.width(keys)) + 24, h = 36, x = W - w - 8, y = H - h - 52;
        Draw.round(c, x, y, w, h, 6, 0xE0101016);
        c.fill(x, y + 6, x + 2, y + h - 6, Config.color());
        Draw.textShadow(c, title, x + 10, y + 6, -1);
        if (last != null && status.isEmpty() || "Captura copiada".equals(status) || "Ruta de la captura copiada".equals(status)) Draw.textShadow(c, keys, x + 10, y + 20, 0xFF8EC5FF);
    }

    /** Copia la imagen (no la ruta) con la herramienta del sistema: Minecraft corre sin AWT, asi que el portapapeles de Java no sirve. */
    static boolean copyImageNative(File f) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            String p = f.getAbsolutePath();
            ProcessBuilder pb;
            if (os.contains("win")) {
                String ps = "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; "
                    + "$i = [System.Drawing.Image]::FromFile('" + p.replace("'", "''") + "'); [System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()";
                pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-WindowStyle", "Hidden", "-Command", ps);
            } else if (os.contains("mac")) {
                pb = new ProcessBuilder("osascript", "-e", "set the clipboard to (read (POSIX file \"" + p.replace("\"", "\\\"") + "\") as \u00abclass PNGf\u00bb)");
            } else {
                pb = new ProcessBuilder("sh", "-c", "xclip -selection clipboard -t image/png -i \"$0\" || wl-copy --type image/png < \"$0\"", p);
            }
            Process pr = pb.redirectErrorStream(true).start();
            pr.getInputStream().readAllBytes();
            return pr.waitFor(15, java.util.concurrent.TimeUnit.SECONDS) && pr.exitValue() == 0;
        } catch (Throwable t) { return false; }
    }
}
