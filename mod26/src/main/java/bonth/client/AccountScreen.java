package bonth.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Cuentas: cambiar al instante, quitar y agregar (el inicio de sesion se abre en Bonth Client). */
public class AccountScreen extends BScreen {
    private final Screen parent;
    private boolean waiting;
    private int ticks;

    public AccountScreen(Screen parent) { super("Cuentas"); this.parent = parent; Accounts.load(); }

    @Override
    public void tick() {
        if (++ticks % 20 == 0) {
            int before = Accounts.LIST.size();
            Accounts.load();
            if (waiting && Accounts.LIST.size() > before) { waiting = false; say("Cuenta agregada"); }
        }
    }

    @Override
    protected void bRender(GuiGraphicsExtractor c, int mx, int my, float delta) {
        hits.clear();
        Draw.background(c, width, height);
        c.fill(0, 0, width, height, 0x66000000);
        int w = 240, rows = Math.max(1, Accounts.LIST.size()), h = 70 + rows * 26 + 30, x = (width - w) / 2, y = Math.max(10, (height - h) / 2);
        Draw.round(c, x, y, w, h, 10, 0xE6121218);
        Draw.logo(c, x + 10, y + 8, 18);
        Draw.textShadow(c, "CUENTAS", x + 34, y + 13, Config.color());
        int ry = y + 34;
        if (Accounts.LIST.isEmpty()) {
            Draw.textShadow(c, Launcher.linked() ? "No hay cuentas guardadas." : "Abre el juego desde Bonth Client.", x + 12, ry + 6, 0xFFA0A0B0);
            ry += 26;
        }
        for (Accounts.Acc a : Accounts.LIST) {
            boolean active = a.name().equalsIgnoreCase(Accounts.current());
            boolean hover = Draw.in(mx, my, x + 8, ry, w - 40, 22);
            Draw.round(c, x + 8, ry, w - 40, 22, 6, active ? 0xFF2A2A3C : hover ? 0xFF222232 : 0xFF1A1A26);
            if (!Skins.head(c, a.name(), x + 12, ry + 3, 16)) {
                Draw.round(c, x + 12, ry + 3, 16, 16, 4, Config.color());
                Draw.textShadow(c, a.name().substring(0, 1).toUpperCase(), x + 17, ry + 7, -1);
            }
            Draw.textShadow(c, a.name() + (active ? "  (en uso)" : ""), x + 34, ry + 7, -1);
            if (!active) hits.add(new Hit(x + 8, ry, w - 40, 22, () -> { Accounts.switchTo(a); say("Cuenta: " + a.name()); }));
            button(c, mx, my, x + w - 28, ry, 20, 22, "x", 0xFF3A2228, () -> { Launcher.request("removeAccount", "uuid", a.uuid()); Accounts.LIST.remove(a); });
            ry += 26;
        }
        button(c, mx, my, x + 8, ry + 4, w - 16, 20, waiting ? "Esperando al launcher... (termina el login en su ventana)" : "+ Agregar cuenta de Microsoft", 0xFF2E4A8C, () -> {
            if (!Launcher.linked()) { say("Abre el juego desde Bonth Client para agregar cuentas."); return; }
            Launcher.request("addAccount", null, null); waiting = true; say("Se abrio el login en la ventana de Bonth Client");
        });
        button(c, mx, my, x + 8, ry + 28, w - 16, 18, "Volver", 0xFF2A2A38, this::close);
        drawMessage(c, width / 2, y + h + 6);
    }

    @Override public void close() { Bonth26.open(client, parent); }
}
