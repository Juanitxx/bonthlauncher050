package bonth.client.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Animaciones 1.7: el item en la mano no baja despues de golpear (en 1.9+ baja por el tiempo de recarga del ataque). */
@Mixin(HeldItemRenderer.class)
public class HeldItemAnimMixin {
    @Redirect(method = "updateHeldItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getAttackCooldownProgress(F)F"), require = 0)
    private float bonth$cooldown(ClientPlayerEntity p, float delta) {
        return bonth.client.Pvp.oldAnim() ? 1f : p.getAttackCooldownProgress(delta);
    }
}
