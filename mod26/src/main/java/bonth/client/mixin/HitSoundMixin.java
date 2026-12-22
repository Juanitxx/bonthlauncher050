package bonth.client.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hit Sound: con el sonido propio encendido, no suenan los golpes de Minecraft (solo el tuyo). */
@Mixin(SoundManager.class)
public class HitSoundMixin {
    private static boolean bonth$mute(SoundInstance s) {
        try {
            if (s == null) return false;
            return bonth.client.Pvp.muteHit(bonth.client.Pvp.soundId(s), s.getX(), s.getY(), s.getZ());
        } catch (Throwable t) { return false; }
    }

    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$playV(SoundInstance s, CallbackInfo ci) { if (bonth$mute(s)) ci.cancel(); }

    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$playR(SoundInstance s, CallbackInfoReturnable<Object> cir) { if (bonth$mute(s)) cir.setReturnValue(null); }
}
