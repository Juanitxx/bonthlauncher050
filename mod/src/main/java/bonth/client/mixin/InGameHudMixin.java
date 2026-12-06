package bonth.client.mixin;

import bonth.client.Config;
import bonth.client.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mira personalizada. renderCrosshair cambia de parametros entre versiones; se prueban las dos formas y se aplica la que exista. */
@Mixin(InGameHud.class)
public class InGameHudMixin {
    @Inject(method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$crosshair(DrawContext c, RenderTickCounter tick, CallbackInfo ci) { draw(c, ci); }

    @Inject(method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;F)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$crosshairFloat(DrawContext c, float tick, CallbackInfo ci) { draw(c, ci); }

    @Inject(method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$crosshairOld(DrawContext c, CallbackInfo ci) { draw(c, ci); }

    @Inject(method = "renderCrosshair(Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$crosshair119(net.minecraft.client.util.math.MatrixStack m, CallbackInfo ci) { draw(bonth.client.Compat.ctx(m), ci); }
    private static void draw(DrawContext c, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Module.CROSSHAIR.on() || !mc.options.getPerspective().isFirstPerson()) return;
        bonth.client.Crosshair.draw(c, c.getScaledWindowWidth() / 2, c.getScaledWindowHeight() / 2, bonth.client.Crosshair.current(true));
        ci.cancel();
    }
}
