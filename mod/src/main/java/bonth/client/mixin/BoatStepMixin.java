package bonth.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emote del bote: el bote se desliza, no se oyen pasos mientras el jugador va sentado dentro. */
@Mixin(Entity.class)
public class BoatStepMixin {
    @Inject(method = {"playStepSound", "playStepSounds"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$boatSteps(CallbackInfo ci) {
        try { if ((Object) this instanceof AbstractClientPlayerEntity p && bonth.client.BoatEmote.visible(p)) ci.cancel(); } catch (Throwable ignored) { }
    }
}
