package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderEntityItem;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.model.IBakedModel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;

/** Item Physics (como el de Lunar): los objetos tirados caen acostados, giran en el aire y no flotan. Solo cambia como se dibujan. */
public class ItemPhysics extends RenderEntityItem {
    private final RenderItem items;

    public ItemPhysics(RenderManager rm) {
        super(rm, Minecraft.getMinecraft().getRenderItem());
        this.items = Minecraft.getMinecraft().getRenderItem();
    }

    @Override
    public void doRender(EntityItem e, double x, double y, double z, float yaw, float pt) {
        if (!Module.ITEMPHYSICS.on()) { super.doRender(e, x, y, z, yaw, pt); return; }
        ItemStack st = e.getEntityItem();
        if (st == null || st.getItem() == null) return;
        bindTexture(TextureMap.locationBlocksTexture);
        GlStateManager.enableRescaleNormal();
        GlStateManager.alphaFunc(516, 0.1f);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.pushMatrix();
        IBakedModel model = items.getItemModelMesher().getItemModel(st);
        boolean block = model.isGui3d();
        int copies = st.stackSize > 48 ? 5 : st.stackSize > 32 ? 4 : st.stackSize > 16 ? 3 : st.stackSize > 1 ? 2 : 1;
        float turn = (e.getEntityId() * 47) % 360;
        GlStateManager.translate((float) x, (float) y, (float) z);
        boolean ground = e.onGround && !e.isInWater();
        if (ground) {
            GlStateManager.rotate(turn, 0f, 1f, 0f);
            if (block) GlStateManager.translate(0f, 0.0625f, 0f);
            else { GlStateManager.translate(0f, 0.02f, 0f); GlStateManager.rotate(90f, 1f, 0f, 0f); }
        } else {
            double speed = Module.ITEMPHYSICS.num("speed");
            float spin = (float) ((System.nanoTime() / 1.0e9 * speed * 360.0 + e.getEntityId() * 31) % 360.0);
            GlStateManager.translate(0f, 0.15f, 0f);
            GlStateManager.rotate(turn, 0f, 1f, 0f);
            GlStateManager.rotate(spin, 1f, 0f, 0f);
        }
        for (int i = 0; i < copies; i++) {
            GlStateManager.pushMatrix();
            if (i > 0) {
                if (block) GlStateManager.translate(((i * 37) % 7 - 3) * 0.03f, ((i * 53) % 7 - 3) * 0.03f, ((i * 71) % 7 - 3) * 0.03f);
                else GlStateManager.translate(0f, 0f, 0.046875f * i);
            }
            IBakedModel m = ForgeHooksClient.handleCameraTransforms(model, ItemCameraTransforms.TransformType.GROUND);
            items.renderItem(st, m);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableBlend();
    }
}
