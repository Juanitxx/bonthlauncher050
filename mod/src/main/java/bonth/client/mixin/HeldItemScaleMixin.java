package bonth.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Size: el item de la mano (o la otra mano) se escala sobre su propio centro justo antes de dibujarse, asi solo cambia
 *  de tamano y no se mueve de lugar (antes se escalaba todo hacia un punto fijo y el item se corria). */
@Mixin(HeldItemRenderer.class)
public class HeldItemScaleMixin {
    @Unique private boolean bonth$pushed;

    @Inject(method = "renderItem", at = @At("HEAD"), require = 0)
    private void bonth$scale(CallbackInfo ci, @Local(argsOnly = true) MatrixStack m) {
        float s = bonth.client.Pvp.fpScale;
        if (s <= 0f || m == null) return;
        m.push(); m.scale(s, s, s); bonth$pushed = true;
    }

    @Inject(method = "renderItem", at = @At("RETURN"), require = 0)
    private void bonth$unscale(CallbackInfo ci, @Local(argsOnly = true) MatrixStack m) {
        if (bonth$pushed && m != null) { m.pop(); bonth$pushed = false; }
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"), require = 0)
    private void bonth$clear(CallbackInfo ci) { bonth.client.Pvp.fpScale = 0f; }
}
