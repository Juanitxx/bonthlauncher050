package bonth.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitbox: cada caja de F3+B es un HitboxRenderState con su color. La blanca (la del cuerpo) se crea ya con el color elegido.
 *  La linea roja de los ojos y la flecha azul no se tocan. Es el mismo dibujo de Minecraft: no cuesta FPS.
 *  @Pseudo: si una version futura renombra la clase, el mixin se salta en vez de romper el juego. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.entity.state.HitboxRenderState")
public class HitboxColorMixin {
    @Shadow @Final @Mutable private float red;
    @Shadow @Final @Mutable private float green;
    @Shadow @Final @Mutable private float blue;

    @Inject(method = "<init>(DDDDDDFFFFFF)V", at = @At("RETURN"), require = 0)
    private void bonth$color(CallbackInfo ci) {
        try {
            int c = bonth.client.Hitboxes.color();
            if (c == -1 || red < 0.99f || green < 0.99f || blue < 0.99f) return;
            red = (c >> 16 & 255) / 255f; green = (c >> 8 & 255) / 255f; blue = (c & 255) / 255f;
        } catch (Throwable t) { }
    }
}
