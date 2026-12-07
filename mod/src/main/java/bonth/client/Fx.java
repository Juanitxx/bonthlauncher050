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
            default -> null;
        };
    }

    public static void tick(MinecraftClient mc) {
        Emotes.tick(mc);
        Cloud.tick(mc);
        if (mc.world == null || mc.player == null) return;
        t++;
        if (t % 3 != 0) return;
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            Look look = Looks.accessories(p);
            if (look == null || look.particle == null || p.isInvisible() || p.squaredDistanceTo(mc.player) > 48 * 48) continue;
            ParticleEffect fx = effect(look.particle);
            if (fx == null) continue;
            double a = t * 0.25;
            Compat.particle(mc.world, fx, p.getX() + Math.cos(a) * 0.8, p.getY() + 0.2 + (t % 40) / 20.0, p.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
        }
    }
}
