package bonth.client.mixin;

import bonth.client.BonthTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Cambia el menu principal de Minecraft por el de Bonth. */
@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen bonth$title(Screen screen) {
        return screen instanceof TitleScreen && !bonth.client.Bonth.titleFailed ? new BonthTitleScreen() : screen;
    }
}
