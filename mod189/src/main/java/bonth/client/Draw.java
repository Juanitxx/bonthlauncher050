package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Dibujo 2D (paneles redondeados, texto, items) con las herramientas de la 1.8.9. */
public final class Draw {
    public static final ResourceLocation LOGO = new ResourceLocation("bonthclient", "textures/gui/logo.png");
    public static final ResourceLocation BADGE = new ResourceLocation("bonthclient", "textures/gui/badge.png");
    /** Bonth+: la B con el hueco arriba a la derecha y el + que va en ese hueco (se pinta del color del mes). */
    public static final ResourceLocation BADGE_CUT = new ResourceLocation("bonthclient", "textures/gui/badge_cut.png");
    public static final ResourceLocation BADGE_PLUS = new ResourceLocation("bonthclient", "textures/gui/badge_plus.png");

    private Draw() {}

    private static Minecraft mc() { return Minecraft.getMinecraft(); }
    public static FontRenderer font() { return mc().fontRendererObj; }

    public static void fill(int x0, int y0, int x1, int y1, int color) { Gui.drawRect(x0, y0, x1, y1, color); }

    private static final java.util.HashMap<Integer, int[]> INSETS = new java.util.HashMap<Integer, int[]>();
    private static int[] insets(int r) {
        int[] a = INSETS.get(r);
        if (a != null) return a;
        a = new int[r];
        for (int i = 0; i < r; i++) { double d = r - i - 0.5; a[i] = r - (int) Math.round(Math.sqrt(r * r - d * d)); }
        INSETS.put(r, a);
        return a;
    }

    /** Rectangulo con esquinas redondeadas. */
    public static void round(int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        fill(x, y + r, x + w, y + h - r, color);
        if (r == 0) return;
        int[] in = insets(r);
        for (int i = 0; i < r; ) {
            int j = i;
            while (j + 1 < r && in[j + 1] == in[i]) j++;
            fill(x + in[i], y + i, x + w - in[i], y + j + 1, color);
            fill(x + in[i], y + h - j - 1, x + w - in[i], y + h - i, color);
            i = j + 1;
        }
    }

