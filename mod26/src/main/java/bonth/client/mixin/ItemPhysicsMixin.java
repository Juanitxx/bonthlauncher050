package bonth.client.mixin;

import bonth.client.ItemPhysics;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Item Physics: se tocan solo dos llamadas del render de los objetos tirados (pedir el giro y aplicarlo).
 *  Si una 26.x las cambia, simplemente no hace nada (require = 0). */
@Mixin(targets = "net.minecraft.client.renderer.entity.ItemEntityRenderer")
public class ItemPhysicsMixin {
    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"), require = 0)
    private float bonth$spin(float age, float off, Operation<Float> op) { float v = op.call(age, off); ItemPhysics.spin(age, off); return v; }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionfc;)V", ordinal = 0), require = 0)
    private void bonth$rotC(PoseStack m, Quaternionfc q, Operation<Void> op) { if (!ItemPhysics.rotate(m)) op.call(m, q); }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V", ordinal = 0), require = 0)
    private void bonth$rotF(PoseStack m, Quaternionf q, Operation<Void> op) { if (!ItemPhysics.rotate(m)) op.call(m, q); }

    // 26.3+: PoseStack ya no recibe cuaterniones, el giro llega como matriz
    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Matrix4fc;)V", ordinal = 0), require = 0)
    private void bonth$rotM(PoseStack m, Matrix4fc q, Operation<Void> op) { if (!ItemPhysics.rotate(m)) op.call(m, q); }
}
