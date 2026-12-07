package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void bonth$badge(CallbackInfoReturnable<Text> cir) {
        if (!(((Object) this) instanceof net.minecraft.client.network.AbstractClientPlayerEntity)) return;
        cir.setReturnValue(Badge.add(((PlayerEntity) (Object) this).getName().getString(), cir.getReturnValue()));
    }
}
