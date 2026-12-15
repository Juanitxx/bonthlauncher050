package bonth.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TPS: el servidor manda la hora del mundo cada 20 ticks; el tiempo entre paquetes dice a cuantos TPS va. */
@Mixin(ClientPacketListener.class)
public class TpsMixin {
    @Inject(method = "handleSetTime", at = @At("HEAD"), require = 0)
    private void bonth$tps(ClientboundSetTimePacket packet, CallbackInfo ci) {
        try { if (Minecraft.getInstance().isSameThread()) bonth.client.Pvp.onTimePacket(); } catch (Throwable t) { }
    }
}
