package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 离线、自然结算和手动停局分别收尾。结束回放必须在 Wathe 关闭本局记录前写入。 */
public final class FriskResetHandler {
    private FriskResetHandler() {}

    public static void init() {
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> FriskForgivenessManager.clear(world));
        GameEvents.ON_FINISH_INITIALIZE.register((world, game) -> {
            if (world instanceof ServerWorld server) FriskForgivenessManager.begin(server, game);
        });
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(FriskForgivenessManager::clear);
        GameEvents.BEFORE_GAME_STOP.register(FriskForgivenessManager::clear);
        GameEvents.ON_FINISH_FINALIZE.register((world, game) -> {
            if (world instanceof ServerWorld server) FriskForgivenessManager.clear(server);
        });
        ServerTickEvents.END_WORLD_TICK.register(FriskForgivenessManager::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var player = handler.getPlayer();
            FriskForgivenessManager.invalidate(player);
            if (FriskPsychoHandler.isActive(player)) release(player);
        });
        ResetPlayerEvent.EVENT.register(player -> {
            if (player instanceof ServerPlayerEntity server && FriskPlayerComponent.KEY.get(server).target() != null) {
                release(server);
            }
        });
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, id, previous, next) -> {
            if (previous == NoellesRoleRegistry.FRISK && world.getPlayerByUuid(id) instanceof ServerPlayerEntity owner) {
                release(owner);
            }
        });
    }

    static void release(ServerPlayerEntity owner) {
        FriskForgivenessManager.end(owner);
        var state = FriskPlayerComponent.KEY.get(owner);
        if (FriskPsychoHandler.isActive(owner)) PsychoModeApi.stop(owner, true);
        FriskPsychoHandler.updateVision(owner, state, true);
        state.reset();
    }
}
