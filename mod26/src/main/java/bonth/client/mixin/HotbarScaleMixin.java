package bonth.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI Scale: la barra de items mas grande o mas chica, crece desde el centro de abajo. */
@Pseudo
@Mixin(targets = {"net.minecraft.client.gui.Gui", "net.minecraft.client.gui.Hud"})
public class HotbarScaleMixin {
    @Unique private boolean bonth$pushed;

    @Inject(method = {"renderItemHotbar", "extractItemHotbar"}, at = @At("HEAD"), require = 0)
    private void bonth$start(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor c) {
        bonth$pushed = false;
        float s = bonth.client.Pvp.hotbarScale();
        if (c == null || Math.abs(s - 1f) < 0.01f) return;
        bonth.client.Compat.push(c, c.guiWidth() / 2f * (1 - s), c.guiHeight() * (1 - s), s);
        bonth$pushed = true;
    }

    @Inject(method = {"renderItemHotbar", "extractItemHotbar"}, at = @At("RETURN"), require = 0)
    private void bonth$end(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor c) {
        if (bonth$pushed && c != null) bonth.client.Compat.pop(c);
        bonth$pushed = false;
    }
}
