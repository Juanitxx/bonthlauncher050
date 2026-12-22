package bonth.client.mixin;

import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hit Sound: con el sonido propio encendido, no suenan los golpes de Minecraft (solo el tuyo). play() devuelve void hasta 1.21.4
 *  y un resultado despues: hay una entrada para cada forma y solo engancha la que exista. */
@Mixin(SoundManager.class)
public class HitSoundMixin {
    private static boolean bonth$mute(SoundInstance s) {
        try { return s != null && bonth.client.Pvp.muteHit(String.valueOf(s.getId()), s.getX(), s.getY(), s.getZ()); } catch (Throwable t) { return false; }
    }

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$playV(SoundInstance s, CallbackInfo ci) { if (bonth$mute(s)) ci.cancel(); }

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$playR(SoundInstance s, CallbackInfoReturnable<Object> cir) { if (bonth$mute(s)) cir.setReturnValue(null); }
}
