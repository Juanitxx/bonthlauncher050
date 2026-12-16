package bonth.client.mixin;

import net.minecraft.client.render.entity.PlayerEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mientras Minecraft dibuja la mano de primera persona, el emote del bote no la esconde ni la mueve. */
@Mixin(PlayerEntityRenderer.class)
public class BoatHandMixin {
    @Inject(method = {"renderRightArm", "renderLeftArm"}, at = @At("HEAD"), require = 0)
    private void bonth$handIn(CallbackInfo ci) {
        bonth.client.BoatEmote.handNow = true;
        bonth.client.BoatEmote.unhide(null);
    }

    @Inject(method = {"renderRightArm", "renderLeftArm"}, at = @At("RETURN"), require = 0)
    private void bonth$handOut(CallbackInfo ci) {
        bonth.client.BoatEmote.handNow = false;
    }
}
