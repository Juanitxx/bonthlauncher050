package bonth.client.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;

/** Guarda en el "estado de render" de un jugador de que jugador viene (para saber que cosmeticos y emote le tocan). */
public interface BonthState {
    AbstractClientPlayerEntity bonth$player();
    void bonth$set(AbstractClientPlayerEntity p);
}
