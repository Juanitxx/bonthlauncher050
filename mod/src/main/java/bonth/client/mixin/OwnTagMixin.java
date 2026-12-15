package bonth.client.mixin;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nametag propio: el juego nunca dibuja tu nombre sobre tu cabeza; con el mod se ve en tercera persona.
 *  hasLabel recibe solo la entidad hasta 1.21.1 y entidad + distancia desde 1.21.2: un gancho para cada uno. */
@Mixin(LivingEntityRenderer.class)
public class OwnTagMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$own(LivingEntity e, CallbackInfoReturnable<Boolean> cir) {
        if (bonth.client.Pvp.ownTag(e)) cir.setReturnValue(true);
    }

    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$ownD(LivingEntity e, double d, CallbackInfoReturnable<Boolean> cir) {
        if (bonth.client.Pvp.ownTag(e)) cir.setReturnValue(true);
    }
}
