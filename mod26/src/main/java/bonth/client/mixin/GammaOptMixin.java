package bonth.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fullbright al 5000%: la opcion de brillo devuelve 50.0 mientras el mod este encendido (al guardar se guarda el tuyo). */
@Mixin(OptionInstance.class)
public class GammaOptMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$gamma(CallbackInfoReturnable<Object> cir) {
        if (!bonth.client.Bright.on || bonth.client.Bright.saving || bonth.client.Bright.nightVision()) return; // con la vision nocturna ya esta todo iluminado
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null && (Object) this == mc.options.gamma()) cir.setReturnValue(50.0);
    }
}
