package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time Changer (26.x): la hora que lee el mundo del cliente (cielo, luz) es la elegida. 26.1 cambio la hora por relojes del
 *  mundo, asi que se prueban los nombres de las dos formas; el que no exista se ignora. */
@Pseudo
@Mixin(targets = "net.minecraft.world.level.Level")
public class TimeLevelMixin {
    @Inject(method = {"getDayTime", "getOverworldClockTime", "getDefaultClockTime"}, at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$time(CallbackInfoReturnable<Long> cir) {
        try {
            if (!((Object) this instanceof net.minecraft.client.multiplayer.ClientLevel)) return;
            long t = bonth.client.TimeChanger.override(cir.getReturnValue());
            if (t != Long.MIN_VALUE) cir.setReturnValue(t);
        } catch (Throwable ignored) { }
    }
}
