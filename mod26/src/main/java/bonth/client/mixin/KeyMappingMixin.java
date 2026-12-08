package bonth.client.mixin;

import bonth.client.KeySafe;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Evita el crash IndexOutOfBounds de 26.3 al entrar a un mundo/servidor (ver KeySafe). */
@Mixin(KeyMapping.class)
public class KeyMappingMixin {
    @Inject(method = "setAll()V", at = @At("HEAD"), cancellable = true, require = 0)
    private static void bonth$setAll(CallbackInfo ci) {
        if (KeySafe.setAll()) ci.cancel();
    }
}
