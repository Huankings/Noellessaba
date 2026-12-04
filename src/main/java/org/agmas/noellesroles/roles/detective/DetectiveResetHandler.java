package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.api.event.GameEvents;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 勘察资料跟随侦探的任期，击杀记录跟随整个回合。 */
public final class DetectiveResetHandler {
    private DetectiveResetHandler() {}

    public static void init() {
        ResetPlayerEvent.EVENT.register(player -> DetectivePlayerComponent.KEY.get(player).reset());
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> {
            clearPlayers(world);
            DetectiveWorldComponent.KEY.get(world).beginRound();
        });
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(DetectiveResetHandler::endRound);
        GameEvents.BEFORE_GAME_STOP.register(DetectiveResetHandler::endRound);
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, playerId, oldRole, newRole) -> {
            if (oldRole == NoellesRoleRegistry.DETECTIVE || newRole == NoellesRoleRegistry.DETECTIVE) {
                var player = world.getPlayerByUuid(playerId);
                if (player != null) {
                    DetectivePlayerComponent.KEY.get(player).reset();
                }
            }
        });
    }

    private static void endRound(ServerWorld world) {
        DetectiveWorldComponent.KEY.get(world).endRound();
        clearPlayers(world);
    }

    private static void clearPlayers(ServerWorld world) {
        world.getPlayers().forEach(player -> DetectivePlayerComponent.KEY.get(player).reset());
    }
}
