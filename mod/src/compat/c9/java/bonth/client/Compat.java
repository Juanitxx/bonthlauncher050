package bonth.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.StyleSpriteSource;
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

/** Lo que cambia entre versiones de Minecraft (era c9 (1.21.9 y 1.21.10: igual que c pero con RenderLayer)). */
public class Compat {
    public static net.minecraft.util.math.Vec3d camPos(net.minecraft.client.render.Camera c) { return c.getPos(); }
    /** Enciende o apaga la hitbox oficial del juego (F3+B). false = esta version no lo permite y se dibuja la propia. */
    public static boolean vanillaHitbox(boolean on) {
        net.minecraft.client.gui.hud.debug.DebugHudProfile list = ((bonth.client.mixin.MinecraftClientAccessor) net.minecraft.client.MinecraftClient.getInstance()).bonth$debugList();
        net.minecraft.util.Identifier id = net.minecraft.client.gui.hud.debug.DebugHudEntries.ENTITY_HITBOXES;
        if (list.isEntryVisible(id) != on) list.toggleVisibility(id);
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerCosmetics() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer pr) helper.register((FeatureRenderer) new Feature((FeatureRendererContext) pr));
            if (renderer instanceof PlayerEntityRenderer pr2) gate(pr2);
        });
    }

    /** En 1.21.9+ no se dibuja directo: se entregan las cajas a una cola de render. */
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
    static class CapeGate extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        private final FeatureRenderer delegate;
        CapeGate(FeatureRenderer delegate, FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) { super(ctx); this.delegate = delegate; }
        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue vcp, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
            AbstractClientPlayerEntity p = bonth.client.BonthState.of(state);
            Look al = p == null ? null : Looks.accessories(p);
            if (al != null && al.cape) return;
            delegate.render(matrices, vcp, light, state, limbAngle, limbDistance);
        }
    }

    static class Feature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
        Feature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> ctx) { super(ctx); }
        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
            AbstractClientPlayerEntity p = bonth.client.BonthState.of(state);
            if (p == null || p.isInvisible()) return;
            Look al = Looks.accessories(p);
            if (!CosmeticsRender.wants(p, al)) return; // cosmeticos y/o el bote del emote
            CosmeticsRender.draw(getContextModel(), al, matrices,
                (m, cubes, px, py) -> queue.submitCustom(m, (CosmeticsRender.glass() ? RenderLayer.getEntityTranslucent(CosmeticsRender.texture()) : RenderLayer.getEntityCutoutNoCull(CosmeticsRender.texture())), (entry, vc) -> CosmeticsRender.boxes(entry, vc, light, cubes, px, py)));
        }
    }

    public static void tex(DrawContext c, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th) {
        c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, rw, rh, tw, th);
    }

    public static void registerHud() { HudRenderCallback.EVENT.register((context, tick) -> Hud.render(context)); }
    /** Solo se usa en 1.19 (no existe DrawContext). */
    public static DrawContext ctx(MatrixStack m) { return null; }

    public static void normal(VertexConsumer vc, MatrixStack.Entry en, float nx, float ny, float nz) { vc.normal(en, nx, ny, nz); }

    public static void push(DrawContext c, float x, float y, float scale) { var m = c.getMatrices(); m.pushMatrix(); m.translate(x, y); m.scale(scale, scale); }
    public static void pop(DrawContext c) { c.getMatrices().popMatrix(); }
    /** Gira lo que se dibuje despues (entre push y pop), en grados. */
    public static void rotate(DrawContext c, float deg) { c.getMatrices().rotate((float) Math.toRadians(deg)); }
    /** Recorte para listas con scroll; coordenadas dentro del panel (que esta movido y escalado). */
    public static void scissor(DrawContext c, float ox, float oy, float sc, int x1, int y1, int x2, int y2) { c.enableScissor(x1, y1, x2, y2); } // desde 1.21.6 el recorte ya sigue la matriz actual

    public static boolean cooling(PlayerEntity p, Item it) { return p.getItemCooldownManager().isCoolingDown(new ItemStack(it)); }
    public static float cooldownProgress(PlayerEntity p, ItemStack st) { return p.getItemCooldownManager().getCooldownProgress(st, 0f); }
    public static String effectKey(StatusEffectInstance e) { return e.getEffectType().getKey().map(k -> k.getValue().toString()).orElse("minecraft:speed"); }
    public static Item[] cooldownItems(Item[] base) { Item[] r = java.util.Arrays.copyOf(base, base.length + 1); r[base.length] = Items.WIND_CHARGE; return r; }
    public static String effectName(StatusEffectInstance e) { return e.getEffectType().value().getName().getString(); }

    private static KeyBinding.Category category;
    public static KeyBinding key(String name, int code) {
        if (category == null) category = KeyBinding.Category.create(Identifier.tryParse("bonthclient:keys"));
        return new KeyBinding(name, code, category);
    }
    public static boolean matches(KeyBinding k, int key, int scan) { return k.matchesKey(new KeyInput(key, scan, 0)); }
    public static InputUtil.Key keyOf(int key, int scan) { return InputUtil.fromKeyCode(new KeyInput(key, scan, 0)); }

    public static void particle(ClientWorld w, ParticleEffect fx, double x, double y, double z, double vx, double vy, double vz) { w.addParticleClient(fx, x, y, z, vx, vy, vz); }
    public static Style font(Style s, String id) { return s.withFont(new StyleSpriteSource.Font(Identifier.tryParse(id))); }
    public static String profileName(PlayerListEntry e) { return e.getProfile().name(); }
    public static void setSession(String name, UUID id, String token) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Session s = new Session(name, id, token, Optional.empty(), Optional.empty());
        ((bonth.client.mixin.MinecraftClientAccessor) mc).bonth$setSession(s);
        bonth.client.Accounts.refreshKeys(mc, s, token, net.minecraft.client.session.ProfileKeys.class, mc.runDirectory.toPath());
    }

    public static final boolean TIME_OK = true;
    public static final boolean SHIELD_OK = true;
    /** Motion Blur con un efecto de pantalla de Minecraft (formato de 1.19.4 a 1.21.1). */
    public static final boolean MOTION_OK = false;
    public static final boolean HITBOX_OK = false;
    /** Desde 1.21.2 la hora se fija con setTime(tiempo, horaDelDia, avanzar): con avanzar = false se queda quieta aunque pase el tiempo. */
    public static void setTime(net.minecraft.client.world.ClientWorld w, long t) { w.setTime(w.getTime(), t, false); }
    public static void hitboxes(MinecraftClient mc, boolean on) { }
    public static String packId(ResourcePackProfile p) { return p.getId(); }
    public static void stackOverlay(DrawContext c, TextRenderer tr, ItemStack s, int x, int y) { c.drawStackOverlay(tr, s, x, y); }
    public static void copy(ModelPart dst, ModelPart src) { dst.setTransform(src.getTransform()); }
    /** Mueve el pivote de una parte (emote del bote: el jugador baja para quedar sentado). */
    public static void shift(ModelPart p, float dy, float dz) { p.originY += dy; p.originZ += dz; }
    /** Pivote de una parte (x, y, z): pivot* u origin* segun la version. */
    public static float[] pivot(ModelPart p) { return new float[]{p.originX, p.originY, p.originZ}; }
    public static void setPivot(ModelPart p, float x, float y, float z) { p.originX = x; p.originY = y; p.originZ = z; }
    /** Skin del jugador (para dibujar brazos y piernas doblados por un emote). */
    public static net.minecraft.util.Identifier skinTex(net.minecraft.client.network.AbstractClientPlayerEntity p) { return p.getSkin().body().texturePath(); }
    public static boolean slimArms(net.minecraft.client.network.AbstractClientPlayerEntity p) { return String.valueOf(p.getSkin().model()).toLowerCase(java.util.Locale.ROOT).contains("slim"); }

    public static void applyTransform(ModelPart p, MatrixStack m) { p.applyTransform(m); }

    /** Registra una imagen (la skin) como textura para poder dibujarla en los menus. */
    public static void registerImage(Identifier id, net.minecraft.client.texture.NativeImage img) {
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.minecraft.client.texture.NativeImageBackedTexture(() -> "bonth_skin", img));
    }

    /** Desde 1.21.2 la tabla de luz la dibuja un shader: el paquete "fullbright" del mod lo cambia por uno que da todo blanco
     *  (como Fullbright UB). Se registra una vez y se prende / apaga con el modulo (recarga los recursos al cambiarlo). */
    public static void registerFullbrightPack() {
        try {
            net.fabricmc.loader.api.ModContainer mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("bonthclient").orElse(null);
            if (mod == null) return;
            Identifier id = Identifier.tryParse("bonthclient:fullbright");
            for (java.lang.reflect.Method m : net.fabricmc.fabric.api.resource.ResourceManagerHelper.class.getMethods()) {
                if (!m.getName().equals("registerBuiltinResourcePack")) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 3 && p[1] == net.fabricmc.loader.api.ModContainer.class) { m.invoke(null, id, mod, net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL); return; }
                if (p.length == 4 && p[1] == net.fabricmc.loader.api.ModContainer.class && p[2] != String.class) { m.invoke(null, id, mod, net.minecraft.text.Text.literal("Bonth Fullbright"), net.fabricmc.fabric.api.resource.ResourcePackActivationType.NORMAL); return; }
            }
        } catch (Throwable t) { System.err.println("[Bonth] fullbright pack: " + t); }
    }
    public static void fullbrightPack(net.minecraft.client.MinecraftClient mc, boolean on) {
        try {
            net.minecraft.resource.ResourcePackManager m = mc.getResourcePackManager();
            String id = null;
            for (String x : m.getIds()) if (x.contains("bonthclient") && x.contains("fullbright")) id = x;
            if (id == null || m.getEnabledIds().contains(id) == on) return;
            if (on) m.enable(id); else m.disable(id);
            mc.options.refreshResourcePacks(m);
        } catch (Throwable t) { System.err.println("[Bonth] fullbright pack: " + t); }
    }
}
