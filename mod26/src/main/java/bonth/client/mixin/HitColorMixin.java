package bonth.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Hit Color: cambia el rojo con el que Minecraft pinta a quien recibe un golpe (textura overlay, color ARGB 0xB2FF0000). */
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.texture.OverlayTexture")
public class HitColorMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = -1291911168), require = 0)
    private int bonth$argb(int c) { return bonth.client.Pvp.hitColor(c, false); }

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = -1308622593), require = 0)
    private int bonth$abgr(int c) { return bonth.client.Pvp.hitColor(c, true); }
}
