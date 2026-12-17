package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fullbright total: con el fullbright encendido las caras de los bloques no se oscurecen segun hacia donde miran
 *  (lados y abajo quedan igual de claros que arriba). Los chunks se vuelven a construir al prender / apagar (Bonth26.tick). */
@Pseudo
@Mixin(targets = "net.minecraft.client.multiplayer.ClientLevel")
public class ShadeMixin {
    @Inject(method = "getShade(Lnet/minecraft/core/Direction;Z)F", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$noShade(net.minecraft.core.Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
        if (bonth.client.Bright.on) cir.setReturnValue(1.0f);
    }
}
