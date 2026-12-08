package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class TabMixin {
    @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
    private void bonth$badge(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
        cir.setReturnValue(Badge.add(bonth.client.Compat.profileName(entry), Badge.hide(cir.getReturnValue())));
    }
}
