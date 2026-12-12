package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;
import java.io.File;
import java.io.FilenameFilter;
import java.util.ArrayDeque;
import java.util.Deque;

/** Ayudante de capturas (como el de Lunar): tras F2 aparece un cuadro con Abrir, Copiar y Borrar. Tambien guarda el chat para copiarlo. */
public final class Capturas {
    public static final Deque<String> CHAT = new ArrayDeque<String>();
    private static File last;
    private static long shownAt, dirStamp = -1, checkAt;
    private static volatile String status = "";
    private Capturas() {}

    public static void addChat(String s) {
        if (s == null || s.trim().isEmpty()) return;
        synchronized (CHAT) { CHAT.addLast(s); while (CHAT.size() > 200) CHAT.removeFirst(); }
    }

    private static boolean visible() { return last != null && System.currentTimeMillis() - shownAt < (long) Module.SCREENSHOTS.num("secs") * 1000L; }

    private static String key(KeyBinding k) { return k == null || k.getKeyCode() <= 0 ? "-" : Keyboard.getKeyName(k.getKeyCode()); }

    public static void tick(Minecraft mc) {
        while (BonthMod.chatCopyKey.isPressed()) if (Module.CHATCOPY.on() && mc.thePlayer != null && mc.currentScreen == null) mc.displayGuiScreen(new ChatCopyScreen(null));
        boolean on = Module.SCREENSHOTS.on(), vis = on && visible();
        while (BonthMod.shotOpenKey.isPressed()) if (vis) open(last);
        while (BonthMod.shotCopyKey.isPressed()) if (vis) copy(last);
        while (BonthMod.shotDelKey.isPressed()) if (vis && last != null) {
            boolean ok = last.delete();
            status = ok ? "Captura borrada" : "No se pudo borrar la captura"; shownAt = System.currentTimeMillis();
            if (ok) last = null;
            vis = false;
        }
        if (!on) return;
        long now = System.currentTimeMillis();
        if (now - checkAt < 1000) return;
        checkAt = now;
        File dir = Files2.game("screenshots");
        long st = dir.lastModified();
        if (dirStamp < 0) { dirStamp = st; return; }
        if (st == dirStamp) return;
        dirStamp = st;
        File[] fs = dir.listFiles(new FilenameFilter() { public boolean accept(File d, String n) { return n.toLowerCase().endsWith(".png"); } });
        if (fs == null) return;
        File best = null;
        for (File f : fs) if (best == null || f.lastModified() > best.lastModified()) best = f;
        if (best != null && now - best.lastModified() < 6000 && !best.equals(last)) { last = best; shownAt = now; status = ""; }
    }

    private static void open(final File f) {
        new Thread(new Runnable() { public void run() {
            try { java.awt.Desktop.getDesktop().open(f); }
            catch (Throwable t) { try { new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", f.getAbsolutePath()).start(); } catch (Throwable ignored) { status = "No se pudo abrir la captura"; } }
        } }, "bonth-shot-open").start();
    }

    /** Copia la imagen con la herramienta del sistema; si no se puede, copia la ruta del archivo. */
    private static void copy(final File f) {
        new Thread(new Runnable() { public void run() {
            if (copyImageNative(f)) status = "Captura copiada";
            else { GuiScreen.setClipboardString(f.getAbsolutePath()); status = "Ruta de la captura copiada"; }
            shownAt = System.currentTimeMillis();
        } }, "bonth-shot-copy").start();
    }

    static boolean copyImageNative(File f) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase(), p = f.getAbsolutePath();
            ProcessBuilder pb;
            if (os.contains("win")) {
                String ps = "Add-Type -AssemblyName System.Windows.Forms; Add-Type -AssemblyName System.Drawing; "
                    + "$i = [System.Drawing.Image]::FromFile('" + p.replace("'", "''") + "'); [System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()";
                pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-WindowStyle", "Hidden", "-Command", ps);
            } else if (os.contains("mac")) {
                pb = new ProcessBuilder("osascript", "-e", "set the clipboard to (read (POSIX file \"" + p.replace("\"", "\\\"") + "\") as «class PNGf»)");
            } else {
                pb = new ProcessBuilder("sh", "-c", "xclip -selection clipboard -t image/png -i \"$0\" || wl-copy --type image/png < \"$0\"", p);
            }
            Process pr = pb.redirectErrorStream(true).start();
            Http.readAll(pr.getInputStream());
            return pr.waitFor(15, java.util.concurrent.TimeUnit.SECONDS) && pr.exitValue() == 0;
        } catch (Throwable t) { return false; }
    }

    public static void render(ScaledResolution sr) {
        if (!Module.SCREENSHOTS.on() || !visible() && System.currentTimeMillis() - shownAt > 3000) return;
        int W = sr.getScaledWidth(), H = sr.getScaledHeight();
        String title = Tr.t(!status.isEmpty() ? status : "Captura guardada");
        String keys = Tr.t("Abrir") + " [" + key(BonthMod.shotOpenKey) + "]   " + Tr.t("Copiar") + " [" + key(BonthMod.shotCopyKey) + "]   " + Tr.t("Borrar") + " [" + key(BonthMod.shotDelKey) + "]";
        int w = Math.max(Draw.width(title), Draw.width(keys)) + 24, h = 36, x = W - w - 8, y = H - h - 52;
        Draw.round(x, y, w, h, 6, 0xE0101016);
        Draw.fill(x, y + 6, x + 2, y + h - 6, Config.color());
        Draw.textShadow(title, x + 10, y + 6, -1);
        if (last != null && status.isEmpty() || "Captura copiada".equals(status) || "Ruta de la captura copiada".equals(status)) Draw.textShadow(keys, x + 10, y + 20, 0xFF8EC5FF);
    }
}
