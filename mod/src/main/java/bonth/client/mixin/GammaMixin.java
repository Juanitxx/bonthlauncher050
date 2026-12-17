package bonth.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Fullbright de verdad: el mapa de luz usa un brillo (gamma) de 5000% mientras el mod este encendido. Tu opcion de brillo no se toca. */
@Pseudo
@Mixin(targets = "net.minecraft.client.render.LightmapTextureManager")
public class GammaMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"), require = 0)
    private Object bonth$gamma(SimpleOption<?> option) {
        Object v = option.getValue();
        try {
            if (bonth.client.Module.FULLBRIGHT.on() && !bonth.client.Bright.nightVision() && option == MinecraftClient.getInstance().options.getGamma()) return 50.0;
        } catch (Throwable ignored) { }
        return v;
    }
}
