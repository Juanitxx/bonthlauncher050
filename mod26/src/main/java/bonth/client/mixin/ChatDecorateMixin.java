package bonth.client.mixin;

import bonth.client.Badge;
import bonth.client.Hooks;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nick Hider en el chat de jugadores: el texto final de cada mensaje ("<nombre> mensaje") se pasa por Badge.hide. */
@Mixin(targets = "net.minecraft.network.chat.ChatType$Bound")
public class ChatDecorateMixin {
    @Inject(method = "decorate(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$nick(Component content, CallbackInfoReturnable<Component> cir) {
        try {
            Hooks.hit("chat");
            cir.setReturnValue(Badge.hide(cir.getReturnValue()));
        } catch (Throwable t) { }
    }
}
