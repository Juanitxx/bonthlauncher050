package bonth.client.mixin;

import bonth.client.Bonth;
import net.minecraft.client.util.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** El titulo de la ventana dice "Bonth Launcher". */
@Mixin(Window.class)
public class WindowMixin {
    @ModifyVariable(method = "setTitle", at = @At("HEAD"), argsOnly = true)
    private String bonth$title(String title) {
        return Bonth.windowTitle(title);
    }
}
