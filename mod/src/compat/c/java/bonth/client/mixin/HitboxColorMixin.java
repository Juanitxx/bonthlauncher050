package bonth.client.mixin;

import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Hitbox (1.21.11): desde esta version F3+B lo dibuja EntityHitboxDebugRenderer con "gizmos". La caja del cuerpo se crea con
 *  DrawStyle.stroked(blanco): aqui se cambia ese blanco por el color elegido. La linea roja de los ojos y la flecha azul van
 *  con otros colores y no se tocan. Es el mismo dibujo de Minecraft: no cuesta FPS. */
@Mixin(EntityHitboxDebugRenderer.class)
public class HitboxColorMixin {
    @ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/DrawStyle;stroked(I)Lnet/minecraft/client/render/DrawStyle;"), index = 0, require = 0)
    private int bonth$color(int col) { return pick(col); }

    @ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/DrawStyle;stroked(IF)Lnet/minecraft/client/render/DrawStyle;"), index = 0, require = 0)
    private int bonth$color2(int col) { return pick(col); }

    private static int pick(int col) {
        int c = bonth.client.Hitboxes.color();
        if (c == -1 || (col & 0xFFFFFF) != 0xFFFFFF) return col;
        return (col & 0xFF000000) | c;
    }
}
