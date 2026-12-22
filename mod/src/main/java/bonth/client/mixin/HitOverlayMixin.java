package bonth.client.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Guarda el "overlay" (golpe rojo / destello) del mob que se esta dibujando, para que su armadura use el mismo. */
@Mixin(LivingEntityRenderer.class)
public class HitOverlayMixin {
    @Inject(method = "getOverlay", at = @At("RETURN"), require = 0)
    private static void bonth$overlay(CallbackInfoReturnable<Integer> cir) { bonth.client.Pvp.lastOverlay = cir.getReturnValue(); }
}
