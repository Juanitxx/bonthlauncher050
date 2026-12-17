package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Fullbright como vision nocturna: el mapa de luz cree que tienes vision nocturna al maximo, asi los bloques se ven con todo
 * su brillo y sus colores normales (sin el tinte azul de la noche que deja subir el gamma). Si esto funciona, el gamma queda normal.
 */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.LightTexture")
public class NightVisionMixin {
    @Redirect(method = {"updateLightTexture", "update"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;hasEffect(Lnet/minecraft/core/Holder;)Z"), require = 0)
    private boolean bonth$nightVision(net.minecraft.client.player.LocalPlayer p, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        if (bonth.client.Bright.on && effect == net.minecraft.world.effect.MobEffects.NIGHT_VISION) { bonth.client.Bright.nvMs = System.currentTimeMillis(); return true; }
        return p.hasEffect(effect);
    }

    @Redirect(method = {"updateLightTexture", "update"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getNightVisionScale(Lnet/minecraft/world/entity/LivingEntity;F)F"), require = 0)
    private float bonth$nightVisionScale(net.minecraft.world.entity.LivingEntity e, float partial) {
        if (bonth.client.Bright.on) { bonth.client.Bright.nvMs = System.currentTimeMillis(); return 1f; }
        return net.minecraft.client.renderer.GameRenderer.getNightVisionScale(e, partial);
    }
}
