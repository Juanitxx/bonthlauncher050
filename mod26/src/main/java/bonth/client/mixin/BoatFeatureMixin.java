package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emote del bote en primera persona: la armadura, el item en la mano, la cabeza/calavera, la capa y las alas de tu
 *  cuerpo no se dibujan (estarian dentro de la camara). Solo en ese momento. */
@Pseudo
@Mixin(targets = {"net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer", "net.minecraft.client.renderer.entity.layers.ItemInHandLayer", "net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer",
    "net.minecraft.client.renderer.entity.layers.CustomHeadLayer", "net.minecraft.client.renderer.entity.layers.CapeLayer", "net.minecraft.client.renderer.entity.layers.WingsLayer"})
public class BoatFeatureMixin {
    @Inject(method = {"submit", "render"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatFirstPerson(CallbackInfo ci) {
        if (bonth.client.BoatEmote.fpNow) ci.cancel();
    }
}