    public static void border(int x, int y, int w, int h, int color) {
        fill(x, y, x + w, y + 1, color);
        fill(x, y + h - 1, x + w, y + h, color);
        fill(x, y + 1, x + 1, y + h - 1, color);
        fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    public static void text(String s, int x, int y, int color) { font().drawString(Tr.t(s), x, y, color, Config.data.shadow); }
    public static void textShadow(String s, int x, int y, int color) { font().drawString(Tr.t(s), x, y, color, true); }
    public static int width(String s) { return font().getStringWidth(Tr.t(s)); }
    public static String trim(String s, int w) { return s == null ? "" : font().trimStringToWidth(Tr.t(s), w); }
    public static void center(String s, int cx, int y, int color) { textShadow(s, cx - width(s) / 2, y, color); }

    public static void scaledText(String s, int x, int y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        textShadow(s, 0, 0, color);
        GlStateManager.popMatrix();
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public static int alpha(int argb, int a) { return (a << 24) | (argb & 0xFFFFFF); }

    /** Item del inventario en pantalla (con su luz de GUI). */
    public static void item(ItemStack s, int x, int y, float scale) {
        if (s == null) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        // drawRect deja puesto el color del ultimo cuadro: sin esto los iconos salen teñidos
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableTexture2D();
        GlStateManager.enableRescaleNormal();
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        mc().getRenderItem().renderItemAndEffectIntoGUI(s, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepth();
        GlStateManager.popMatrix();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableBlend();
    }

    public static void itemOverlay(ItemStack s, int x, int y) {
        if (s == null) return;
        mc().getRenderItem().renderItemOverlays(font(), s, x, y);
        GlStateManager.disableLighting();
        GlStateManager.disableDepth();
    }

    /** Imagen completa estirada al rectangulo. */
    public static void image(ResourceLocation tex, int x, int y, int w, int h) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc().getTextureManager().bindTexture(tex);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, w, h, w, h);
    }

    /** Imagen pintada de un color (para el + de Bonth+). */
    public static void imageTint(ResourceLocation tex, int x, int y, int w, int h, int rgb) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f);
        mc().getTextureManager().bindTexture(tex);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, w, h, w, h);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** La B de Bonth, con el + de Bonth+ pegado arriba a la derecha si tiene meses. */
    public static void badge(int x, int y, int size, int plusMonths) {
        if (plusMonths <= 0) { image(BADGE, x, y, size, size); return; }
        image(BADGE_CUT, x, y, size, size);
        imageTint(BADGE_PLUS, x, y, size, size, Plus.color(plusMonths));
    }

    public static void logo(int x, int y, int size) { image(LOGO, x, y, size, size); }

    public static final ResourceLocation BG = new ResourceLocation("bonthclient", "textures/gui/background.png");
    /** Fondo de Bonth (la misma imagen de las otras versiones), recortado para llenar la pantalla. */
    public static void background(int w, int h) {
        fill(0, 0, w, h, 0xFF0B0D12);
        float ar = w / (float) h;
        int rw = 1280, rh = 720;
        float u = 0, v = 0;
        if (ar > 16f / 9f) { rh = Math.max(1, (int) (1280 / ar)); v = (720 - rh) / 2f; }
        else { rw = Math.max(1, (int) (720 * ar)); u = (1280 - rw) / 2f; }
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc().getTextureManager().bindTexture(BG);
        Gui.drawScaledCustomSizeModalRect(0, 0, u, v, rw, rh, w, h, 1280, 720);
        fill(0, 0, w, h, 0x55000000);
    }

    /** Nieve ligera animada. */
    /** Tema de navidad (nieve en el menu y la pantalla de carga): cambia a true en diciembre. */
    public static boolean XMAS = false;
    public static void snow(int w, int h) {
        if (!XMAS) return;
        double t = System.currentTimeMillis() / 1000.0;
        for (int i = 0; i < 60; i++) {
            double seed = (i * 7919L % 1000) / 1000.0, seed2 = (i * 104729L % 1000) / 1000.0;
            double speed = 8 + seed2 * 14;
            int x = (int) (((seed * w + Math.sin(t * 0.6 + i) * 8) % w + w) % w);
            int y = (int) ((seed2 * h + t * speed) % (h + 6)) - 3;
            int s = i % 5 == 0 ? 2 : 1;
            fill(x, y, x + s, y + s, 0xB0FFFFFF);
        }
    }

    /** Linea de grosor t pixeles. */
    public static void line(double x0, double y0, double x1, double y1, float t, int color) {
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GL11.glLineWidth(t);
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        Tessellator ts = Tessellator.getInstance();
        WorldRenderer wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        int a = (color >>> 24) & 255, r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
        wr.pos(x0, y0, 0).color(r, g, b, a).endVertex();
        wr.pos(x1, y1, 0).color(r, g, b, a).endVertex();
        ts.draw();
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        GlStateManager.enableTexture2D();
    }

    /** Recorte (scissor) en coordenadas de la GUI. */
    public static void scissor(int x0, int y0, int x1, int y1) {
        ScaledResolution sr = new ScaledResolution(mc());
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x0 * f, (sr.getScaledHeight() - y1) * f, Math.max(0, (x1 - x0) * f), Math.max(0, (y1 - y0) * f));
    }

    public static void noScissor() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

    /** Cabeza del jugador (cara + capa del sombrero) desde su skin. */
    public static void head(ResourceLocation skin, int x, int y, int size) {
        GlStateManager.enableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        mc().getTextureManager().bindTexture(skin);
        Gui.drawScaledCustomSizeModalRect(x, y, 8, 8, 8, 8, size, size, 64, 64);
        Gui.drawScaledCustomSizeModalRect(x, y, 40, 8, 8, 8, size, size, 64, 64);
    }

    /** Marco de los menus de Bonth: sombra suave, borde fino, panel y un brillo del color del cliente arriba. */
    public static void frame(int w, int h, int r, int bg, int accent) {
        round(-7, -6, w + 14, h + 14, r + 6, 0x22000000);
        round(-3, -2, w + 6, h + 6, r + 3, 0x38000000);
        round(-1, -1, w + 2, h + 2, r + 1, 0x24FFFFFF);
        round(0, 0, w, h, r, bg);
        int rgb = accent & 0xFFFFFF;
        for (int i = 0; i < 12; i++) {
            int a = (int) (0x30 * (1 - i / 12.0));
            fill(i < 3 ? r - i * 2 : 1, 1 + i * 4, i < 3 ? w - r + i * 2 : w - 1, 5 + i * 4, (a << 24) | rgb);
        }
        fill(r, 0, w - r, 1, 0x30FFFFFF);
    }
}
