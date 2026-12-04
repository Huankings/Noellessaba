package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class PikachuDeathHandler {
    private PikachuDeathHandler() {}

    public static void init() {
        DeathApi.registerBeforeMoodReset(NoellesRolesCore.id("pikachu/drop_revolver"), DeathApi.PRIORITY_POST_CONFIRMED_DEATH, context -> {
            var victim = context.serverVictim();
            if (victim == null || !context.deathRecorded() || context.isProxyDeath()
                    || !isAssignedPikachu(victim) || TimekeeperSnapshotApi.isRewinding(victim.getServerWorld())) return;
            var game = GameWorldComponent.KEY.get(victim.getWorld());
            if (!game.isRunning()) return;

            // 正式职业在招募期间仍是皮卡丘。仅补上缺少的左轮，随身已有的由 Wathe 正常死亡流程掉落。
            if (!victim.getInventory().contains(stack -> stack.isOf(WatheItems.REVOLVER) && !context.retainsItem(stack))) {
                victim.dropItem(WatheItems.REVOLVER.getDefaultStack(), true, false);
            }
        });
    }

    /** 招募成功当下补掉一把左轮。已持有时由杀手皇后的正常缴枪流程掉落。 */
    public static void onRecruited(ServerPlayerEntity player) {
        if (isAssignedPikachu(player) && !player.getInventory().contains(stack -> stack.isOf(WatheItems.REVOLVER))) {
            player.dropItem(WatheItems.REVOLVER.getDefaultStack(), true, false);
        }
    }

    private static boolean isAssignedPikachu(ServerPlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).getAssignedRole(player.getUuid()) == NoellesRoleRegistry.PIKACHU;
    }
}
