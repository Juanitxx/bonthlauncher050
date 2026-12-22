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
        bonth.client.Pvp.fpScale = 0f;
        try {
            if (item == null || item.isEmpty() || pose == null) return;
            Module m = item.is(Items.SHIELD) ? Module.SHIELDSIZE : Module.ITEMSIZE;
            if (!m.on()) return;
            float s = (float) m.num("size");
            if (Math.abs(s - 1f) < 0.01f) return;
            bonth.client.Pvp.fpScale = s; // se aplica justo antes de dibujar el item: crece o se achica en su sitio, sin moverse
        } catch (Throwable ignored) { }
    }

    private boolean bonth$pushed;
    @Inject(method = "renderItem", at = @At("HEAD"), require = 0)
    private void bonth$scaleItem(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        float s = bonth.client.Pvp.fpScale;
        if (s <= 0f || pose == null) return;
        pose.pushPose(); pose.scale(s, s, s); bonth$pushed = true;
    }
    @Inject(method = "renderItem", at = @At("RETURN"), require = 0)
    private void bonth$unscaleItem(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        if (bonth$pushed && pose != null) { pose.popPose(); bonth$pushed = false; }
    }
    @Inject(method = "renderArmWithItem", at = @At("RETURN"), require = 0)
    private void bonth$clear(CallbackInfo ci) { bonth.client.Pvp.fpScale = 0f; }
}
