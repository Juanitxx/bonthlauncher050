package bonth.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;

/** Auras de particulas de los jugadores de Bonth que tengo cerca. */
public final class Fx {
    private static long t;
    private Fx() {}

    private static EnumParticleTypes effect(String id) {
        if ("minecraft:flame".equals(id) || "minecraft:soul_fire_flame".equals(id)) return EnumParticleTypes.FLAME;
        if ("minecraft:end_rod".equals(id) || "minecraft:firework".equals(id)) return EnumParticleTypes.FIREWORKS_SPARK;
        if ("minecraft:heart".equals(id)) return EnumParticleTypes.HEART;
        if ("minecraft:snowflake".equals(id)) return EnumParticleTypes.SNOW_SHOVEL;
        if ("minecraft:note".equals(id)) return EnumParticleTypes.NOTE;
        if ("minecraft:totem_of_undying".equals(id) || "minecraft:happy_villager".equals(id)) return EnumParticleTypes.VILLAGER_HAPPY;
        if ("minecraft:enchant".equals(id)) return EnumParticleTypes.ENCHANTMENT_TABLE;
        if ("minecraft:witch".equals(id)) return EnumParticleTypes.SPELL_WITCH;
        if ("minecraft:electric_spark".equals(id)) return EnumParticleTypes.CRIT_MAGIC;
        if ("minecraft:portal".equals(id)) return EnumParticleTypes.PORTAL;
        if ("minecraft:cloud".equals(id)) return EnumParticleTypes.CLOUD;
        if ("minecraft:soul".equals(id)) return EnumParticleTypes.SMOKE_NORMAL;
        if ("minecraft:crit".equals(id)) return EnumParticleTypes.CRIT;
        return null;
    }

    public static void tick(Minecraft mc) {
        if (mc.theWorld == null || mc.thePlayer == null) return;
        t++;
        if (t % 3 != 0) return;
        int auras = 0;
        for (EntityPlayer ep : mc.theWorld.playerEntities) {
            if (auras >= 10) break;
            if (!(ep instanceof AbstractClientPlayer)) continue;
            AbstractClientPlayer p = (AbstractClientPlayer) ep;
            Look look = Looks.accessories(p);
            if (look == null || look.particle == null || p.isInvisible() || p.getDistanceSqToEntity(mc.thePlayer) > 24 * 24) continue;
            auras++;
            String[] ids = look.particle.split("\\+");
            double a = t * 0.22, rise = (t % 36) / 36.0 * 2.0;
            for (int i = 0; i < ids.length; i++) {
                EnumParticleTypes fx = effect(ids[i]);
                if (fx == null) continue;
                for (int arm = 0; arm < 2; arm++) {
                    double ang = a + Math.PI * arm + i * Math.PI / Math.max(1, ids.length), r = 0.75 + 0.15 * Math.sin(t * 0.1 + arm);
                    mc.theWorld.spawnParticle(fx, p.posX + Math.cos(ang) * r, p.posY + 0.1 + (rise + arm) % 2.0, p.posZ + Math.sin(ang) * r, 0, 0.01, 0);
                }
            }
        }
    }
}
