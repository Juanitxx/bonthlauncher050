package bonth.client.mixin;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nametag propio: tu nombre sobre tu cabeza en tercera persona (el juego nunca lo dibuja para ti). */
@Mixin(LivingEntityRenderer.class)
public class OwnTagMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$own(LivingEntity e, double d, CallbackInfoReturnable<Boolean> cir) {
        try { if (bonth.client.Pvp.ownTag(e)) cir.setReturnValue(true); } catch (Throwable t) { }
    }
}
