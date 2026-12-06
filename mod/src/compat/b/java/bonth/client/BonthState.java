package bonth.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;

/** Guarda en el "estado de render" de un jugador de que jugador viene (para saber que cosmeticos y emote le tocan). */
public interface BonthState {
    AbstractClientPlayerEntity bonth$player();
    void bonth$set(AbstractClientPlayerEntity p);

    /** Jugador de este estado: primero lo que guardo el mixin; si el mixin no encajo en esta version, se busca por el id de la entidad. */
    static AbstractClientPlayerEntity of(Object state) {
        if (state instanceof BonthState bs && bs.bonth$player() != null) return bs.bonth$player();
        if (state instanceof PlayerEntityRenderState s) {
            var w = MinecraftClient.getInstance().world;
            if (w != null && w.getEntityById(s.id) instanceof AbstractClientPlayerEntity a) return a;
        }
        return null;
    }
}
