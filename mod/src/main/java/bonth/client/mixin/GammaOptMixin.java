package bonth.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fullbright al maximo en TODAS las versiones: la opcion de brillo devuelve 100000 mientras el mod este encendido
 *  (no depende de como cada version calcula la luz). Al guardar options.txt se guarda tu brillo de verdad. */
@Mixin(SimpleOption.class)
public class GammaOptMixin {
    @Inject(method = "getValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$gamma(CallbackInfoReturnable<Object> cir) {
        if (!bonth.client.Bright.on || bonth.client.Bright.saving) return; // va junto con la vision nocturna: los dos al maximo (sin el tinte azul de la noche)
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.options != null && (Object) this == mc.options.getGamma()) cir.setReturnValue(100000.0);
        // sin sombras en las esquinas (iluminacion suave): con fullbright todo se ve parejo
        else if (mc != null && mc.options != null && (Object) this == mc.options.getAo()) cir.setReturnValue(Boolean.FALSE);
    }
}
