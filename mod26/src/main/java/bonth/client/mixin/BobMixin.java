package bonth.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Guarda el balanceo de la camara al caminar (view bobbing) de este cuadro, para que el Block Overlay y los waypoints
 *  se muevan junto con el mundo. */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer")
public class BobMixin {
    @Inject(method = "bobView", at = @At("HEAD"), require = 0)
    private void bonth$bob0(CallbackInfo ci, @Local(argsOnly = true) PoseStack m) { if (m != null) bonth.client.Waypoints.bobStart(m.last().pose()); }

    @Inject(method = "bobView", at = @At("TAIL"), require = 0)
    private void bonth$bob1(CallbackInfo ci, @Local(argsOnly = true) PoseStack m) { if (m != null) bonth.client.Waypoints.bobEnd(m.last().pose()); }
}
