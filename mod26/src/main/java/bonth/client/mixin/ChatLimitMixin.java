package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Chat infinito: Minecraft borra los mensajes viejos al pasar de 100; con el mod se guardan. */
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent")
public class ChatLimitMixin {
    @ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue", "addRecentChat", "addMessage"}, constant = @Constant(intValue = 100), require = 0)
    private int bonth$limit(int max) { return bonth.client.Pvp.chatLimit(max); }
}
