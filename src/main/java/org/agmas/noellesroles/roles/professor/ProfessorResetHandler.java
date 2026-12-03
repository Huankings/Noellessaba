package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.event.GameEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 只清理死亡/退局玩家自身状态，其他人身上由其投喂的药效不受影响。 */
public final class ProfessorResetHandler {
    private ProfessorResetHandler() {}

    public static void init() {
        DeathApi.registerAfterMarkedDead(NoellesRolesCore.id("professor_death_reset"),
                DeathApi.DEFAULT_PRIORITY, context -> {
                    if (context.serverVictim() != null && !context.isProxyDeath()) clearPlayer(context.serverVictim());
                });
        ResetPlayerEvent.EVENT.register(player -> {
            if (player instanceof ServerPlayerEntity serverPlayer) clearPlayer(serverPlayer);
        });
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(ProfessorResetHandler::clearWorld);
        GameEvents.BEFORE_GAME_STOP.register(ProfessorResetHandler::clearWorld);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clearPlayer(handler.getPlayer()));
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, uuid, previous, next) -> {
            // 目标状态只向当前教授与本人开放；新教授需立刻收到已存在药效的视图。
            if (previous == NoellesRoleRegistry.PROFESSOR || next == NoellesRoleRegistry.PROFESSOR) {
                for (ServerPlayerEntity target : world.getPlayers()) {
                    ProfessorEffectComponent state = ProfessorEffectComponent.KEY.get(target);
                    if (state.latest() != null) state.sync();
                }
            }
        });
    }

    private static void clearWorld(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) clearPlayer(player);
    }

    private static void clearPlayer(ServerPlayerEntity player) {
        ProfessorEffectComponent.KEY.get(player).clear();
        ProfessorCooldownComponent.KEY.get(player).clear();
    }
}
