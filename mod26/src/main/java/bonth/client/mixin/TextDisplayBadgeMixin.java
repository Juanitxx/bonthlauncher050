package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B de Bonth en los carteles de texto que ponen los servidores encima del jugador (cuando esconden el nombre normal).
 * El texto se arma una vez y se guarda; cada 2 s se vuelve a armar por si el jugador entro, salio o se movio.
 */
@Mixin(Display.TextDisplay.class)
public abstract class TextDisplayBadgeMixin {
    @Unique private int bonth$ver = Integer.MIN_VALUE;

    @Inject(method = "cacheDisplay", at = @At("HEAD"), require = 0)
    private void bonth$fresh(CallbackInfoReturnable<?> cir) {
        int v = Badge.holoVer();
        if (bonth$ver != v) { bonth$ver = v; Badge.dropLines(this); }
    }

    @ModifyArg(method = "cacheDisplay", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Display$TextDisplay$LineSplitter;split(Lnet/minecraft/network/chat/Component;I)Lnet/minecraft/world/entity/Display$TextDisplay$CachedInfo;"), index = 0, require = 0)
    private Component bonth$mark(Component t) {
        try { return Badge.holo((Entity) (Object) this, t); } catch (Throwable e) { return t; }
    }
}
