package bonth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

/** Capa de render que dibuja los cosmeticos de Bonth (cajas de color) sobre el jugador, igual que en 1.21.11. */
public class CosmeticsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    public CosmeticsLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

    /** Jugador al que pertenece un estado de render (por el id de la entidad). */
    public static AbstractClientPlayer playerOf(AvatarRenderState s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        return mc.level.getEntity(s.id) instanceof AbstractClientPlayer a ? a : null;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        AbstractClientPlayer p = playerOf(state);
        if (p == null || p.isInvisible()) return;
        Look al = Looks.accessories(p);
        if (!CosmeticsRender.wants(p, al)) return; // cosmeticos y/o el bote del emote
        if (type() == null) return;
        Hooks.hit("cosmeticsDraw");
        CosmeticsRender.draw(getParentModel(), al, poseStack,
            (m, cubes, px, py) -> { RenderType rt = CosmeticsRender.glass() ? glassType() : typeFor(CosmeticsRender.texture()); if (rt != null) collector.submitCustomGeometry(m, rt, (entry, vc) -> CosmeticsRender.boxes(entry, vc, light, cubes, px, py)); });
    }

    private static RenderType glassCached; private static boolean glassTried;
    /** RenderType transparente (la luz del emote Saxophone): RenderTypes.entityTranslucent; si no existe, la normal. */
    static RenderType glassType() {
        if (glassCached != null) return glassCached;
        if (!glassTried) {
            glassTried = true;
            try {
                Class<?> c = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes");
                for (java.lang.reflect.Method m : c.getMethods()) {
                    if (!m.getName().equals("entityTranslucent") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                    Class<?>[] p = m.getParameterTypes();
                    try {
                        if (p.length == 1 && p[0] == Identifier.class) glassCached = (RenderType) m.invoke(null, CosmeticsRender.WHITE_TEX);
                        else if (p.length == 2 && p[0] == Identifier.class && p[1] == boolean.class) glassCached = (RenderType) m.invoke(null, CosmeticsRender.WHITE_TEX, true);
                    } catch (Throwable ignored) { }
                    if (glassCached != null) break;
                }
            } catch (Throwable ignored) { }
        }
        return glassCached != null ? glassCached : type();
    }

    private static RenderType cached;
    private static java.lang.reflect.Method factory;
    private static final java.util.Map<Identifier, RenderType> BY_TEX = new java.util.HashMap<>();

    /** RenderType para otra textura (capas con imagen), con la misma fabrica que encontro type(). */
    static RenderType typeFor(Identifier tex) {
        RenderType base = type();
        if (base == null || factory == null || tex == null || tex.equals(CosmeticsRender.WHITE_TEX)) return base;
        RenderType r = BY_TEX.get(tex);
        if (r != null) return r;
        try { r = (RenderType) (factory.getParameterCount() == 1 ? factory.invoke(null, tex) : factory.invoke(null, tex, true)); } catch (Throwable t) { r = null; }
        if (r == null) return base;
        if (BY_TEX.size() > 64) BY_TEX.clear();
        BY_TEX.put(tex, r);
        return r;
    }
    private static boolean typeLogged;

    /** RenderType de entidad para la textura blanca. El nombre de la fabrica cambia entre versiones: se prueban los conocidos y, si no sirve ninguno, cualquiera que parezca de entidad con una textura. */
    private static RenderType type() {
        if (cached != null) return cached;
        Identifier tex = CosmeticsRender.texture();
        java.util.List<String> seen = new java.util.ArrayList<>();
        try {
            Class<?> c = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes");
            String[] names = { "entityCutoutNoCull", "entityCutoutNoCullZOffset", "entityCutout", "entitySolid", "entityCutoutCull", "entityTranslucent" };
            java.util.List<java.lang.reflect.Method> all = new java.util.ArrayList<>();
            for (java.lang.reflect.Method m : c.getMethods())
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && RenderType.class.isAssignableFrom(m.getReturnType())) {
                    Class<?>[] p = m.getParameterTypes();
                    if ((p.length == 1 && p[0] == Identifier.class) || (p.length == 2 && p[0] == Identifier.class && p[1] == boolean.class)) { all.add(m); seen.add(m.getName() + "/" + p.length); }
                }
            java.util.List<java.lang.reflect.Method> order = new java.util.ArrayList<>();
            for (String n : names) for (java.lang.reflect.Method m : all) if (m.getName().equals(n)) order.add(m);
            for (java.lang.reflect.Method m : all) if (m.getName().toLowerCase().contains("entity") && !order.contains(m)) order.add(m);
            for (java.lang.reflect.Method m : order) {
                try {
                    RenderType r = (RenderType) (m.getParameterCount() == 1 ? m.invoke(null, tex) : m.invoke(null, tex, true));
                    if (r != null) { System.err.println("[Bonth] cosmetics: RenderType = RenderTypes." + m.getName()); factory = m; return cached = r; }
                } catch (Throwable ignored) { }
            }
        } catch (Throwable t) { seen.add("error: " + t); }
        if (!typeLogged) { typeLogged = true; System.err.println("[Bonth] cosmetics: RenderType not found. Factories with Identifier: " + seen); }
        return null;
    }

    private static final java.util.Set<Object> DONE = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    /** Agrega esta capa a los renderizadores de jugador (se repite por si Minecraft los vuelve a crear al recargar recursos). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void attach(Minecraft mc) {
        try {
            Object disp = R26.call(mc, "getEntityRenderDispatcher");
            if (disp == null) return;
            for (Class<?> c = disp.getClass(); c != null; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (!java.util.Map.class.isAssignableFrom(f.getType()) || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(disp);
                    if (!(v instanceof java.util.Map<?, ?> m)) continue;
                    for (Object r : m.values().toArray()) {
                        if (!(r instanceof RenderLayerParent<?, ?> parent) || DONE.contains(r)) continue;
                        Object model = R26.call(r, "getModel");
                        if (!(model instanceof PlayerModel)) continue;
                        DONE.add(r);
                        Hooks.hit("cosmeticsAttach");
                        R26.call(r, "addLayer", new CosmeticsLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) parent));
                    }
                }
            }
        } catch (Throwable t) { System.err.println("[Bonth] cosmetics layer: " + t); }
    }
}
