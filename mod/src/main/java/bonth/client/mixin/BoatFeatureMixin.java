package bonth.client.mixin;

import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emote del bote en primera persona: de tu cuerpo solo se ven el bote y las piernas; la armadura, el item en la mano,
 *  la cabeza/calavera, la capa y las elitras no se dibujan (estarian dentro de la camara). Solo en ese momento. */
@Mixin({ArmorFeatureRenderer.class, HeldItemFeatureRenderer.class, HeadFeatureRenderer.class, CapeFeatureRenderer.class, ElytraFeatureRenderer.class})
public class BoatFeatureMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatFirstPerson(CallbackInfo ci) {
        if (bonth.client.BoatEmote.fpNow) ci.cancel();
    }
}
