package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class NameTagMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void bonth$badge(CallbackInfoReturnable<Text> cir) {
        if (((Object) this) instanceof net.minecraft.entity.decoration.ArmorStandEntity) {   // cartel del servidor (TAB y parecidos)
            try { cir.setReturnValue(Badge.holo((Entity) (Object) this, cir.getReturnValue())); } catch (Throwable ignored) { }
            return;
        }
        if (!(((Object) this) instanceof net.minecraft.client.network.AbstractClientPlayerEntity)) return;
        Text base = cir.getReturnValue();
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        // Nametag propio: si el servidor te da un nombre en el tab (con tu rango), se usa ese, como lo ven los demas
        if ((Object) this == mc.player && bonth.client.Module.OWNTAG.on()) {
            Text tab = bonth.client.Pvp.ownTagText(mc);
            if (tab != null && !tab.getString().isBlank()) base = Badge.hide(tab);
        }
        cir.setReturnValue(Badge.add(((Entity) (Object) this).getName().getString(), base));
    }
}
