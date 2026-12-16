package bonth.client.mixin;

import bonth.client.Module;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Size y tamano del escudo en primera persona (1.21.9+). Desde 1.21.9 el metodo cambio de parametros,
 *  asi que se piden solo los que hacen falta (@Local) y funciona aunque cambien los demas. */
@Mixin(HeldItemRenderer.class)
public class ShieldMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), require = 0)
    private void bonth$size(CallbackInfo ci, @Local(argsOnly = true) AbstractClientPlayerEntity player, @Local(argsOnly = true) Hand hand,
                            @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) MatrixStack matrices) {
        if (item == null || item.isEmpty() || matrices == null) return;
        Module m = item.isOf(Items.SHIELD) ? Module.SHIELDSIZE : Module.ITEMSIZE;
        if (!m.on()) return;
        float s = (float) m.num("size");
        if (Math.abs(s - 1f) < 0.01f) return;
        float side = (hand == Hand.MAIN_HAND) == (player.getMainArm() == Arm.RIGHT) ? 1f : -1f;
        double px = 0.56 * side, py = -0.52, pz = -0.72;
        matrices.translate(px, py, pz);
        matrices.scale(s, s, s);
        matrices.translate(-px, -py, -pz);
    }
}
