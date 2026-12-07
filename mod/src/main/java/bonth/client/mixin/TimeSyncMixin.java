package bonth.client.mixin;

import bonth.client.Module;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con Time Changer activo se ignora la hora que manda el servidor: si no, el dia aparece un instante cada vez que llega el paquete. */
@Mixin(ClientPlayNetworkHandler.class)
public class TimeSyncMixin {
    @Inject(method = "onWorldTimeUpdate", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$time(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        if (Module.TIMECHANGER.on()) ci.cancel();
    }
}
