package bonth.client.mixin;

import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emote del bote en primera persona: esta capa de tu cuerpo no se dibuja (estaria dentro de la camara). Solo en ese momento. */
@Mixin(HeldItemFeatureRenderer.class)
public class BoatHeldMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatFirstPerson(CallbackInfo ci) {
        if (bonth.client.BoatEmote.fpNow) ci.cancel();
    }
}
