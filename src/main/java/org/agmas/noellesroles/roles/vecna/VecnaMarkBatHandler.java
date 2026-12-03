package org.agmas.noellesroles.roles.vecna;

import dev.doctor4t.wathe.api.combat.BatAttackApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.GameRecordTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 维克那标记球棒的 Wathe 命中规则。 */
public final class VecnaMarkBatHandler {
    private VecnaMarkBatHandler() {
    }

    public static void init() {
        BatAttackApi.registerBat(ModItems.MARK_BAT, (player, stack) -> resolveMode(player),
                VecnaMarkBatHandler::markTarget);
    }

    private static BatAttackApi.HitMode resolveMode(PlayerEntity attacker) {
        // 观看时保持原版旁观语义。历史回溯暂停期间，同样不让球棒产生任何新命中。
        if (attacker.isSpectator() || (attacker instanceof ServerPlayerEntity serverAttacker
                && TimekeeperSnapshotApi.isRewinding(serverAttacker.getServerWorld()))) {
            return BatAttackApi.HitMode.DISABLED;
        }

        if (GameFunctions.isPlayerSpectatingOrCreative(attacker)) {
            return BatAttackApi.HitMode.DEBUG_LETHAL;
        }

        GameWorldComponent game = GameWorldComponent.KEY.get(attacker.getWorld());
        if (!GameFunctions.isPlayerAliveAndSurvival(attacker)
                || !game.isRunning() || !game.isRole(attacker, NoellesRoleRegistry.VECNA)
                || !PsychoModeApi.isActive(attacker, VecnaPsychoHandler.PROFILE_ID)) {
            return BatAttackApi.HitMode.DISABLED;
        }
        return VecnaConstants.MARK_BAT_LETHAL ? BatAttackApi.HitMode.LETHAL : BatAttackApi.HitMode.CUSTOM;
    }

    private static void markTarget(BatAttackApi.HitContext hit) {
        // Wathe 已校验蓄力和可攻击的存活目标。只在新永久标记成立时发奖、写回放。
        if (VecnaPlayerComponent.KEY.get(hit.target()).applyPermanentMark(hit.attacker())) {
            PlayerShopComponent.KEY.get(hit.attacker()).addToBalance(VecnaConstants.MARK_BAT_REWARD_COINS);
            GameRecordManager.event(GameRecordTypes.GLOBAL_EVENT)
                    .actor(hit.attacker())
                    .target(hit.target())
                    .put("event", NoellesEventIds.VECNA_BAT_MARK_APPLIED_EVENT.toString())
                    .record();
        }
    }
}
