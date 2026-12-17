package bonth.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Seguro del fullbright: si el mapa de luz cree que hay vision nocturna, GameRenderer.getNightVisionStrength recibe un efecto
 *  infinito (nunca null), asi nada se rompe aunque alguna version calcule la fuerza por su cuenta. */
@Pseudo
@Mixin(targets = "net.minecraft.client.render.GameRenderer")
public class NightVisionScaleMixin {
    private static StatusEffectInstance bonth$inst() { return new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false); }

    @WrapOperation(method = "getNightVisionStrength", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Lnet/minecraft/entity/effect/StatusEffectInstance;"), require = 0)
    private static StatusEffectInstance bonth$getEntry(net.minecraft.entity.LivingEntity p, RegistryEntry<StatusEffect> e, Operation<StatusEffectInstance> op) {
        StatusEffectInstance r = op.call(p, e);
        return r == null && bonth.client.Bright.on && e == (Object) StatusEffects.NIGHT_VISION ? bonth$inst() : r;
    }

    @WrapOperation(method = "getNightVisionStrength", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getStatusEffect(Lnet/minecraft/entity/effect/StatusEffect;)Lnet/minecraft/entity/effect/StatusEffectInstance;"), require = 0)
    private static StatusEffectInstance bonth$getOld(net.minecraft.entity.LivingEntity p, StatusEffect e, Operation<StatusEffectInstance> op) {
        StatusEffectInstance r = op.call(p, e);
        return r == null && bonth.client.Bright.on && e == (Object) StatusEffects.NIGHT_VISION ? bonth$inst() : r;
    }
}
