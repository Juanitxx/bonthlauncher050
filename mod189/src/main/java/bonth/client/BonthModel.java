package bonth.client;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Modelo del jugador con emotes: despues de colocarlo como siempre, el emote mueve las partes y la ropa las sigue. */
public class BonthModel extends ModelPlayer {
    /** Altura del pivote de los brazos (2 normal, 2.5 delgados): el emote del bote baja el cuerpo y aqui se devuelve. */
    private final float armY;
    public BonthModel(float size, boolean slim) {
        super(size, slim); armY = bipedRightArm.rotationPointY;
        // codos y rodillas (como Lunar): cada brazo / pierna en dos mitades de 6 px con la skin y la manga / el pantalon encima;
        // la de abajo es hija de la de arriba y gira en el codo / la rodilla
        int w = slim ? 3 : 4;
        int[][] uv = {{40, 16, 40, 32}, {32, 48, 48, 48}, {0, 16, 0, 32}, {16, 48, 0, 48}};
        for (int i = 0; i < 4; i++) {
            boolean arm = i < 2; int dx = arm ? w : 4;
            float x0 = !arm ? -2f : i == 0 ? (slim ? -2f : -3f) : -1f, y0 = arm ? -2f : 0f, cx = x0 + dx / 2f;
            ModelRenderer up = new ModelRenderer(this, uv[i][0], uv[i][1]);
            up.addBox(x0, y0, -2f, dx, 6, 4, 0f);
            up.setTextureOffset(uv[i][2], uv[i][3]); up.addBox(x0, y0, -2f, dx, 6, 4, 0.25f);
            ModelRenderer lo = new ModelRenderer(this, uv[i][0], uv[i][1] + 6);
            lo.addBox(-dx / 2f, 0f, -2f, dx, 6, 4, 0f);
            lo.setTextureOffset(uv[i][2], uv[i][3] + 6); lo.addBox(-dx / 2f, 0f, -2f, dx, 6, 4, 0.25f);
            lo.setRotationPoint(cx, y0 + 6f, 0f);
            up.addChild(lo);
            UP[i] = up; LO[i] = lo;
        }
    }
    private final ModelRenderer[] UP = new ModelRenderer[4], LO = new ModelRenderer[4];
    /** Angulos (radianes) del codo / rodilla que pone el emote; null = esa parte no se dobla. */
    final float[][] bend = new float[4][];

    @Override
    public void render(Entity entity, float a, float b, float c, float d, float e, float scale) {
        ModelRenderer[][] vanilla = {{bipedRightArm, bipedRightArmwear}, {bipedLeftArm, bipedLeftArmwear}, {bipedRightLeg, bipedRightLegwear}, {bipedLeftLeg, bipedLeftLegwear}};
        boolean[] was = new boolean[8];
        for (int i = 0; i < 4; i++) {
            was[i * 2] = vanilla[i][0].showModel; was[i * 2 + 1] = vanilla[i][1].showModel;
            if (bend[i] != null) { vanilla[i][0].showModel = false; vanilla[i][1].showModel = false; }
        }
        try { super.render(entity, a, b, c, d, e, scale); }
        finally { for (int i = 0; i < 4; i++) { vanilla[i][0].showModel = was[i * 2]; vanilla[i][1].showModel = was[i * 2 + 1]; } }
        for (int i = 0; i < 4; i++) {
            if (bend[i] == null || !was[i * 2]) continue;
            ModelRenderer src = vanilla[i][0], up = UP[i], lo = LO[i];
            up.rotationPointX = src.rotationPointX; up.rotationPointY = src.rotationPointY; up.rotationPointZ = src.rotationPointZ;
            up.rotateAngleX = src.rotateAngleX; up.rotateAngleY = src.rotateAngleY; up.rotateAngleZ = src.rotateAngleZ;
            lo.rotateAngleX = bend[i][0]; lo.rotateAngleY = bend[i][1]; lo.rotateAngleZ = bend[i][2];
            up.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        for (int i = 0; i < 4; i++) bend[i] = null;
        // Minecraft 1.8.9 no reinicia estos pivotes en cada cuadro: el emote del bote los mueve y aqui vuelven a su sitio
        bipedBody.rotationPointY = 0f; bipedRightArm.rotationPointY = armY; bipedLeftArm.rotationPointY = armY;
        bipedHead.rotationPointX = 0f; bipedHead.rotationPointZ = 0f; bipedBody.rotationPointX = 0f; bipedBody.rotationPointZ = 0f; bipedRightLeg.rotationPointX = -1.9f; bipedLeftLeg.rotationPointX = 1.9f; // los emotes Street Baller y Bull los mueven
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
