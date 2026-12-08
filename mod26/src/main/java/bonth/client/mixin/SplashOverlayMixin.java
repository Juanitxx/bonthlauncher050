package bonth.client.mixin;

import bonth.client.BonthSplash;
import bonth.client.Hooks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dibuja la pantalla de carga de Bonth encima de la de Mojang (LoadingOverlay). */
@Mixin(targets = "net.minecraft.client.gui.screens.LoadingOverlay")
public class SplashOverlayMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("TAIL"), require = 0)
    private void bonth$splash(GuiGraphicsExtractor g, int mx, int my, float d, CallbackInfo ci) {
        Hooks.hit("splash");
        BonthSplash.render(g);
    }
}
