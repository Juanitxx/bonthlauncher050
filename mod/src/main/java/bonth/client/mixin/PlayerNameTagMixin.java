package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B de Bonth sobre la cabeza de los jugadores: PlayerEntity tiene su propio getDisplayName (con el equipo del servidor)
 * que no pasa por el de Entity, asi que sin esto la B solo salia en el tab.
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerNameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$playerBadge(CallbackInfoReturnable<Text> cir) {
        if (!(((Object) this) instanceof net.minecraft.client.network.AbstractClientPlayerEntity)) return;
        try {
            Text base = cir.getReturnValue();
            net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
            if ((Object) this == mc.player && bonth.client.Module.OWNTAG.on()) {
                Text tab = bonth.client.Pvp.ownTagText(mc);
                if (tab != null && !tab.getString().isBlank()) base = Badge.hide(tab);
            }
            cir.setReturnValue(Badge.add(((PlayerEntity) (Object) this).getName().getString(), base));
        } catch (Throwable ignored) { }
    }
}
