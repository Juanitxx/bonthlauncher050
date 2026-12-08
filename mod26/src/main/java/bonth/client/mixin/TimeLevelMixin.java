package bonth.client.mixin;

import bonth.client.Hooks;
import bonth.client.Module;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Time Changer en 26.x: el mundo ya no guarda "la hora del dia" sino relojes. Se cambia lo que el cliente lee como hora del overworld.
 * Cada gancho usa la firma sin parametros; si el metodo no existe en esa version, no se aplica (el diagnostico lo muestra en el log).
 */
@Mixin(Level.class)
public class TimeLevelMixin {
    @Inject(method = "getOverworldClockTime()J", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$overworld(CallbackInfoReturnable<Long> cir) { apply(cir, "timeOverworld"); }

    @Inject(method = "getDefaultClockTime()J", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$default(CallbackInfoReturnable<Long> cir) { apply(cir, "timeDefault"); }

    @Inject(method = "getDayTime()J", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$day(CallbackInfoReturnable<Long> cir) { apply(cir, "timeDay"); }

    private void apply(CallbackInfoReturnable<Long> cir, String id) {
        if (!(((Object) this) instanceof ClientLevel) || !Module.TIMECHANGER.on()) return;
        Hooks.hit(id);
        cir.setReturnValue(Hooks.time(cir.getReturnValue()));
    }
}
