package bonth.client.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fullbright de verdad (como Fullbright UB): con el modulo prendido toda la tabla de luz queda en blanco, asi no hay
 *  partes oscuras ni de noche, ni en cuevas. Hasta 1.21.1 la tabla se calcula en la CPU y aqui se pinta al momento. */
@Mixin(LightmapTextureManager.class)
public class FullbrightLightmapMixin {
    @Shadow @Final private NativeImage image;
    @Shadow @Final private NativeImageBackedTexture texture;

    @Inject(method = "update", at = @At("TAIL"), require = 0)
    private void bonth$white(float delta, CallbackInfo ci) {
        if (!bonth.client.Bright.on) return;
        try { image.fillRect(0, 0, image.getWidth(), image.getHeight(), -1); texture.upload(); } catch (Throwable ignored) { }
    }
}
