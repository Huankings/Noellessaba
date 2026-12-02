package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.api.event.GameEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.harpymodloader.events.ResetPlayerEvent;

/** 静语者施加的沉默状态玩家硬重置规则。 */
public final class MuzzlerResetHandler {
    private MuzzlerResetHandler() {}
    public static void init() {
        ResetPlayerEvent.EVENT.register(player -> {
            SilencePlayerComponent.KEY.get(player).reset();
            if (player instanceof ServerPlayerEntity serverPlayer) MuzzlerAbility.clearPlayer(serverPlayer);
        });
        // 在读结算快照、停局改模式前清掉双方的状态。普通断线也不能把静语带到下一次登录。
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(MuzzlerAbility::clearWorld);
        GameEvents.BEFORE_GAME_STOP.register(MuzzlerAbility::clearWorld);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                MuzzlerAbility.clearRelationships(handler.player, handler.player.getServerWorld()));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
                (player, origin, destination) -> MuzzlerAbility.clearRelationships(player, origin));
    }
}
