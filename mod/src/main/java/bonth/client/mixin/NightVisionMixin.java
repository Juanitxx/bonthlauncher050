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

/**
 * Fullbright como vision nocturna (igual que en 26.x): el mapa de luz cree que tienes vision nocturna infinita, asi todo se ve
 * con su brillo y color normales, sin el tinte azul de la noche que deja el gamma al 5000%. Si no engancha en alguna version,
 * el gamma sigue funcionando como antes. Hasta 1.20.4 el efecto es StatusEffect y desde 1.20.5 RegistryEntry: hay una version
 * de cada envoltura y solo engancha la que coincide (require = 0, nunca se llama directo a algo que podria no existir).
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.render.LightmapTextureManager"})
public class NightVisionMixin {
    private static boolean bonth$nv(Object effect) {
        if (!bonth.client.Bright.on || effect != (Object) StatusEffects.NIGHT_VISION) return false;
        bonth.client.Bright.nvMs = System.currentTimeMillis();
        return true;
    }

    private static StatusEffectInstance bonth$inst() { return new StatusEffectInstance(StatusEffects.NIGHT_VISION, -1, 0, false, false, false); }

    // ---- 1.20.5+ (RegistryEntry)
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"), require = 0)
    private boolean bonth$hasEntryP(net.minecraft.client.network.ClientPlayerEntity p, RegistryEntry<StatusEffect> e, Operation<Boolean> op) { return bonth$nv(e) || op.call(p, e); }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"), require = 0)
    private boolean bonth$hasEntryL(net.minecraft.entity.LivingEntity p, RegistryEntry<StatusEffect> e, Operation<Boolean> op) { return bonth$nv(e) || op.call(p, e); }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Lnet/minecraft/entity/effect/StatusEffectInstance;"), require = 0)
    private StatusEffectInstance bonth$getEntryP(net.minecraft.client.network.ClientPlayerEntity p, RegistryEntry<StatusEffect> e, Operation<StatusEffectInstance> op) { return bonth$nv(e) ? bonth$inst() : op.call(p, e); }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;getStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Lnet/minecraft/entity/effect/StatusEffectInstance;"), require = 0)
    private StatusEffectInstance bonth$getEntryL(net.minecraft.entity.LivingEntity p, RegistryEntry<StatusEffect> e, Operation<StatusEffectInstance> op) { return bonth$nv(e) ? bonth$inst() : op.call(p, e); }

    // ---- hasta 1.20.4 (StatusEffect)
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasStatusEffect(Lnet/minecraft/entity/effect/StatusEffect;)Z"), require = 0)
    private boolean bonth$hasOldP(net.minecraft.client.network.ClientPlayerEntity p, StatusEffect e, Operation<Boolean> op) { return bonth$nv(e) || op.call(p, e); }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;hasStatusEffect(Lnet/minecraft/entity/effect/StatusEffect;)Z"), require = 0)
    private boolean bonth$hasOldL(net.minecraft.entity.LivingEntity p, StatusEffect e, Operation<Boolean> op) { return bonth$nv(e) || op.call(p, e); }

    // ---- la fuerza de la vision nocturna: al maximo
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/GameRenderer;getNightVisionStrength(Lnet/minecraft/entity/LivingEntity;F)F"), require = 0)
    private float bonth$strength(net.minecraft.entity.LivingEntity e, float partial, Operation<Float> op) {
        if (bonth.client.Bright.on) { bonth.client.Bright.nvMs = System.currentTimeMillis(); return 1f; }
        return op.call(e, partial);
    }
}
