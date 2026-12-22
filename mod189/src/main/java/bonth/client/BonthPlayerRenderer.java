package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerCape;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;
import java.util.Iterator;

/** El render del jugador de Minecraft con lo de Bonth: emotes, cosmeticos, capa de Bonth y la B al lado del nombre. */
public class BonthPlayerRenderer extends RenderPlayer {
    private static final String PAD = "   "; // espacio para la B a la izquierda del nombre

    public BonthPlayerRenderer(RenderManager rm, boolean slim) {
        super(rm, slim);
        this.mainModel = new BonthModel(0f, slim);
        LayerCape vanillaCape = null;
        Iterator<LayerRenderer<AbstractClientPlayer>> it = this.layerRenderers.iterator();
        while (it.hasNext()) {
            LayerRenderer<AbstractClientPlayer> l = it.next();
            if (l instanceof LayerCape) { vanillaCape = (LayerCape) l; it.remove(); }
            else if ((Object) l instanceof LayerCustomHead) it.remove(); // se vuelve a crear con la cabeza del modelo nuevo
            else if ((Object) l instanceof net.minecraft.client.renderer.entity.layers.LayerBipedArmor) it.remove(); // se vuelve a poner abajo (armadura roja de 1.7)
        }
        // Animaciones 1.7: la armadura tambien se pone roja al recibir un golpe (en 1.8 solo el cuerpo)
        this.addLayer(new net.minecraft.client.renderer.entity.layers.LayerBipedArmor(this) {
            @Override public boolean shouldCombineTextures() { return (Module.HITCOLOR.on() && Module.HITCOLOR.flag("armor")) || (Module.ANIM17.on() && Module.ANIM17.flag("armor")); }
        });
        this.addLayer(new LayerCustomHead(getMainModel().bipedHead));
        this.addLayer(new CapeLayer(vanillaCape));
        this.addLayer(new CosmeticLayer());
    }

    @Override public ModelPlayer getMainModel() { return (ModelPlayer) super.getMainModel(); }

    /** Capa de Minecraft/OptiFine solo si no lleva una capa de Bonth (si no, se verian las dos juntas). */
    private class CapeLayer implements LayerRenderer<AbstractClientPlayer> {
        private final LayerCape vanilla;
        CapeLayer(LayerCape vanilla) { this.vanilla = vanilla; }
        @Override public void doRenderLayer(AbstractClientPlayer p, float a, float b, float pt, float c, float d, float e, float scale) {
            Look look = Looks.accessories(p);
            if (look != null && look.hasCape()) return;
            if (vanilla != null) vanilla.doRenderLayer(p, a, b, pt, c, d, e, scale);
        }
        @Override public boolean shouldCombineTextures() { return false; }
    }

    private class CosmeticLayer implements LayerRenderer<AbstractClientPlayer> {
        @Override public void doRenderLayer(AbstractClientPlayer p, float a, float b, float pt, float c, float d, float e, float scale) {
            try { CosmeticsRender.draw(getMainModel(), p, Looks.accessories(p), pt); } catch (Throwable t) { fail(t); }
        }
        @Override public boolean shouldCombineTextures() { return false; }
    }

