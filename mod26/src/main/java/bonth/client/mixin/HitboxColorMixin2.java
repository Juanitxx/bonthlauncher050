package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Hitbox (26.x): F3+B lo dibuja EntityHitboxDebugRenderer con "gizmos". La caja del cuerpo se crea con GizmoStyle.stroked(blanco):
 *  aqui se cambia ese blanco por el color elegido. La linea roja de los ojos y la flecha azul no se tocan. No cuesta FPS. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer")
public class HitboxColorMixin2 {
    @ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/gizmos/GizmoStyle;stroked(I)Lnet/minecraft/gizmos/GizmoStyle;"), index = 0, require = 0)
    private int bonth$color(int col) { return pick(col); }

    @ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/gizmos/GizmoStyle;stroked(IF)Lnet/minecraft/gizmos/GizmoStyle;"), index = 0, require = 0)
    private int bonth$color2(int col) { return pick(col); }

    private static int pick(int col) {
        int c = bonth.client.Hitboxes.color();
        if (c == -1 || (col & 0xFFFFFF) != 0xFFFFFF) return col;
        return (col & 0xFF000000) | c;
    }
}
