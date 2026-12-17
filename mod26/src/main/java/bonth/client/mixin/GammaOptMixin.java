package bonth.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fullbright al maximo: la opcion de brillo devuelve 100000 mientras el mod este encendido (al guardar se guarda el tuyo). */
@Mixin(OptionInstance.class)
public class GammaOptMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$gamma(CallbackInfoReturnable<Object> cir) {
        if (!bonth.client.Bright.on || bonth.client.Bright.saving) return; // va junto con la vision nocturna: los dos al maximo (sin el tinte azul de la noche)
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null && (Object) this == mc.options.gamma()) cir.setReturnValue(100000.0);
        // sin sombras en las esquinas (iluminacion suave): con fullbright todo se ve parejo
        else if (mc != null && mc.options != null && (Object) this == mc.options.ambientOcclusion()) cir.setReturnValue(Boolean.FALSE);
    }
}
