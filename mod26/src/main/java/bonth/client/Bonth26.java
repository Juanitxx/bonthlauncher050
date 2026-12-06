package bonth.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Bonth Client para Minecraft 26.x (nombres oficiales de Mojang). Etapa 1: menu con Shift derecho y HUD de FPS. */
public class Bonth26 implements ClientModInitializer {
    public static KeyMapping menuKey;
    public static boolean hudOn = true;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bonthclient", "keys"));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("Abrir menu de Bonth", InputConstants.KEY_RSHIFT, cat));
        ClientTickEvents.END_CLIENT_TICK.register(Bonth26::tick);
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath("bonthclient", "hud"),
            (g, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                if (!hudOn || mc.options.hideGui || mc.player == null) return;
                g.fill(4, 4, 78, 18, 0x90000000);
                g.text(mc.font, mc.getFps() + " FPS", 8, 8, 0xFFFFFFFF);
            });
    }

    private static void tick(Minecraft mc) {
        while (menuKey.consumeClick()) if (mc.screen == null) mc.setScreen(new BonthMenu26());
    }
}
