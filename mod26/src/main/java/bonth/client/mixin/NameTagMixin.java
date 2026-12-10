package bonth.client.mixin;

import bonth.client.Badge;
import bonth.client.Hooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Insignia B y Nick Hider sobre la cabeza de los jugadores. */
@Mixin(Entity.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$badge(CallbackInfoReturnable<Component> cir) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof net.minecraft.client.player.AbstractClientPlayer)) return;
        try {
            Hooks.hit("nametag");
            cir.setReturnValue(Badge.add(bonth.client.V264.str(self.getName()), cir.getReturnValue()));
        } catch (Throwable t) { }
    }
}
