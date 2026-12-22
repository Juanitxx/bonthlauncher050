package bonth.client.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hit Color en la armadura: Minecraft dibuja la armadura sin el color del golpe (DEFAULT_UV). Con la opcion "armadura"
 *  del Hit Color se usa el mismo color que el cuerpo, asi todo el jugador se pinta (como el mod HitColor).
 *  Hasta 1.21.3 la dibuja ArmorFeatureRenderer; desde 1.21.4 EquipmentRenderer. */
@Pseudo
@Mixin(targets = {"net.minecraft.client.render.entity.feature.ArmorFeatureRenderer", "net.minecraft.client.render.entity.equipment.EquipmentRenderer"})
public class HitArmorMixin {
    @Redirect(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/render/OverlayTexture;DEFAULT_UV:I", opcode = Opcodes.GETSTATIC), require = 0)
    private static int bonth$armorOverlay() { return bonth.client.Pvp.armorOverlay(); }
}
