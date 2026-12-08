package bonth.client.mixin;

import bonth.client.Hooks;
import bonth.client.Module;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Zoom y sin sacudida al recibir dano. Si Mojang cambia la firma de estos metodos el gancho simplemente no se aplica
 * (require = 0) y Bonth usa un camino alternativo (ver Zoom.fallback y Bonth26.tick); Hooks.tick() escribe en el log cuales se aplicaron.
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov(Lnet/minecraft/client/Camera;FZ)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$fov(Camera camera, float partial, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        if (useSetting) Hooks.fov(cir);
    }

    @Inject(method = "bobHurt(Lcom/mojang/blaze3d/vertex/PoseStack;F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$hurt(PoseStack stack, float partial, CallbackInfo ci) {
        Hooks.hit("hurtcam");
        if (Module.HURTCAM.on()) ci.cancel();
    }
}
