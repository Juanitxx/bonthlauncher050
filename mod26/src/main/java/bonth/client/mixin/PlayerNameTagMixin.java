package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B de Bonth sobre la cabeza de los jugadores: Player tiene su propio getDisplayName (con el equipo del servidor)
 * que no pasa por el de Entity, asi que sin esto la B solo salia en el tab.
 */
@Mixin(Player.class)
public abstract class PlayerNameTagMixin {
    @Inject(method = "getDisplayName()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$playerBadge(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        if (!(self instanceof net.minecraft.client.player.AbstractClientPlayer)) return;
        try {
            Component base = cir.getReturnValue();
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (self == mc.player && bonth.client.Module.OWNTAG.on()) {
                Component tab = bonth.client.Pvp.ownTagText(mc);
                if (tab != null && !bonth.client.V264.str(tab).isBlank()) base = Badge.hide(tab);
            }
            cir.setReturnValue(Badge.add(bonth.client.V264.str(self.getName()), base));
        } catch (Throwable ignored) { }
    }
}
