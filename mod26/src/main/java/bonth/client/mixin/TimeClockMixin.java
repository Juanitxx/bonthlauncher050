package bonth.client.mixin;

import bonth.client.Hooks;
import bonth.client.Module;
import net.minecraft.core.Holder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time Changer en 26.x, segundo camino: los ticks totales del reloj del mundo (solo el del cliente; el servidor integrado no se toca). */
@Mixin(targets = "net.minecraft.world.clock.ClockManager")
public class TimeClockMixin {
    @Inject(method = "getTotalTicks(Lnet/minecraft/core/Holder;)J", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$ticks(Holder<?> clock, CallbackInfoReturnable<Long> cir) {
        if (!Module.TIMECHANGER.on() || !((Object) this).getClass().getName().contains("Client")) return;
        Hooks.hit("timeClock");
        cir.setReturnValue(Hooks.time(cir.getReturnValue()));
    }
}
