package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;

import java.util.UUID;

/** 全场确认击杀记录与侦探死亡清理。 */
public final class DetectiveDeathHandler {
    private DetectiveDeathHandler() {}

    public static void init() {
        DeathApi.registerAfterAttempt(NoellesRolesCore.id("detective/confirmed_kill"),
                DeathApi.PRIORITY_POST_CONFIRMED_DEATH + DetectiveConstants.DEATH_PRIORITY_OFFSET, context -> {
                    // 在时间狭缝和魔法少女恢复特殊存活授权前记下这次已成立的死亡。
                    var victim = context.serverVictim();
                    if (victim == null || !context.confirmedDeath()) {
                        return;
                    }
                    var world = victim.getServerWorld();
                    if (GameWorldComponent.KEY.get(world).getGameStatus() != GameWorldComponent.GameStatus.ACTIVE
                            || TimekeeperWorldComponent.KEY.get(world).isRewinding()) {
                        return;
                    }
                    DetectivePlayerComponent.KEY.get(victim).reset();
                    UUID killer = context.attributedKillerUuid();
                    // 无尸体的真实死亡、离线毒发也沿用本次死亡的归因。
                    if (killer != null && !victim.getUuid().equals(killer)) {
                        DetectiveWorldComponent.KEY.get(world).recordKill(killer);
                    }
                });
    }
}
