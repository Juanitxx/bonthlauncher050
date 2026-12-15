package bonth.client.mixin;

import net.minecraft.client.render.entity.state.EntityHitbox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitbox (1.21.5+): cada caja de F3+B es un EntityHitbox con su color. La blanca (la del cuerpo) se crea ya con el color elegido.
 *  La linea roja de los ojos y la flecha azul no se tocan. Es el mismo dibujo de Minecraft: no cuesta FPS. */
@Mixin(EntityHitbox.class)
public class HitboxColorMixin {
    @Shadow @Final @Mutable private float red;
    @Shadow @Final @Mutable private float green;
    @Shadow @Final @Mutable private float blue;

    @Inject(method = "<init>(DDDDDDFFFFFF)V", at = @At("RETURN"), require = 0)
    private void bonth$color(CallbackInfo ci) {
        int c = bonth.client.Hitboxes.color();
        if (c == -1 || red < 0.99f || green < 0.99f || blue < 0.99f) return;
        red = (c >> 16 & 255) / 255f; green = (c >> 8 & 255) / 255f; blue = (c & 255) / 255f;
    }
}
