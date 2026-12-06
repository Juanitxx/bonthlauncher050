package bonth.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(PlayerEntityRenderState.class)
public class PlayerStateMixin implements BonthState {
    private AbstractClientPlayerEntity bonth$p;
    @Override public AbstractClientPlayerEntity bonth$player() { return bonth$p; }
    @Override public void bonth$set(AbstractClientPlayerEntity p) { bonth$p = p; }
}
