package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.combat.BatAttackApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;

/** 普通命中与无蓄力调试共享非致死回调，Wathe 负责蓄力、准心、射程、遮挡和声音。 */
public final class FriskForgiveBatHandler {
    private FriskForgiveBatHandler() {}

    public static void init() {
        BatAttackApi.registerBat(ModItems.FORGIVE_BAT, (player, stack) -> {
            if (player.isSpectator() || GameWorldComponent.KEY.get(player.getWorld()).getGameStatus()
                    != GameWorldComponent.GameStatus.ACTIVE || (player instanceof ServerPlayerEntity server
                    && TimekeeperSnapshotApi.isRewinding(server.getServerWorld()))) return BatAttackApi.HitMode.DISABLED;
            if (GameFunctions.isPlayerSpectatingOrCreative(player)) return BatAttackApi.HitMode.DEBUG_CUSTOM;
            return FriskAbility.isFrisk(player) && FriskPsychoHandler.isActive(player)
                    ? BatAttackApi.HitMode.CUSTOM : BatAttackApi.HitMode.DISABLED;
        }, hit -> {
            if (!FriskAbility.living(hit.target())) return;
            // 先记命中再写转职。击中好人同样有命中事件，但不产生死亡或奖励。
            GameRecordManager.recordItemHit(hit.attacker(), hit.stack(), hit.target(), null);
            FriskConversionHandler.forgive(hit.attacker(), hit.target());
        });
    }
}
