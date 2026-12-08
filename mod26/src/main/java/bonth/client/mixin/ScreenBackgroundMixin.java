package bonth.client.mixin;

import bonth.client.Draw;
import bonth.client.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fuera de un mundo, todas las pantallas (un jugador, multijugador, opciones...) usan el fondo de Bonth. */
@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$bg(GuiGraphicsExtractor c, int mx, int my, float d, CallbackInfo ci) {
        if (c == null || Minecraft.getInstance().level != null) return;
        try {
            Draw.background(c, c.guiWidth(), c.guiHeight());
            Hooks.hit("background");
            ci.cancel();
        } catch (Throwable ignored) { }
    }
}
