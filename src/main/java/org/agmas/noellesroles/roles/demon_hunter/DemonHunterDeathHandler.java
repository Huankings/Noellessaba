package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.death.DeathContext;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 只在真实玩家被标记为正式死亡时消费爪印并判断击杀者。 */
public final class DemonHunterDeathHandler {
    private DemonHunterDeathHandler() {
    }

    public static void init() {
        DeathApi.registerAfterMarkedDead(NoellesRolesCore.id("demon_hunter/death"),
                DeathApi.PRIORITY_DEATH_PROCESS_STATE - DemonHunterConstants.DEATH_PRIORITY_OFFSET,
                DemonHunterDeathHandler::afterMarkedDead);
    }

    private static void afterMarkedDead(DeathContext context) {
        ServerPlayerEntity victim = context.serverVictim();
        if (victim == null || context.isProxyDeath()) return;
        DemonHunterPlayerComponent victimState = DemonHunterPlayerComponent.KEY.get(victim);
        boolean victimMarked = victimState.isMarked();
        // 此时正式死亡已确定，时间狭缝还没有恢复特殊存活授权。
        victimState.clear();
        DemonHunterPsychoHandler.finish(victim, true);

        ServerPlayerEntity killer = context.serverKiller();
        if (killer == null || killer == victim || !DemonHunterRules.isPlaying(killer)
                || !DemonHunterRules.isHostile(killer) || !PsychoModeApi.isActive(killer)) return;
        DemonHunterPlayerComponent killerState = DemonHunterPlayerComponent.KEY.get(killer);
        if (victimMarked) {
            killerState.root(DemonHunterConstants.VICTIM_MARK_ROOT);
            DemonHunterReplay.record(NoellesEventIds.DEMON_MARK_VICTIM_ROOT, killer, victim);
        } else if (killerState.isMarked()) {
            killerState.root(DemonHunterConstants.KILLER_MARK_ROOT);
            DemonHunterReplay.record(NoellesEventIds.DEMON_MARK_SELF_ROOT, killer, null);
        }
    }
}
