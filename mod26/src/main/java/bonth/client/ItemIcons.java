package bonth.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Iconos de items para los menus fuera de un mundo. En 26.x los items reales solo se pueden crear al entrar a un mundo, asi que aqui se lee
 * la imagen plana del item (textures/item/NOMBRE.png) y se dibuja como una textura normal. Los items sin imagen plana usan el icono de reemplazo.
 */
final class ItemIcons {
    private ItemIcons() { }

    private record Icon(Identifier id, int w, int h) { }
    private static final Map<Item, Icon> CACHE = new HashMap<>();
    private static final Icon NONE = new Icon(null, 0, 0);

    /** Dibuja el icono del item en un cuadro de 16x16; false si no hay imagen para ese item. */
    static boolean draw(GuiGraphicsExtractor c, Item item) {
        Icon ic = CACHE.get(item);
        if (ic == null) { ic = load(item); CACHE.put(item, ic); }
        if (ic == NONE) return false;
        Compat.tex(c, ic.id, 0, 0, 16, 16, 0f, 0f, ic.w, ic.w, ic.w, ic.h); // solo el primer cuadro si la imagen es una tira animada
        return true;
    }

    private static Icon load(Item item) {
        try {
            String key = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item));
            String name = key.substring(key.indexOf(':') + 1);
            String[] paths = { "textures/item/" + name + ".png", "textures/item/" + name + "_00.png", "textures/block/" + name + ".png", "textures/block/" + name + "_front.png" };
            for (String p : paths) {
                Identifier rid = Identifier.fromNamespaceAndPath("minecraft", p);
                Object opt = R26.call(Minecraft.getInstance().getResourceManager(), "getResource", rid);
                if (!(opt instanceof java.util.Optional<?> o) || o.isEmpty()) continue;
                Object res = o.get();
                Object in = R26.call(res, "open");
                if (!(in instanceof InputStream is)) continue;
                try (is) {
                    NativeImage img = NativeImage.read(is);
                    int w = img.getWidth(), h = img.getHeight();
                    Identifier id = Identifier.fromNamespaceAndPath("bonthclient", "dyn/item/" + name);
                    if (Compat.registerImage(id, img)) return new Icon(id, w, h);
                }
            }
        } catch (Throwable t) { }
        return NONE;
    }
}
