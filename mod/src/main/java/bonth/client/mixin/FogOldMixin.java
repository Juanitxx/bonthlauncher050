package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fog Changer hasta 1.21.5: la niebla empieza mas lejos (o no se ve) cambiando la distancia que usa Minecraft para calcularla. */
@Pseudo
@Mixin(targets = "net.minecraft.client.render.BackgroundRenderer")
public class FogOldMixin {
    @ModifyVariable(method = "applyFog", at = @At("HEAD"), ordinal = 0, argsOnly = true, require = 0)
    private static float bonth$fog(float viewDistance) { return bonth.client.Pvp.fogDistance(viewDistance); }
}
