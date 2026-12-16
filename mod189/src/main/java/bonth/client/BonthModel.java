package bonth.client;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.entity.Entity;

/** Modelo del jugador con emotes: despues de colocarlo como siempre, el emote mueve las partes y la ropa las sigue. */
public class BonthModel extends ModelPlayer {
    /** Altura del pivote de los brazos (2 normal, 2.5 delgados): el emote del bote baja el cuerpo y aqui se devuelve. */
    private final float armY;
    public BonthModel(float size, boolean slim) { super(size, slim); armY = bipedRightArm.rotationPointY; }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        // Minecraft 1.8.9 no reinicia estos pivotes en cada cuadro: el emote del bote los mueve y aqui vuelven a su sitio
        bipedBody.rotationPointY = 0f; bipedRightArm.rotationPointY = armY; bipedLeftArm.rotationPointY = armY;
        // free look: la cabeza sigue mirando a donde mira el personaje de verdad, no a donde gira la camara
        if (FreeLook.active && entity == net.minecraft.client.Minecraft.getMinecraft().thePlayer) {
            bipedHead.rotateAngleX = FreeLook.realPitch * 0.017453292f;
            copyModelAngles(bipedHead, bipedHeadwear);
        }
        if (entity instanceof AbstractClientPlayer && Emotes.apply((AbstractClientPlayer) entity, this, armY)) {
            copyModelAngles(bipedHead, bipedHeadwear);
            copyModelAngles(bipedBody, bipedBodyWear);
            copyModelAngles(bipedLeftArm, bipedLeftArmwear);
            copyModelAngles(bipedRightArm, bipedRightArmwear);
            copyModelAngles(bipedLeftLeg, bipedLeftLegwear);
            copyModelAngles(bipedRightLeg, bipedRightLegwear);
        }
    }
}
