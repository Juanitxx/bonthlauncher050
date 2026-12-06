package bonth.client.mixin;

import bonth.client.BonthState;
import bonth.client.Emotes;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aplica el emote justo despues de que Minecraft coloque el modelo del jugador. */
@Mixin(PlayerEntityModel.class)
public class PlayerModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"), require = 0)
    private void bonth$emote(PlayerEntityRenderState state, CallbackInfo ci) {
        if ((Object) state instanceof BonthState bs && bs.bonth$player() != null) Emotes.apply(bs.bonth$player(), (PlayerEntityModel) (Object) this);
    }
}
