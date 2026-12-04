package org.agmas.noellesroles.roles.prophet;

import dev.doctor4t.wathe.api.event.GameEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 先知水晶球与巫毒免伤状态的玩家硬重置规则。 */
public final class ProphetResetHandler {
    private ProphetResetHandler() {}
    public static void init() {
        ResetPlayerEvent.EVENT.register(player -> {
            ProphetPlayerComponent.KEY.get(player).reset();
            ProphetSearchComponent.KEY.get(player).reset();
        });
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> clearSearches(world));
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(ProphetResetHandler::clearSearches);
        GameEvents.BEFORE_GAME_STOP.register(ProphetResetHandler::clearSearches);
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, playerId, oldRole, newRole) -> {
            if (oldRole == NoellesRoleRegistry.PROPHET || newRole == NoellesRoleRegistry.PROPHET) {
                var player = world.getPlayerByUuid(playerId);
                if (player != null) {
                    ProphetSearchComponent.KEY.get(player).reset();
                }
            }
        });
        // 查询是短时显示，离线期间的查询不应在重连时延续。
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> ProphetSearchComponent.KEY.get(handler.player).reset());
    }

    private static void clearSearches(ServerWorld world) {
        world.getPlayers().forEach(player -> ProphetSearchComponent.KEY.get(player).reset());
    }
}
