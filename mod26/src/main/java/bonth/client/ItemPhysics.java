package bonth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import org.joml.Quaternionf;

import java.util.HashMap;

/** Item Physics (como el de Lunar): los objetos tirados caen acostados en el suelo, giran en el aire y no flotan.
 *  Solo cambia como se dibujan: nada de la fisica real del juego. ItemPhysicsMixin llama aqui desde el render de vanilla. */
public final class ItemPhysics {
    /** Por objeto tirado (llave = su desfase unico): {en el suelo, es bloque, id}. Se llena 20 veces por segundo. */
    private static final HashMap<Integer, int[]> DATA = new HashMap<>();
    private static int[] cur;
    private static float curAge, curOff;
    private static java.lang.reflect.Field bob;
    private static boolean bobLooked;

    private ItemPhysics() {}

    public static boolean on() { return Module.ITEMPHYSICS.on(); }

    /** El desfase unico de cada objeto (bobOffs); por reflexion por si cambia de nombre en alguna 26.x. */
    private static float offset(ItemEntity it) {
        if (!bobLooked) {
            bobLooked = true;
            try { bob = ItemEntity.class.getField("bobOffs"); }
            catch (Throwable t) { for (java.lang.reflect.Field f : ItemEntity.class.getFields()) if (f.getType() == float.class && java.lang.reflect.Modifier.isFinal(f.getModifiers()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { bob = f; break; } }
        }
        try { return bob == null ? Float.NaN : bob.getFloat(it); } catch (Throwable t) { return Float.NaN; }
    }

    public static void tick(Minecraft mc) {
        DATA.clear();
        if (!on() || mc.level == null || mc.player == null) return;
        int n = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity it) || e.distanceToSqr(mc.player) > 64 * 64) continue;
            float off = offset(it);
            if (Float.isNaN(off)) return;
            DATA.put(Float.floatToIntBits(off), new int[]{it.onGround() && !it.isInWater() ? 1 : 0, it.getItem().getItem() instanceof BlockItem ? 1 : 0, it.getId()});
            if (++n > 600) break;
        }
    }

    public static void spin(float age, float off) {
        cur = on() ? DATA.get(Float.floatToIntBits(off)) : null; curAge = age; curOff = off;
    }

    /** Reemplaza el giro de vanilla (vuelta lenta + rebote) por el de item physics. false = dejar el de vanilla. */
    public static boolean rotate(PoseStack m) {
        int[] d = cur; cur = null;
        if (d == null) return false;
        float bobY = (float) Math.sin(curAge / 10.0F + curOff) * 0.1F + 0.1F;
        boolean ground = d[0] == 1, block = d[1] == 1;
        float yaw = (float) Math.toRadians((d[2] * 47) % 360);
        if (ground) {
            m.translate(0.0F, -bobY - (block ? 0.0F : 0.13F), 0.0F);
            m.mulPose(new Quaternionf().rotationY(yaw));
            if (!block) m.mulPose(new Quaternionf().rotationX((float) (Math.PI / 2)));
        } else {
            m.translate(0.0F, -bobY, 0.0F);
            double speed = Module.ITEMPHYSICS.num("speed");
            float t = (float) ((System.nanoTime() / 1.0e9 * speed * Math.PI * 2 + d[2]) % (Math.PI * 2));
            m.mulPose(new Quaternionf().rotationY(yaw));
            m.mulPose(new Quaternionf().rotationX(t));
        }
        return true;
    }
}
