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
        if (al == null || al.cubeCount == 0 || !CosmeticsRender.motion(p, al)) return;
        final RenderType rt = type();
        if (rt == null) return;
        CosmeticsRender.draw(getParentModel(), al, poseStack,
            (m, cubes, px, py) -> collector.submitCustomGeometry(m, rt, (entry, vc) -> CosmeticsRender.boxes(entry, vc, light, cubes, px, py)));
    }

    private static RenderType cached;

    /** RenderType de entidad con recorte sin culling para la textura blanca (la fabrica cambia de nombre entre versiones, se busca por reflexion). */
    private static RenderType type() {
        if (cached != null) return cached;
        Identifier tex = CosmeticsRender.texture();
        try {
            Class<?> c = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes");
            String[] names = { "entityCutoutNoCull", "entityCutoutNoCullZOffset", "entityCutout", "entitySolid" };
            for (String n : names) {
                for (java.lang.reflect.Method m : c.getMethods()) {
                    if (!m.getName().equals(n) || !java.lang.reflect.Modifier.isStatic(m.getModifiers()) || !RenderType.class.isAssignableFrom(m.getReturnType())) continue;
                    Class<?>[] p = m.getParameterTypes();
                    try {
                        if (p.length == 1 && p[0] == Identifier.class) return cached = (RenderType) m.invoke(null, tex);
                        if (p.length == 2 && p[0] == Identifier.class && p[1] == boolean.class) return cached = (RenderType) m.invoke(null, tex, true);
                    } catch (Throwable ignored) { }
                }
            }
        } catch (Throwable ignored) { }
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
                        R26.call(r, "addLayer", new CosmeticsLayer((RenderLayerParent<AvatarRenderState, PlayerModel>) parent));
                    }
                }
            }
        } catch (Throwable t) { System.err.println("[Bonth] capa de cosmeticos: " + t); }
    }
}
