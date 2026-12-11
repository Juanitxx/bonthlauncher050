package bonth.client.mixin;

import bonth.client.ItemPhysics;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

/** Item Physics. El render de los objetos tirados cambia entre versiones, asi que se tocan solo dos llamadas que existen en todas:
 *  donde pide el giro (para saber que objeto es) y donde lo aplica. Si una version no las tiene, simplemente no hace nada. */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    // 1.19.4 - 1.21.1: giro del propio objeto
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/ItemEntity;getRotation(F)F"), require = 0)
    private float bonth$spinOld(ItemEntity e, float tickDelta, Operation<Float> op) { float v = op.call(e, tickDelta); ItemPhysics.spin(e, tickDelta); return v; }

    // 1.21.2+: giro calculado con la edad y el desfase del estado de render
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/ItemEntity;getRotation(FF)F"), require = 0)
    private float bonth$spinNew(float age, float off, Operation<Float> op) { float v = op.call(age, off); ItemPhysics.spin(age, off); return v; }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V", ordinal = 0), require = 0)
    private void bonth$rotate(MatrixStack m, Quaternionf q, Operation<Void> op) { if (!ItemPhysics.rotate(m)) op.call(m, q); }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionfc;)V", ordinal = 0), require = 0)
    private void bonth$rotateC(MatrixStack m, Quaternionfc q, Operation<Void> op) { if (!ItemPhysics.rotate(m)) op.call(m, q); }
}
