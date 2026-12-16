package bonth.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Animaciones 1.7: el item en la mano no baja despues de golpear. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.ItemInHandRenderer")
public class HeldItemAnimMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"), require = 0)
    private float bonth$cooldown(LocalPlayer p, float delta) { return bonth.client.Pvp.oldAnim() ? 1f : p.getAttackStrengthScale(delta); }
}
