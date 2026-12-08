package bonth.client.mixin;

import bonth.client.Hooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** El titulo de la ventana dice "Bonth Client". */
@Mixin(targets = "com.mojang.blaze3d.platform.Window")
public class WindowMixin {
    @ModifyVariable(method = "setTitle(Ljava/lang/String;)V", at = @At("HEAD"), argsOnly = true, require = 0)
    private String bonth$title(String title) {
        Hooks.hit("window");
        return title == null ? "Bonth Client" : title.contains("Bonth Client") ? title : title.replaceFirst("^Minecraft\\*?", "Minecraft") + " - Bonth Client";
    }
}
