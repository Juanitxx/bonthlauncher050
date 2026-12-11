package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Auras de particulas de los jugadores de Bonth que tengo cerca, y el tick de emotes / servidor. */
public class Fx {
    private static long t;

    private static ParticleEffect effect(String id) {
        return switch (id) {
            case "minecraft:flame" -> ParticleTypes.FLAME;
            case "minecraft:soul_fire_flame" -> ParticleTypes.SOUL_FIRE_FLAME;
            case "minecraft:end_rod" -> ParticleTypes.END_ROD;
            case "minecraft:heart" -> ParticleTypes.HEART;
            case "minecraft:snowflake" -> ParticleTypes.SNOWFLAKE;
            case "minecraft:note" -> ParticleTypes.NOTE;
            case "minecraft:totem_of_undying" -> ParticleTypes.TOTEM_OF_UNDYING;
            case "minecraft:enchant" -> ParticleTypes.ENCHANT;
            case "minecraft:happy_villager" -> ParticleTypes.HAPPY_VILLAGER;
            case "minecraft:witch" -> ParticleTypes.WITCH;
            case "minecraft:electric_spark" -> ParticleTypes.ELECTRIC_SPARK;
            case "minecraft:firework" -> ParticleTypes.FIREWORK;
            case "minecraft:portal" -> ParticleTypes.PORTAL;
            case "minecraft:cloud" -> ParticleTypes.CLOUD;
            case "minecraft:soul" -> ParticleTypes.SOUL;
            case "minecraft:crit" -> ParticleTypes.CRIT;
            default -> null;
        };
    }

    public static void tick(MinecraftClient mc) {
        Emotes.tick(mc);
        Cloud.tick(mc);
        ItemPhysics.tick(mc);
        if (mc.world == null || mc.player == null) return;
        t++;
        if (t % 3 != 0) return;
        int auras = 0;
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (auras >= 10) break; // con mucha gente, solo las primeras 10 auras cercanas sueltan particulas
            Look look = Looks.accessories(p);
            if (look == null || look.particle == null || p.isInvisible() || p.squaredDistanceTo(mc.player) > 24 * 24) continue;
            auras++;
            String[] ids = look.particle.split("\\+");
            double a = t * 0.22, rise = (t % 36) / 36.0 * 2.0;
            for (int i = 0; i < ids.length; i++) {
                ParticleEffect fx = effect(ids[i]);
                if (fx == null) continue;
                // Espiral doble que sube alrededor del jugador; cada particula de la aura va en su propio brazo.
                for (int arm = 0; arm < 2; arm++) {
                    double ang = a + Math.PI * arm + i * Math.PI / Math.max(1, ids.length), r = 0.75 + 0.15 * Math.sin(t * 0.1 + arm);
                    Compat.particle(mc.world, fx, p.getX() + Math.cos(ang) * r, p.getY() + 0.1 + (rise + arm) % 2.0, p.getZ() + Math.sin(ang) * r, 0, 0.01, 0);
                }
            }
        }
    }
}
