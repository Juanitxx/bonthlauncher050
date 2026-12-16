package bonth.client.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Chat infinito: Minecraft borra los mensajes viejos al pasar de 100; con el mod se guardan (hasta 100 000). */
@Mixin(ChatHud.class)
public class ChatLimitMixin {
    @ModifyConstant(method = {"addMessage", "addVisibleMessage", "addToMessageHistory"}, constant = @Constant(intValue = 100), require = 0)
    private int bonth$limit(int max) { return bonth.client.Pvp.chatLimit(max); }
}
