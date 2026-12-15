package bonth.client.mixin;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Hitbox: pinta la caja blanca de F3+B del color elegido. La linea roja de los ojos, la flecha azul y las partes del dragon no se tocan.
 *  Es el mismo dibujo de Minecraft, solo cambia el color: no cuesta FPS. */
@Mixin(EntityRenderDispatcher.class)
public class HitboxColorMixin {
    @ModifyArgs(method = "renderHitbox", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/render/WorldRenderer;drawBox(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumer;Lnet/minecraft/util/math/Box;FFFF)V"), require = 0)
    private static void bonth$color(Args a) {
        int c = bonth.client.Hitboxes.color();
        if (c == -1) return;
        float r = a.get(3), g = a.get(4), b = a.get(5);
        if (r < 0.99f || g < 0.99f || b < 0.99f) return;
        a.set(3, (c >> 16 & 255) / 255f); a.set(4, (c >> 8 & 255) / 255f); a.set(5, (c & 255) / 255f);
    }
}
