package bonth.client.mixin;

import bonth.client.Compat;
import bonth.client.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fuera de un mundo, todas las pantallas (un jugador, multijugador, opciones...) usan el fondo de Bonth en lugar del de tierra o panorama.
 * renderBackground cambia de parametros entre versiones: hay un gancho por forma y solo se aplica el que exista.
 */
@Mixin(Screen.class)
public class ScreenBackgroundMixin {
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/DrawContext;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$bgNew(DrawContext c, int mx, int my, float d, CallbackInfo ci) { paint(c, ci); }
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/DrawContext;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$bgOld(DrawContext c, CallbackInfo ci) { paint(c, ci); }
    @Inject(method = "renderBackground(Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$bg119(MatrixStack m, CallbackInfo ci) { paint(Compat.ctx(m), ci); }
    @Inject(method = "renderBackground(Lnet/minecraft/client/util/math/MatrixStack;I)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void bonth$bg119i(MatrixStack m, int off, CallbackInfo ci) { paint(Compat.ctx(m), ci); }

    private static void paint(DrawContext c, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (c == null || mc.world != null) return;
        try {
            Draw.background(c, c.getScaledWindowWidth(), c.getScaledWindowHeight());
            ci.cancel();
        } catch (Throwable ignored) { }
    }
}
