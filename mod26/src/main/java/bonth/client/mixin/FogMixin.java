package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fog Changer: la niebla se calcula con la distancia de chunks; con el mod se usa una mayor (o enorme = sin niebla). */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.fog.FogRenderer")
public class FogMixin {
    @ModifyVariable(method = "setupFog", at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 0)
    private int bonth$fog(int renderDistance) { return (int) Math.min(512, Math.ceil(bonth.client.Pvp.fogDistance(renderDistance))); }
}
