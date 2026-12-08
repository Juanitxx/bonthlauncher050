package bonth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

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
        CosmeticsRender.draw(getParentModel(), al, poseStack,
            (m, cubes, px, py) -> collector.submitCustomGeometry(m, RenderTypes.entityCutoutNoCull(CosmeticsRender.texture()), (entry, vc) -> CosmeticsRender.boxes(entry, vc, light, cubes, px, py)));
    }
}
