package bonth.client.mixin;

import bonth.client.Module;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item Size y tamano del escudo en primera persona (26.x). Se piden solo los parametros que hacen falta (@Local). */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.ItemInHandRenderer")
public class ItemSizeMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), require = 0)
    private void bonth$size(CallbackInfo ci, @Local(argsOnly = true) AbstractClientPlayer player, @Local(argsOnly = true) InteractionHand hand,
                            @Local(argsOnly = true) ItemStack item, @Local(argsOnly = true) PoseStack pose) {
        try {
            if (item == null || item.isEmpty() || pose == null) return;
            Module m = item.is(Items.SHIELD) ? Module.SHIELDSIZE : Module.ITEMSIZE;
            if (!m.on()) return;
            float s = (float) m.num("size");
            if (Math.abs(s - 1f) < 0.01f) return;
            float side = (hand == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT) ? 1f : -1f;
            float px = 0.56f * side, py = -0.52f, pz = -0.72f;
            pose.translate(px, py, pz);
            pose.scale(s, s, s);
            pose.translate(-px, -py, -pz);
        } catch (Throwable ignored) { }
    }
}
