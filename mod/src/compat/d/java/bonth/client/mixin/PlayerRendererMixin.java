package bonth.client.mixin;

import bonth.client.BonthState;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public class PlayerRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"), require = 0)
    private void bonth$remember(AbstractClientPlayerEntity player, PlayerEntityRenderState state, float tickDelta, CallbackInfo ci) {
        if ((Object) state instanceof BonthState bs) bs.bonth$set(player);
        // Con capa de Bonth puesta, la capa de Minecraft no se dibuja (si no, las dos chocan).
        bonth.client.Look l = bonth.client.Looks.accessories(player);
        if (l != null && l.cape) state.capeVisible = false;
    }
}
