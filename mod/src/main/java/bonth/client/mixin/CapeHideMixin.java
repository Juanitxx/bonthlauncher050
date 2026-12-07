package bonth.client.mixin;

import bonth.client.Look;
import bonth.client.Looks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Si llevas una capa de Bonth, la capa de Minecraft se oculta y la reemplaza. (PlayerModelPart cambia de paquete entre versiones: por eso @Coerce.) */
@Mixin(PlayerEntity.class)
public class CapeHideMixin {
    @Inject(method = "isPartVisible", at = @At("HEAD"), cancellable = true)
    private void bonth$cape(@Coerce Object part, CallbackInfoReturnable<Boolean> cir) {
        if (!(part instanceof Enum<?> e) || !e.name().equals("CAPE") || !((Object) this instanceof AbstractClientPlayerEntity p)) return;
        Look l = Looks.accessories(p);
        if (l != null && l.cape) cir.setReturnValue(false);
    }
}
