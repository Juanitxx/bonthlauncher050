package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/** Animaciones de 1.7: la espada se mueve al golpear mientras bloqueas, y comer/beber o tensar el arco tambien siguen el golpe.
 *  Es el render de la mano de Minecraft con esos cambios; con el mod apagado (o con un mapa o la mano vacia) se usa el original. */
public class OldItemRenderer extends ItemRenderer {
    private static Field fItem, fEquip, fPrevEquip;
    private static boolean installed, failed;
    private final Minecraft mc;

    public OldItemRenderer(Minecraft mc) { super(mc); this.mc = mc; }

    /** Pone este render en lugar del de Minecraft (una sola vez). */
    static void install(Minecraft mc) {
        if (installed || failed) return;
        try {
            Field[] fs = ItemRenderer.class.getDeclaredFields();
            int floats = 0;
            for (Field f : fs) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                if (f.getType() == ItemStack.class && fItem == null) fItem = f;
                else if (f.getType() == float.class) { if (floats == 0) fEquip = f; else if (floats == 1) fPrevEquip = f; floats++; }
            }
            if (fItem == null || fEquip == null || fPrevEquip == null) { failed = true; return; }
            fItem.setAccessible(true); fEquip.setAccessible(true); fPrevEquip.setAccessible(true);
            OldItemRenderer r = new OldItemRenderer(mc);
            set(Minecraft.class, mc, r);
            set(EntityRenderer.class, mc.entityRenderer, r);
            installed = true;
        } catch (Throwable t) { failed = true; System.err.println("[Bonth] 1.7 animations: " + t); }
    }
    private static void set(Class<?> owner, Object o, ItemRenderer r) throws Exception {
        for (Field f : owner.getDeclaredFields()) {
            if (f.getType() != ItemRenderer.class || Modifier.isStatic(f.getModifiers())) continue;
            f.setAccessible(true);
            Field mods = Field.class.getDeclaredField("modifiers");
            mods.setAccessible(true);
            mods.setInt(f, f.getModifiers() & ~Modifier.FINAL);
            f.set(o, r);
        }
    }

    /** Item Size: solo el item se agranda o achica, sobre su propio centro y en el mismo lugar de la mano
     *  (antes se escalaba todo hacia un punto y el item quedaba torcido, como visto de lado). */
    @Override
    public void renderItemInFirstPerson(float pt) { renderInner(pt); }

    @Override
    public void renderItem(net.minecraft.entity.EntityLivingBase e, ItemStack stack, ItemCameraTransforms.TransformType type) {
        float size = Module.ITEMSIZE.on() ? (float) Module.ITEMSIZE.num("size") : 1f;
        if (type != ItemCameraTransforms.TransformType.FIRST_PERSON || Math.abs(size - 1f) < 0.01f) { super.renderItem(e, stack, type); return; }
        GlStateManager.pushMatrix();
        GlStateManager.scale(size, size, size);
        try { super.renderItem(e, stack, type); } finally { GlStateManager.popMatrix(); }
    }

    private void renderInner(float pt) {
        ItemStack item;
        float equip, prev;
        try { item = (ItemStack) fItem.get(this); equip = fEquip.getFloat(this); prev = fPrevEquip.getFloat(this); }
        catch (Throwable t) { super.renderItemInFirstPerson(pt); return; }
        if (!Module.ANIM17.on() || item == null || item.getItem() instanceof ItemMap) { super.renderItemInFirstPerson(pt); return; }
        float f = 1.0f - (prev + (equip - prev) * pt);
        EntityPlayerSP p = mc.thePlayer;
        float swing = p.getSwingProgress(pt);
        float pitch = p.prevRotationPitch + (p.rotationPitch - p.prevRotationPitch) * pt;
        float yaw = p.prevRotationYaw + (p.rotationYaw - p.prevRotationYaw) * pt;
        GlStateManager.pushMatrix();
        GlStateManager.rotate(pitch, 1f, 0f, 0f);
        GlStateManager.rotate(yaw, 0f, 1f, 0f);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
        int light = mc.theWorld.getCombinedLight(new BlockPos(p.posX, p.posY + p.getEyeHeight(), p.posZ), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light & 65535), (float) (light >> 16));
        float armPitch = p.prevRenderArmPitch + (p.renderArmPitch - p.prevRenderArmPitch) * pt, armYaw = p.prevRenderArmYaw + (p.renderArmYaw - p.prevRenderArmYaw) * pt;
        GlStateManager.rotate((p.rotationPitch - armPitch) * 0.1f, 1f, 0f, 0f);
        GlStateManager.rotate((p.rotationYaw - armYaw) * 0.1f, 0f, 1f, 0f);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        boolean old = Module.ANIM17.flag("use");
        if (p.getItemInUseCount() > 0) {
            EnumAction a = item.getItemUseAction();
            float s = old ? swing : 0f;
            if (a == EnumAction.EAT || a == EnumAction.DRINK) { drinking(p, item, pt); transform(f, s); }
            else if (a == EnumAction.BLOCK) { transform(f, Module.ANIM17.flag("blockhit") ? swing : 0f); block(); }
            else if (a == EnumAction.BOW) { transform(f, s); bow(p, item, pt); }
            else transform(f, 0f);
        } else {
            used(swing);
            transform(f, swing);
        }
        renderItem(p, item, ItemCameraTransforms.TransformType.FIRST_PERSON);
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
        RenderHelper.disableStandardItemLighting();
    }

    private static void transform(float equip, float swing) {
        GlStateManager.translate(0.56f, -0.52f, -0.71999997f);
        GlStateManager.translate(0f, equip * -0.6f, 0f);
        GlStateManager.rotate(45f, 0f, 1f, 0f);
        float a = MathHelper.sin(swing * swing * (float) Math.PI), b = MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI);
        GlStateManager.rotate(a * -20f, 0f, 1f, 0f);
        GlStateManager.rotate(b * -20f, 0f, 0f, 1f);
        GlStateManager.rotate(b * -80f, 1f, 0f, 0f);
        GlStateManager.scale(0.4f, 0.4f, 0.4f);
    }
    private static void used(float swing) {
        float x = -0.4f * MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI);
        float y = 0.2f * MathHelper.sin(MathHelper.sqrt_float(swing) * (float) Math.PI * 2f);
        float z = -0.2f * MathHelper.sin(swing * (float) Math.PI);
        GlStateManager.translate(x, y, z);
    }
    private static void block() {
        GlStateManager.translate(-0.5f, 0.2f, 0f);
        GlStateManager.rotate(30f, 0f, 1f, 0f);
        GlStateManager.rotate(-80f, 1f, 0f, 0f);
        GlStateManager.rotate(60f, 0f, 1f, 0f);
    }
    private static void drinking(AbstractClientPlayer p, ItemStack item, float pt) {
        float left = (float) p.getItemInUseCount() - pt + 1f, done = left / (float) item.getMaxItemUseDuration();
        float bob = MathHelper.abs(MathHelper.cos(left / 4f * (float) Math.PI) * 0.1f);
        if (done >= 0.8f) bob = 0f;
        GlStateManager.translate(0f, bob, 0f);
        float k = 1f - (float) Math.pow(done, 27.0);
        GlStateManager.translate(k * 0.6f, k * -0.5f, 0f);
        GlStateManager.rotate(k * 90f, 0f, 1f, 0f);
        GlStateManager.rotate(k * 10f, 1f, 0f, 0f);
        GlStateManager.rotate(k * 30f, 0f, 0f, 1f);
    }
    private static void bow(AbstractClientPlayer p, ItemStack item, float pt) {
        GlStateManager.rotate(-18f, 0f, 0f, 1f);
        GlStateManager.rotate(-12f, 0f, 1f, 0f);
        GlStateManager.rotate(-8f, 1f, 0f, 0f);
        GlStateManager.translate(-0.9f, 0.2f, 0f);
        float used = (float) item.getMaxItemUseDuration() - ((float) p.getItemInUseCount() - pt + 1f);
        float pull = used / 20f;
        pull = (pull * pull + pull * 2f) / 3f;
        if (pull > 1f) pull = 1f;
        if (pull > 0.1f) {
            float shake = MathHelper.sin((used - 0.1f) * 1.3f) * (pull - 0.1f);
            GlStateManager.translate(0f, shake * 0.004f, 0f);
        }
        GlStateManager.translate(0f, 0f, pull * 0.1f);
        GlStateManager.scale(1f, 1f, 1f + pull * 0.2f);
    }
}
