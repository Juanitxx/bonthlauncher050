package bonth.client.mixin;

import bonth.client.Badge;
import bonth.client.Hooks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Insignia B y Nick Hider sobre la cabeza de los jugadores. */
@Mixin(Entity.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName()Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$badge(CallbackInfoReturnable<Component> cir) {
        Entity self = (Entity) (Object) this;
        if (self instanceof net.minecraft.world.entity.decoration.ArmorStand) {   // cartel del servidor (TAB y parecidos)
            try { cir.setReturnValue(Badge.holo(self, cir.getReturnValue())); } catch (Throwable ignored) { }
            return;
        }
        if (!(self instanceof net.minecraft.client.player.AbstractClientPlayer)) return;
        try {
            Hooks.hit("nametag");
            Component base = cir.getReturnValue();
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            // Nametag propio: si el servidor te da un nombre en el tab (con tu rango), se usa ese, como lo ven los demas
            if (self == mc.player && bonth.client.Module.OWNTAG.on()) {
                Component tab = bonth.client.Pvp.ownTagText(mc);
                if (tab != null && !bonth.client.V264.str(tab).isBlank()) base = Badge.hide(tab);
            }
            cir.setReturnValue(Badge.add(bonth.client.V264.str(self.getName()), base));
        } catch (Throwable t) { }
    }
}
