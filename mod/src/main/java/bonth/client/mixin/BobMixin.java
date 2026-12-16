package bonth.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Guarda el balanceo de la camara al caminar (view bobbing) de este cuadro, para que el Block Overlay y los waypoints
 *  se muevan junto con el mundo y no "floten" encima. */
@Mixin(GameRenderer.class)
public class BobMixin {
    @Inject(method = "bobView", at = @At("HEAD"), require = 0)
    private void bonth$bob0(CallbackInfo ci, @Local(argsOnly = true) MatrixStack m) { if (m != null) bonth.client.Waypoints.bobStart(m.peek().getPositionMatrix()); }

    @Inject(method = "bobView", at = @At("TAIL"), require = 0)
    private void bonth$bob1(CallbackInfo ci, @Local(argsOnly = true) MatrixStack m) { if (m != null) bonth.client.Waypoints.bobEnd(m.peek().getPositionMatrix()); }
}
