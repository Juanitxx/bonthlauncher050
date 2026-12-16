package bonth.client.mixin;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mientras se guarda options.txt el fullbright no cambia el brillo: asi se guarda el tuyo y no 5000%. */
@Mixin(Options.class)
public class OptionsSaveMixin {
    @Inject(method = "save", at = @At("HEAD"), require = 0)
    private void bonth$saveStart(CallbackInfo ci) { bonth.client.Bright.saving = true; }

    @Inject(method = "save", at = @At("RETURN"), require = 0)
    private void bonth$saveEnd(CallbackInfo ci) { bonth.client.Bright.saving = false; }
}
