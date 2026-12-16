package bonth.client.mixin;

import net.minecraft.client.render.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Hit Color: cambia el rojo con el que Minecraft pinta a quien recibe un golpe. Hasta 1.21.1 el color va en formato ABGR
 *  (0xB20000FF) y desde 1.21.2 en ARGB (0xB2FF0000): se cambia el que exista. */
@Mixin(OverlayTexture.class)
public class HitColorMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = -1308622593), require = 0)
    private int bonth$abgr(int c) { return bonth.client.Pvp.hitColor(c, true); }

    @ModifyConstant(method = "<init>", constant = @Constant(intValue = -1291911168), require = 0)
    private int bonth$argb(int c) { return bonth.client.Pvp.hitColor(c, false); }
}
