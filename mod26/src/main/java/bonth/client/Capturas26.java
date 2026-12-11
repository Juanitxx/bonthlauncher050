package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.File;

/** Ayudante de capturas (como el de Lunar): tras una captura con F2 muestra Abrir / Copiar / Borrar. Detecta el archivo nuevo en screenshots/, asi no depende de la version. */
public class Capturas26 {
    static KeyMapping kOpen, kCopy, kDel;
    private static File last;
    private static long shownAt, dirStamp = -1, checkAt;
    private static volatile String status = "";

    private static boolean visible() { return last != null && System.currentTimeMillis() - shownAt < 8000L; }

    static void tick(Minecraft mc) {
        boolean on = Bonth26.on("screenshots");
        boolean vis = on && visible();
        if (kOpen != null) while (kOpen.consumeClick()) if (vis) open(last);
        if (kCopy != null) while (kCopy.consumeClick()) if (vis) copy(mc, last);
        if (kDel != null) while (kDel.consumeClick()) if (vis) {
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
            catch (Throwable t) { try { new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", f.getAbsolutePath()).start(); } catch (Throwable ignored) { status = "No se pudo abrir la captura"; } }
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

    private static void copy(Minecraft mc, File f) {
        new Thread(() -> {
            try {
                if (copyImageNative(f)) { status = "Captura copiada"; shownAt = System.currentTimeMillis(); return; }
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(f);
                java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImgSel(img), null);
                status = "Captura copiada";
            } catch (Throwable t) {
                mc.execute(() -> R26.clipboard(mc, f.getAbsolutePath()));
                status = "Ruta de la captura copiada";
            }
            shownAt = System.currentTimeMillis();
        }, "bonth-shot-copy").start();
    }

    static void render(GuiGraphicsExtractor g, Minecraft mc) {
        if (!Bonth26.on("screenshots") || (!visible() && System.currentTimeMillis() - shownAt > 3000)) return;
        int W = mc.getWindow().getGuiScaledWidth(), H = mc.getWindow().getGuiScaledHeight();
        String title = Tr26.t(status.isEmpty() ? "Captura guardada" : status);
        String keys = Tr26.t("Abrir") + " [" + R26.keyName(kOpen, "F6") + "]   " + Tr26.t("Copiar") + " [" + R26.keyName(kCopy, "F7") + "]   " + Tr26.t("Borrar") + " [" + R26.keyName(kDel, "F8") + "]";
        int w = Math.max(mc.font.width(title), mc.font.width(keys)) + 24, h = 36, x = W - w - 8, y = H - h - 52;
        g.fill(x, y, x + w, y + h, 0xE0101016);
        g.fill(x, y + 6, x + 2, y + h - 6, 0xFFD42A2A);
        g.text(mc.font, title, x + 10, y + 6, 0xFFFFFFFF);
        if (last != null && (status.isEmpty() || status.startsWith("Captura copiada") || status.startsWith("Ruta"))) g.text(mc.font, keys, x + 10, y + 20, 0xFF8EC5FF);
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
