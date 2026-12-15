package bonth.client.mixin;

import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hitbox (1.21.2-1.21.4): renderHitbox recibe el color de la caja (red, green, blue). Si el mod esta prendido, se cambia por el elegido.
 *  La linea roja de los ojos y la flecha azul van aparte y no se tocan. Es el mismo dibujo de Minecraft: no cuesta FPS. */
@Mixin(EntityRenderDispatcher.class)
public class HitboxColorMixin {
    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), ordinal = 1, argsOnly = true, require = 0)
    private static float bonth$r(float v) { int c = bonth.client.Hitboxes.color(); return c == -1 || v < 0.99f ? v : (c >> 16 & 255) / 255f; }
    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), ordinal = 2, argsOnly = true, require = 0)
    private static float bonth$g(float v) { int c = bonth.client.Hitboxes.color(); return c == -1 || v < 0.99f ? v : (c >> 8 & 255) / 255f; }
    @ModifyVariable(method = "renderHitbox", at = @At("HEAD"), ordinal = 3, argsOnly = true, require = 0)
    private static float bonth$b(float v) { int c = bonth.client.Hitboxes.color(); return c == -1 || v < 0.99f ? v : (c & 255) / 255f; }
}
