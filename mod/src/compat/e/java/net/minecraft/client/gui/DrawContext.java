package net.minecraft.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Minecraft 1.19 no tiene DrawContext (se dibuja con MatrixStack y DrawableHelper).
 * Esta clase ocupa su lugar y ofrece los mismos metodos que usa el resto del mod, para no reescribir las pantallas.
 */
public class DrawContext {
    private final MatrixStack matrices;

    public DrawContext(MatrixStack matrices) { this.matrices = matrices; }

    public MatrixStack getMatrices() { return matrices; }
    public int getScaledWindowWidth() { return MinecraftClient.getInstance().getWindow().getScaledWidth(); }
    public int getScaledWindowHeight() { return MinecraftClient.getInstance().getWindow().getScaledHeight(); }

    public void fill(int x1, int y1, int x2, int y2, int color) { DrawableHelper.fill(matrices, x1, y1, x2, y2, color); }

    public int drawText(TextRenderer tr, String text, int x, int y, int color, boolean shadow) {
        return shadow ? tr.drawWithShadow(matrices, text, (float) x, (float) y, color) : tr.draw(matrices, text, (float) x, (float) y, color);
    }

    public int drawText(TextRenderer tr, Text text, int x, int y, int color, boolean shadow) {
        return shadow ? tr.drawWithShadow(matrices, text, (float) x, (float) y, color) : tr.draw(matrices, text, (float) x, (float) y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer tr, String text, int cx, int y, int color) {
        DrawableHelper.drawCenteredTextWithShadow(matrices, tr, text, cx, y, color);
    }

    public void drawTexture(Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        DrawableHelper.drawTexture(matrices, x, y, w, h, u, v, rw, rh, tw, th);
    }

    public void drawItem(ItemStack stack, int x, int y) { MinecraftClient.getInstance().getItemRenderer().renderInGui(matrices, stack, x, y); }

    public void drawItemInSlot(TextRenderer tr, ItemStack stack, int x, int y) { MinecraftClient.getInstance().getItemRenderer().renderGuiItemOverlay(matrices, tr, stack, x, y); }

    /** Coordenadas de la interfaz (origen arriba a la izquierda) -> pixeles de ventana (origen abajo). */
    public void enableScissor(int x1, int y1, int x2, int y2) {
        Window w = MinecraftClient.getInstance().getWindow();
        double s = w.getScaleFactor();
        RenderSystem.enableScissor((int) (x1 * s), (int) (w.getFramebufferHeight() - y2 * s), Math.max(0, (int) ((x2 - x1) * s)), Math.max(0, (int) ((y2 - y1) * s)));
    }

    public void disableScissor() { RenderSystem.disableScissor(); }
}
