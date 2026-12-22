package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiResourcePackAvailable;
import net.minecraft.client.gui.GuiResourcePackList;
import net.minecraft.client.gui.GuiResourcePackSelected;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenResourcePacks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.ResourcePackListEntry;
import java.lang.reflect.Field;
import java.util.List;

/** Resource packs como en Lunar: sin la tierra de fondo, se ve el juego (o el fondo de Bonth en el menu) y cada lista
 *  va en un panel oscuro y transparente. Es la pantalla de Minecraft; solo cambia como se dibuja el fondo. */
public class PacksScreen extends GuiScreenResourcePacks {
    public PacksScreen(GuiScreen parent) { super(parent); }

    /** La pantalla de Minecraft que se abrio: se cambia por esta con el mismo menu de vuelta. */
    public static GuiScreen wrap(GuiScreenResourcePacks orig) {
        try {
            for (Field f : GuiScreenResourcePacks.class.getDeclaredFields()) {
                if (f.getType() == GuiScreen.class) { f.setAccessible(true); return new PacksScreen((GuiScreen) f.get(orig)); }
            }
        } catch (Throwable t) { System.err.println("[Bonth] packs screen: " + t); }
        return orig;
    }

    @Override
    public void initGui() {
        super.initGui();
        // las dos listas se cambian por unas iguales que no dibujan la tierra
        try {
            for (Field f : GuiScreenResourcePacks.class.getDeclaredFields()) {
                f.setAccessible(true);
                Object v = f.get(this);
                if (v instanceof GuiResourcePackAvailable && !(v instanceof Clear)) f.set(this, clearAvailable((GuiResourcePackList) v));
                else if (v instanceof GuiResourcePackSelected && !(v instanceof Clear)) f.set(this, clearSelected((GuiResourcePackList) v));
            }
        } catch (Throwable t) { System.err.println("[Bonth] packs lists: " + t); }
    }

    private interface Clear {}

    @SuppressWarnings("unchecked")
    private static List<ResourcePackListEntry> entries(GuiResourcePackList l) throws Exception {
        for (Field f : GuiResourcePackList.class.getDeclaredFields()) if (List.class.isAssignableFrom(f.getType())) { f.setAccessible(true); return (List<ResourcePackListEntry>) f.get(l); }
        throw new IllegalStateException("no list");
    }

    private GuiResourcePackList clearAvailable(GuiResourcePackList old) throws Exception {
        GuiResourcePackAvailable n = new ClearAvailable(mc, 200, height, entries(old));
        n.setSlotXBoundsFromLeft(old.left); n.registerScrollButtons(7, 8);
        return n;
    }
    private GuiResourcePackList clearSelected(GuiResourcePackList old) throws Exception {
        GuiResourcePackSelected n = new ClearSelected(mc, 200, height, entries(old));
        n.setSlotXBoundsFromLeft(old.left); n.registerScrollButtons(7, 8);
        return n;
    }

    private static class ClearAvailable extends GuiResourcePackAvailable implements Clear {
        ClearAvailable(Minecraft mc, int w, int h, List<ResourcePackListEntry> l) { super(mc, w, h, l); }
        @Override protected void drawContainerBackground(Tessellator t) { panel(left, top, right, bottom); }
        @Override protected void overlayBackground(int a, int b, int c, int d) { }
    }
    private static class ClearSelected extends GuiResourcePackSelected implements Clear {
        ClearSelected(Minecraft mc, int w, int h, List<ResourcePackListEntry> l) { super(mc, w, h, l); }
        @Override protected void drawContainerBackground(Tessellator t) { panel(left, top, right, bottom); }
        @Override protected void overlayBackground(int a, int b, int c, int d) { }
    }

    /** Panel redondeado oscuro y transparente detras de cada lista. */
    private static void panel(int l, int t, int r, int b) {
        Draw.round(l - 2, t - 4, r - l + 4, b - t + 8, 8, 0x8C0B0D14);
    }

    /** Fondo: el juego oscurecido (en un mundo) o el fondo de Bonth (en el menu), nunca la tierra. */
    @Override
    public void drawBackground(int tint) {
        if (mc.theWorld != null) drawGradientRect(0, 0, width, height, 0xA0080A10, 0xC0080A10);
        else Draw.background(width, height);
    }
    @Override
    public void drawDefaultBackground() { drawBackground(0); }
}
