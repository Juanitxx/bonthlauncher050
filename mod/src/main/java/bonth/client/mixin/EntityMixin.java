package bonth.client.mixin;

import bonth.client.FreeLook;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void bonth$freelook(double dx, double dy, CallbackInfo ci) {
        if (FreeLook.active && (Object) this == MinecraftClient.getInstance().player) {
            FreeLook.turn(dx, dy);
            ci.cancel();
        }
    }

    // Respaldo del freelook: cuando la camara le pregunta su rotacion al jugador, se le da la del freelook (el resto del juego sigue viendo la real).
    @Inject(method = "getYaw(F)F", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$camYaw(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (FreeLook.active && (Object) this == MinecraftClient.getInstance().player && FreeLook.fromCamera()) { cir.setReturnValue(FreeLook.yaw); FreeLook.camHits++; }
    }

    @Inject(method = "getPitch(F)F", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$camPitch(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (FreeLook.active && (Object) this == MinecraftClient.getInstance().player && FreeLook.fromCamera()) cir.setReturnValue(FreeLook.pitch);
    }
}