    /** Nametag propio: tu nombre sobre tu cabeza en tercera persona. */
    @Override
    protected boolean canRenderName(AbstractClientPlayer e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e == mc.thePlayer && Module.OWNTAG.on() && mc.gameSettings.thirdPersonView != 0 && !e.isInvisible() && Minecraft.isGuiEnabled() && !Pvp.serverTag) return true;
        return super.canRenderName(e);
    }

    /** Hit Color: el color con el que se pinta un jugador al recibir un golpe (en Minecraft siempre es rojo). */
    @Override
    protected boolean setBrightness(AbstractClientPlayer e, float pt, boolean combine) {
        boolean r = super.setBrightness(e, pt, combine);
        if (r && Module.HITCOLOR.on() && (e.hurtTime > 0 || e.deathTime > 0)) {
            int col = Config.pick(Module.HITCOLOR.num("color"));
            GlStateManager.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit);
            this.brightnessBuffer.position(0);
            this.brightnessBuffer.put((col >> 16 & 255) / 255f);
            this.brightnessBuffer.put((col >> 8 & 255) / 255f);
            this.brightnessBuffer.put((col & 255) / 255f);
            this.brightnessBuffer.put((float) (Module.HITCOLOR.num("alpha") / 100.0));
            this.brightnessBuffer.flip();
            GL11.glTexEnv(8960, 8705, this.brightnessBuffer);
            GlStateManager.setActiveTexture(net.minecraft.client.renderer.OpenGlHelper.defaultTexUnit);
        }
        return r;
    }

    /** Nombre sobre la cabeza: con la B de Bonth a la izquierda, y tu nick falso si usas Nick Hider. */
    @Override
    protected void renderLivingLabel(AbstractClientPlayer p, String str, double x, double y, double z, int maxDistance) {
        Minecraft mc = Minecraft.getMinecraft();
        // Nametag propio: si el tab trae tu nombre con rango, se usa ese
        if (p == mc.thePlayer && Module.OWNTAG.on() && str.contains(p.getName())) {
            String tab = Pvp.ownTagText(mc);
            if (tab != null && tab.contains(p.getName())) str = tab;
        }
        if (p == mc.thePlayer && Module.NICKHIDER.on()) str = str.replace(p.getName(), Badge.nick());
        // solo en la linea del nombre (no en la del marcador que algunos servidores ponen debajo)
        String shown = p == mc.thePlayer && Module.NICKHIDER.on() ? Badge.nick() : p.getName();
        boolean badge = Looks.usesBonth(p.getName()) && str.contains(shown);
        if (!badge) { super.renderLivingLabel(p, str, x, y, z, maxDistance); return; }
        int pm = Plus.months(p.getName());
        String padded = PAD + str;
        super.renderLivingLabel(p, padded, x, y, z, maxDistance);
        if (p.getDistanceSqToEntity(this.renderManager.livingPlayer) > maxDistance * maxDistance) return;
        // Mismo lugar y giro que el nombre de Minecraft: la B ocupa el hueco del principio.
        FontRenderer fr = getFontRendererFromRenderManager();
        float f1 = 0.016666668f * 1.6f;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + p.height + 0.5f, (float) z);
        GL11.glNormal3f(0f, 1f, 0f);
        GlStateManager.rotate(-this.renderManager.playerViewY, 0f, 1f, 0f);
        GlStateManager.rotate(this.renderManager.playerViewX, 1f, 0f, 0f);
        GlStateManager.scale(-f1, -f1, f1);
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        int half = fr.getStringWidth(padded) / 2, ix = -half, iy = "deadmau5".equals(str) ? -10 : 0;
        icon(ix, iy, 0x40, pm);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        icon(ix, iy, 0xFF, pm);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private static void icon(int x, int y, int alpha, int pm) {
        if (pm <= 0) { quad(Draw.BADGE, x, y, alpha, 0xFFFFFF); return; }
        quad(Draw.BADGE_CUT, x, y, alpha, 0xFFFFFF);
        quad(Draw.BADGE_PLUS, x, y, alpha, Plus.color(pm)); // el + de Bonth+ en el hueco de arriba a la derecha
    }

    private static void quad(net.minecraft.util.ResourceLocation tex, int x, int y, int alpha, int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        GlStateManager.enableTexture2D();
        Tessellator ts = Tessellator.getInstance();
        WorldRenderer wr = ts.getWorldRenderer();
        wr.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        wr.pos(x, y, 0).tex(0, 0).color(r, g, b, alpha).endVertex();
        wr.pos(x, y + 8, 0).tex(0, 1).color(r, g, b, alpha).endVertex();
        wr.pos(x + 8, y + 8, 0).tex(1, 1).color(r, g, b, alpha).endVertex();
        wr.pos(x + 8, y, 0).tex(1, 0).color(r, g, b, alpha).endVertex();
        ts.draw();
    }

    /** Pone los renders de Bonth en lugar de los de Minecraft (normal y brazos finos). */
    private static BonthPlayerRenderer def, slim;

    /** Si otro mod (OptiFine al recargar recursos) devolvio los renders de Minecraft, se vuelven a poner los de Bonth. */
    public static void ensure(RenderManager rm) {
        if (rm == null) return;
        if (def == null || rm.getSkinMap().get("default") != def || rm.getSkinMap().get("slim") != slim) {
            if (def != null) System.out.println("[Bonth] player renderer was replaced (" + rm.getSkinMap().get("default") + "), restoring");
            install(rm);
        }
    }

    /** El render de Bonth para ese jugador (normal o brazos finos); null si no se pudo crear. */
    public static BonthPlayerRenderer forPlayer(AbstractClientPlayer p) {
        if (def == null) install(Minecraft.getMinecraft().getRenderManager());
        if (def == null) return null;
        return "slim".equals(p.getSkinType()) ? slim : def;
    }
    private static int fails;
    /** Errores del render: se escriben enteros en el log (solo los primeros, para no llenarlo). */
    static void fail(Throwable t) { if (fails++ < 5) { System.err.println("[Bonth] player render error:"); t.printStackTrace(); } }

    public static void install(RenderManager rm) {
        try {
            if (def == null) { def = new BonthPlayerRenderer(rm, false); slim = new BonthPlayerRenderer(rm, true); System.out.println("[Bonth] player renderer ready"); }
            rm.getSkinMap().put("default", def);
            rm.getSkinMap().put("slim", slim);
            for (java.lang.reflect.Field f : RenderManager.class.getDeclaredFields()) {
                if (f.getType() == RenderPlayer.class) { f.setAccessible(true); f.set(rm, def); }
            }
        } catch (Throwable t) { System.err.println("[Bonth] Could not install player renderer:"); t.printStackTrace(); }
    }
}
