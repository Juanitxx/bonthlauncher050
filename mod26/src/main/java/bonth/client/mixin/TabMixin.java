package bonth.client.mixin;

import bonth.client.Badge;
import bonth.client.Compat;
import bonth.client.Hooks;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Insignia B y Nick Hider en la lista de jugadores (Tab). */
@Mixin(PlayerTabOverlay.class)
public class TabMixin {
    @Inject(method = "getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$badge(PlayerInfo entry, CallbackInfoReturnable<Component> cir) {
        try {
            Hooks.hit("tab");
            cir.setReturnValue(Badge.add(Compat.profileName(entry), Badge.hide(cir.getReturnValue())));
        } catch (Throwable t) { }
    }
}
