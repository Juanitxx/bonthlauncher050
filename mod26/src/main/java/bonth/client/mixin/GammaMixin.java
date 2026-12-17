package bonth.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fullbright de verdad: el mapa de luz usa un brillo (gamma) de 5000% mientras el mod este encendido. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.LightTexture")
public class GammaMixin {
    @Redirect(method = {"updateLightTexture", "update"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"), require = 0)
    private Object bonth$gamma(OptionInstance<?> option) {
        Object v = option.get();
        try { if (bonth.client.Module.FULLBRIGHT.on() && !bonth.client.Bright.nightVision() && option == Minecraft.getInstance().options.gamma()) return 50.0; } catch (Throwable ignored) { }
        return v;
    }
}
