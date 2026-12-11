package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.BlockItem;
import org.joml.Quaternionf;

import java.util.HashMap;

/** Item Physics (como el de Lunar): los objetos tirados caen acostados en el suelo, giran en el aire y no flotan.
 *  Solo cambia como se dibujan: nada de la fisica real del juego. ItemPhysicsMixin llama aqui desde el render de vanilla. */
public final class ItemPhysics {
    /** Por objeto tirado (llave = su desfase unico): {en el suelo, es bloque, id}. Se llena 20 veces por segundo. */
    private static final HashMap<Integer, int[]> DATA = new HashMap<>();
    /** Objeto que se esta dibujando ahora: {en el suelo, es bloque, id} + edad y desfase para quitar el rebote. */
    private static int[] cur;
    private static float curAge, curOff;

    private ItemPhysics() {}

    public static boolean on() { return Module.ITEMPHYSICS.on(); }

    public static void tick(MinecraftClient mc) {
        DATA.clear();
        if (!on() || mc.world == null || mc.player == null) return;
        int n = 0;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof ItemEntity it) || e.squaredDistanceTo(mc.player) > 64 * 64) continue;
            DATA.put(Float.floatToIntBits(it.uniqueOffset), info(it));
            if (++n > 600) break;
        }
    }

    private static int[] info(ItemEntity it) {
        return new int[]{it.isOnGround() && !it.isTouchingWater() ? 1 : 0, it.getStack().getItem() instanceof BlockItem ? 1 : 0, it.getId()};
    }

    /** Versiones viejas: el render pide el giro al propio objeto. */
    public static float spin(ItemEntity e, float tickDelta) {
        float age = e.age + tickDelta;
        cur = on() ? info(e) : null; curAge = age; curOff = e.uniqueOffset;
        return age / 20.0F + e.uniqueOffset;
    }

    /** Versiones nuevas (estados de render): solo llega la edad y el desfase. */
    public static float spin(float age, float off) {
        cur = on() ? DATA.get(Float.floatToIntBits(off)) : null; curAge = age; curOff = off;
        return age / 20.0F + off;
    }

    /** Reemplaza el giro de vanilla (vuelta lenta + rebote) por el de item physics. */
    public static boolean rotate(MatrixStack m) {
        int[] d = cur; cur = null;
        if (d == null) return false;
        float bob = (float) Math.sin(curAge / 10.0F + curOff) * 0.1F + 0.1F;
        boolean ground = d[0] == 1, block = d[1] == 1;
        float yaw = (float) Math.toRadians((d[2] * 47) % 360);
        if (ground) {
            m.translate(0.0F, -bob - (block ? 0.0F : 0.13F), 0.0F);
            m.multiply(new Quaternionf().rotationY(yaw));
            if (!block) m.multiply(new Quaternionf().rotationX((float) (Math.PI / 2)));
        } else {
            m.translate(0.0F, -bob, 0.0F);
            double speed = Module.ITEMPHYSICS.num("speed");
            float t = (float) ((System.nanoTime() / 1.0e9 * speed * Math.PI * 2 + d[2]) % (Math.PI * 2));
            m.multiply(new Quaternionf().rotationY(yaw));
            m.multiply(new Quaternionf().rotationX(t));
        }
        return true;
    }
}
