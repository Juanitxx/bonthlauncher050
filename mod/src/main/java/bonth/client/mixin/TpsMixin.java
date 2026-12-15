package bonth.client.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TPS: el servidor manda la hora del mundo cada 20 ticks; el tiempo entre paquetes dice a cuantos TPS va. */
@Mixin(ClientPlayNetworkHandler.class)
public class TpsMixin {
    @Inject(method = "onWorldTimeUpdate", at = @At("HEAD"), require = 0)
    private void bonth$tps(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        // el metodo corre dos veces (hilo de red y luego el principal): solo se cuenta en el principal
        if (MinecraftClient.getInstance().isOnThread()) bonth.client.Pvp.onTimePacket();
    }
}
