package bonth.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.session.Session;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.model.ModelPart;
import net.minecraft.resource.ResourcePackProfile;

import java.util.UUID;

/** Lo que cambia entre versiones de Minecraft (copia de la era a1). */
public class Compat {
    public static net.minecraft.util.math.Vec3d camPos(net.minecraft.client.render.Camera c) { return c.getPos(); }
    /** Enciende o apaga la hitbox oficial del juego (F3+B). false = esta version no lo permite y se dibuja la propia. */
    public static boolean vanillaHitbox(boolean on) { net.minecraft.client.MinecraftClient.getInstance().getEntityRenderDispatcher().setRenderHitboxes(on); return true; }

    public static void registerCosmetics() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer pr) helper.register(new Feature(pr));
            if (renderer instanceof PlayerEntityRenderer pr2) gate(pr2);
        });
    }

    /** Cambia la capa de vanilla por una que se oculta cuando llevas una capa Bonth (asi no se pisan). */
    static void gate(Object renderer) {
        try {
            for (Class<?> k = renderer.getClass(); k != null; k = k.getSuperclass()) {
                for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                    if (!java.util.List.class.isAssignableFrom(f.getType()) || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    java.util.List l = (java.util.List) f.get(renderer);
                    for (int i = 0; i < l.size(); i++)
                        if (l.get(i) instanceof net.minecraft.client.render.entity.feature.FeatureRenderer cf && (cf instanceof net.minecraft.client.render.entity.feature.CapeFeatureRenderer || cf instanceof net.minecraft.client.render.entity.feature.ElytraFeatureRenderer)) l.set(i, new CapeGate(cf, (FeatureRendererContext) renderer));
                }
            }
        } catch (Throwable ignored) { }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static class CapeGate extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
        private final FeatureRenderer delegate;
        CapeGate(FeatureRenderer delegate, FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> ctx) { super(ctx); this.delegate = delegate; }
        @Override
        public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity player,
                           float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
            AbstractClientPlayerEntity p = player;
            Look al = p == null ? null : Looks.accessories(p);
            if (al != null && al.cape) return;
            delegate.render(matrices, vcp, light, player, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch);
        }
    }

    static class Feature extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
        Feature(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> ctx) { super(ctx); }
        @Override
        public void render(MatrixStack matrices, VertexConsumerProvider vcp, int light, AbstractClientPlayerEntity player,
                           float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
            if (player.isInvisible()) return;
            Look al = Looks.accessories(player);
            if (!CosmeticsRender.wants(player, al)) return; // cosmeticos y/o el bote del emote
            CosmeticsRender.draw(getContextModel(), al, matrices,
                (m, cubes, px, py) -> CosmeticsRender.boxes(m.peek(), vcp.getBuffer((CosmeticsRender.glass() ? RenderLayer.getEntityTranslucent(CosmeticsRender.texture()) : RenderLayer.getEntityCutoutNoCull(CosmeticsRender.texture()))), light, cubes, px, py));
        }
    }

    public static void tex(DrawContext c, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        c.drawTexture(id, x, y, w, h, u, v, rw, rh, tw, th);
    }

    public static void registerHud() { HudRenderCallback.EVENT.register((context, tick) -> Hud.render(context)); }
    /** Solo se usa en 1.19 (no existe DrawContext). */
    public static DrawContext ctx(MatrixStack m) { return null; }

    public static void normal(VertexConsumer vc, MatrixStack.Entry en, float nx, float ny, float nz) { vc.normal(en.getNormalMatrix(), nx, ny, nz).next(); }

    public static void push(DrawContext c, float x, float y, float scale) { MatrixStack m = c.getMatrices(); m.push(); m.translate(x, y, 0f); m.scale(scale, scale, 1f); }
    public static void pop(DrawContext c) { c.getMatrices().pop(); }
    /** Gira lo que se dibuje despues (entre push y pop), en grados. */
    public static void rotate(DrawContext c, float deg) { c.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(deg)); }
    /** Recorte para listas con scroll; coordenadas dentro del panel (que esta movido y escalado). */
    public static void scissor(DrawContext c, float ox, float oy, float sc, int x1, int y1, int x2, int y2) { c.enableScissor((int) (ox + x1 * sc), (int) (oy + y1 * sc), (int) Math.ceil(ox + x2 * sc), (int) Math.ceil(oy + y2 * sc)); }

    public static boolean cooling(PlayerEntity p, Item it) { return p.getItemCooldownManager().isCoolingDown(it); }
    public static float cooldownProgress(PlayerEntity p, ItemStack st) { return p.getItemCooldownManager().getCooldownProgress(st.getItem(), 0f); }
    public static String effectKey(StatusEffectInstance e) { return net.minecraft.registry.Registries.STATUS_EFFECT.getId(e.getEffectType()).toString(); }
    public static Item[] cooldownItems(Item[] base) { return base; }
    public static String effectName(StatusEffectInstance e) { return e.getEffectType().getName().getString(); }

    public static KeyBinding key(String name, int code) { return new KeyBinding(name, code, "Bonth Client"); }
    public static boolean matches(KeyBinding k, int key, int scan) { return k.matchesKey(key, scan); }
    public static InputUtil.Key keyOf(int key, int scan) { return InputUtil.fromKeyCode(key, scan); }

    public static void particle(ClientWorld w, ParticleEffect fx, double x, double y, double z, double vx, double vy, double vz) { w.addParticle(fx, x, y, z, vx, vy, vz); }
    public static Style font(Style s, String id) { return s.withFont(Identifier.tryParse(id)); }
    public static String profileName(PlayerListEntry e) { return e.getProfile().getName(); }
    public static void setSession(String name, UUID id, String token) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Session s = new Session(name, id, token, Optional.empty(), Optional.empty(), Session.AccountType.MSA);
        ((bonth.client.mixin.MinecraftClientAccessor) mc).bonth$setSession(s);
        bonth.client.Accounts.refreshKeys(mc, s, token, net.minecraft.client.session.ProfileKeys.class, mc.runDirectory.toPath());
    }

    public static final boolean TIME_OK = true;
    public static final boolean SHIELD_OK = true;
    /** Motion Blur con un efecto de pantalla de Minecraft (formato de 1.19.4 a 1.21.1). */
    public static final boolean MOTION_OK = true;
    public static final boolean HITBOX_OK = true;
    public static void setTime(net.minecraft.client.world.ClientWorld w, long t) { w.setTimeOfDay(t); }
    public static void hitboxes(MinecraftClient mc, boolean on) { mc.getEntityRenderDispatcher().setRenderHitboxes(on); }
    public static String packId(ResourcePackProfile p) { return p.getName(); }
    public static void stackOverlay(DrawContext c, TextRenderer tr, ItemStack s, int x, int y) { c.drawItemInSlot(tr, s, x, y); }
    public static void copy(ModelPart dst, ModelPart src) { dst.copyTransform(src); }
    /** Mueve el pivote de una parte (emote del bote: el jugador baja para quedar sentado). */
    public static void shift(ModelPart p, float dy, float dz) { p.pivotY += dy; p.pivotZ += dz; }
    /** Pivote de una parte (x, y, z): pivot* u origin* segun la version. */
    public static float[] pivot(ModelPart p) { return new float[]{p.pivotX, p.pivotY, p.pivotZ}; }
    public static void setPivot(ModelPart p, float x, float y, float z) { p.pivotX = x; p.pivotY = y; p.pivotZ = z; }
    /** Skin del jugador (para dibujar brazos y piernas doblados por un emote). */
    public static net.minecraft.util.Identifier skinTex(net.minecraft.client.network.AbstractClientPlayerEntity p) { return p.getSkinTextures().texture(); }
    public static boolean slimArms(net.minecraft.client.network.AbstractClientPlayerEntity p) { return p.getSkinTextures().model() == net.minecraft.client.util.SkinTextures.Model.SLIM; }

    public static void applyTransform(ModelPart p, MatrixStack m) { p.rotate(m); }

    /** Registra una imagen (la skin) como textura para poder dibujarla en los menus. */
    public static void registerImage(Identifier id, net.minecraft.client.texture.NativeImage img) {
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(img));
    }

    /** Fullbright por paquete de recursos: solo hace falta desde 1.21.2 (antes lo hace FullbrightLightmapMixin). */
    public static void registerFullbrightPack() { }
    public static void fullbrightPack(net.minecraft.client.MinecraftClient mc, boolean on) { }
}
