package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mientras Minecraft dibuja la mano de primera persona, el emote del bote no la esconde ni la mueve. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.entity.player.AvatarRenderer")
public class BoatHandMixin {
    @Inject(method = {"renderRightHand", "renderLeftHand"}, at = @At("HEAD"), require = 0)
    private void bonth$handIn(CallbackInfo ci) {
        bonth.client.BoatEmote.handNow = true;
        bonth.client.BoatEmote.unhide(null);
    }

    @Inject(method = {"renderRightHand", "renderLeftHand"}, at = @At("RETURN"), require = 0)
    private void bonth$handOut(CallbackInfo ci) {
        bonth.client.BoatEmote.handNow = false;
    }
}
