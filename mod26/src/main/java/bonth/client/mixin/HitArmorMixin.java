package bonth.client.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hit Color en la armadura: Minecraft dibuja la armadura sin el color del golpe (NO_OVERLAY). Con la opcion "armadura"
 *  del Hit Color se usa el mismo color que el cuerpo, asi todo el jugador se pinta (como el mod HitColor). */
@Pseudo
@Mixin(targets = {"net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer", "net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer"})
public class HitArmorMixin {
    @Redirect(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/OverlayTexture;NO_OVERLAY:I", opcode = Opcodes.GETSTATIC), require = 0)
    private static int bonth$armorOverlay() { return bonth.client.Pvp.armorOverlay(); }
}
