package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Emote del bote en primera persona: Minecraft tambien dibuja tu cuerpo (sin cabeza, torso ni brazos, ver BoatEmote)
 *  para que al mirar hacia abajo veas el bote. La camara sigue en primera persona. */
@Pseudo
@Mixin(targets = "net.minecraft.client.Camera")
public class BoatCameraMixin {
    @Inject(method = "isDetached", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatBody(CallbackInfoReturnable<Boolean> cir) {
        try { if (bonth.client.BoatEmote.firstPerson()) cir.setReturnValue(true); } catch (Throwable ignored) { }
    }
}
