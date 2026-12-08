package bonth.client.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En 26.1+ el FOV pudo pasar de GameRenderer a Camera. Solo se aplica aqui si GameRenderer ya no tiene getFov (evita aplicar el zoom dos veces). */
@Mixin(Camera.class)
public class CameraMixin {
    @Inject(method = "getFov()F", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$fov(CallbackInfoReturnable<Float> cir) {
        if (bonth.client.Hooks.cameraMine()) bonth.client.Hooks.fov(cir);
    }
}
