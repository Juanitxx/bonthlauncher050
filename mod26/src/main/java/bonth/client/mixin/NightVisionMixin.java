package bonth.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fullbright como vision nocturna: el mapa de luz cree que tienes vision nocturna infinita, asi los bloques se ven con todo
 * su brillo y sus colores normales (sin el tinte azul de la noche que deja subir el gamma). Si esto funciona, el gamma queda normal.
 * En 26.x el mapa de luz se reescribio y los nombres cambian entre versiones, por eso todo es WrapOperation con require = 0
 * (nunca se llama directo a un metodo que podria no existir) y se envuelven tanto hasEffect como getEffect: si el juego pide el
 * efecto recibe uno de duracion infinita, y la escala de vision nocturna sale 1 sola.
 */
@Pseudo
@Mixin(targets = {"net.minecraft.client.renderer.LightTexture", "net.minecraft.client.renderer.Lightmap",
        "net.minecraft.client.renderer.LightmapRenderStateExtractor", "net.minecraft.client.renderer.GameRenderer"})
public class NightVisionMixin {
    private static boolean bonth$nv(Holder<MobEffect> effect) {
        if (!bonth.client.Bright.on || effect != MobEffects.NIGHT_VISION) return false;
        bonth.client.Bright.nvMs = System.currentTimeMillis();
        return true;
    }

    private static MobEffectInstance bonth$inst() { return new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false); }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"), require = 0)
    private boolean bonth$hasLocal(net.minecraft.client.player.LocalPlayer p, Holder<MobEffect> effect, Operation<Boolean> op) {
        return bonth$nv(effect) || op.call(p, effect);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"), require = 0)
    private boolean bonth$hasLiving(net.minecraft.world.entity.LivingEntity p, Holder<MobEffect> effect, Operation<Boolean> op) {
        return bonth$nv(effect) || op.call(p, effect);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;"), require = 0)
    private MobEffectInstance bonth$getLocal(net.minecraft.client.player.LocalPlayer p, Holder<MobEffect> effect, Operation<MobEffectInstance> op) {
        return bonth$nv(effect) ? bonth$inst() : op.call(p, effect);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;"), require = 0)
    private MobEffectInstance bonth$getLiving(net.minecraft.world.entity.LivingEntity p, Holder<MobEffect> effect, Operation<MobEffectInstance> op) {
        return bonth$nv(effect) ? bonth$inst() : op.call(p, effect);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"), require = 0)
    private float bonth$scale(net.minecraft.world.entity.LivingEntity e, float partial, Operation<Float> op) {
        if (bonth.client.Bright.on) { bonth.client.Bright.nvMs = System.currentTimeMillis(); return 1f; }
        return op.call(e, partial);
    }
}
