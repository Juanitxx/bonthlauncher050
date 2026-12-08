package bonth.client.mixin;

import bonth.client.CosmeticsLayer;
import bonth.client.Emotes;
import bonth.client.Look;
import bonth.client.Looks;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Aplica el emote justo despues de que Minecraft coloque el modelo del jugador (y esconde la capa de vanilla si lleva la de Bonth). */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"), require = 0)
    private void bonth$emote(AvatarRenderState state, CallbackInfo ci) {
        var p = CosmeticsLayer.playerOf(state);
        if (p == null) return;
        Look l = Looks.accessories(p);
        if (l != null && l.cape) state.showCape = false;
        Emotes.apply(p, (PlayerModel) (Object) this);
    }
}
