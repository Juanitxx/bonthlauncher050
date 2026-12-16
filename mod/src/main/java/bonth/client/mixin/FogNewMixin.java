package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fog Changer desde 1.21.6: la niebla se calcula con la distancia de chunks (un numero entero). */
@Pseudo
@Mixin(targets = "net.minecraft.client.render.fog.FogRenderer")
public class FogNewMixin {
    @ModifyVariable(method = "applyFog(Lnet/minecraft/client/render/Camera;IZLnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
            at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 0)
    private int bonth$fog(int viewDistance) { return (int) Math.min(512, Math.ceil(bonth.client.Pvp.fogDistance(viewDistance))); }
}
