package bonth.client.mixin;

import bonth.client.Bonth;
import bonth.client.Module;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom y sin sacudida al recibir dano. getFov devuelve double hasta 1.21.1 y float desde 1.21.2: hay un gancho para cada uno y solo el que existe se aplica. */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov(Lnet/minecraft/client/render/Camera;FZ)D", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$zoomD(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Double> cir) {
        if (!changing) return;
        cir.setReturnValue(bonth.client.Pvp.fov(cir.getReturnValue()));
        if (Module.ZOOM.on()) {
            double f = bonth.client.Zoom.factor(Bonth.zoomKey.isPressed());
            if (f > 1.001) cir.setReturnValue(cir.getReturnValue() / f);
        }
        bonth.client.Waypoints.fov = cir.getReturnValue();
    }

    @Inject(method = "getFov(Lnet/minecraft/client/render/Camera;FZ)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void bonth$zoomF(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (!changing) return;
        cir.setReturnValue((float) bonth.client.Pvp.fov(cir.getReturnValue()));
        if (Module.ZOOM.on()) {
            double f = bonth.client.Zoom.factor(Bonth.zoomKey.isPressed());
            if (f > 1.001) cir.setReturnValue((float) (cir.getReturnValue() / f));
        }
        bonth.client.Waypoints.fov = cir.getReturnValue();
    }

    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$hurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        if (Module.HURTCAM.on()) ci.cancel();
    }
}
