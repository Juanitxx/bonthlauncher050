package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Antes el fullbright quitaba la sombra de cada cara segun hacia donde mira; ahora se deja (si no, todo se ve plano).
 *  Queda sin efecto. Los chunks se vuelven a construir al prender / apagar (Bonth.tick). */
@Pseudo
@Mixin(targets = "net.minecraft.client.world.ClientWorld")
public class ShadeMixin {
    @Inject(method = "getBrightness(Lnet/minecraft/util/math/Direction;Z)F", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$noShade(net.minecraft.util.math.Direction direction, boolean shaded, CallbackInfoReturnable<Float> cir) {
        // Ya no se quitan: sin las sombras de las caras todo se veia plano, como sin texturas. El fullbright solo ilumina.
    }
}
