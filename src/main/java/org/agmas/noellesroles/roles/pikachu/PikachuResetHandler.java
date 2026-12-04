package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.api.event.GameEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

public final class PikachuResetHandler {
    private PikachuResetHandler() {}

    public static void init() {
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> resetWorld(world));
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(PikachuResetHandler::resetWorld);
        GameEvents.BEFORE_GAME_STOP.register(PikachuResetHandler::resetWorld);
        ResetPlayerEvent.EVENT.register(player -> {
            if (player instanceof ServerPlayerEntity server) resetPlayer(server);
        });
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, id, oldRole, newRole) -> {
            // 临时身份覆盖不触发此事件；离开正式职业时才清本人的技能，身上的他人效果照常计时。
            if (oldRole != NoellesRoleRegistry.PIKACHU || newRole == oldRole
                    || TimekeeperSnapshotApi.isRewinding(world)) return;
            if (world.getPlayerByUuid(id) instanceof ServerPlayerEntity player) {
                PikachuPlayerComponent.KEY.get(player).clearAbility();
            }
        });
        // 目标掉线等同退出效果，保留停留在同一局的本人冷却。这里不生成自然到期的回放。
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                PikachuPlayerComponent.KEY.get(handler.player).clearEffects());
    }

    private static void resetWorld(ServerWorld world) {
        world.getPlayers().forEach(PikachuResetHandler::resetPlayer);
    }

    private static void resetPlayer(ServerPlayerEntity player) {
        PikachuPlayerComponent state = PikachuPlayerComponent.KEY.get(player);
        state.clearAbility();
        state.clearEffects();
    }
}
