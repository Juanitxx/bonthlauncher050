package bonth.client.mixin;

import bonth.client.Module;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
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

/** Tamano del escudo en primera persona: se escala alrededor del punto donde la mano lo sostiene. */
@Mixin(HeldItemRenderer.class)
public class ShieldMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), require = 0)
    private void bonth$shield(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (item == null || item.isEmpty()) return;
        // Escudo: su propio tamano (Tamano del escudo). Lo demas: Item Size.
        boolean shield = item.isOf(Items.SHIELD);
        Module m = shield ? Module.SHIELDSIZE : Module.ITEMSIZE;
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
