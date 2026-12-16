package bonth.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI Scale: la barra de items mas grande o mas chica, crece desde el centro de abajo de la pantalla. */
@Mixin(InGameHud.class)
public class HotbarScaleMixin {
    private boolean bonth$pushed;

    @Inject(method = "renderHotbar", at = @At("HEAD"), require = 0)
    private void bonth$start(CallbackInfo ci, @Local(argsOnly = true) DrawContext c) {
        bonth$pushed = false;
        float s = bonth.client.Pvp.hotbarScale();
        if (c == null || Math.abs(s - 1f) < 0.01f) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        bonth.client.Compat.push(c, w / 2f * (1 - s), h * (1 - s), s);
        bonth$pushed = true;
    }

    @Inject(method = "renderHotbar", at = @At("RETURN"), require = 0)
    private void bonth$end(CallbackInfo ci, @Local(argsOnly = true) DrawContext c) {
        if (bonth$pushed && c != null) bonth.client.Compat.pop(c);
        bonth$pushed = false;
    }
}
