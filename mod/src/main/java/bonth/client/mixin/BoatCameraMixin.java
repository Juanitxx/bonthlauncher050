package bonth.client.mixin;

import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Emote del bote en primera persona: Minecraft tambien dibuja tu cuerpo (sin cabeza, torso ni brazos, ver BoatEmote)
 *  para que al mirar hacia abajo veas el bote. La camara sigue en primera persona: esto solo cambia que se dibuja. */
@Mixin(Camera.class)
public class BoatCameraMixin {
    @Inject(method = "isThirdPerson", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatBody(CallbackInfoReturnable<Boolean> cir) {
        try { if (bonth.client.BoatEmote.firstPerson()) cir.setReturnValue(true); } catch (Throwable ignored) { }
    }
}
