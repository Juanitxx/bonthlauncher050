package bonth.client.mixin;

import bonth.client.Look;
import bonth.client.Looks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si llevas una capa de Bonth, la capa de Minecraft (la de tu skin/cuenta) se oculta y la reemplaza. */
@Mixin(PlayerEntity.class)
public class CapeHideMixin {
    @Inject(method = "isPartVisible", at = @At("HEAD"), cancellable = true)
    private void bonth$cape(PlayerModelPart part, CallbackInfoReturnable<Boolean> cir) {
        if (part != PlayerModelPart.CAPE || !((Object) this instanceof AbstractClientPlayerEntity p)) return;
        Look l = Looks.forPlayer(p);
        if (l != null && l.cape) cir.setReturnValue(false);
    }
}
