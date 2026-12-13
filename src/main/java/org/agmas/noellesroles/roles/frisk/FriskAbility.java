package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import java.util.UUID;

/** 背包只提交选择，死亡和狭缝判定完全在服务端进行，避免列表泄露身份。 */
public final class FriskAbility {
    private FriskAbility() {}

    public static boolean living(PlayerEntity player) {
        return player != null && GameFunctions.isPlayerAliveAndSurvival(player)
                && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift()
                && PlayerParticipationApi.countsForVictory(player)
                && GameWorldComponent.KEY.get(player.getWorld()).getRole(player) != null;
    }

    public static boolean isFrisk(PlayerEntity player) {
        return living(player) && GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.FRISK);
    }

    static boolean canAct(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        return GameWorldComponent.KEY.get(world).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
                && isFrisk(player) && !player.isSpectator() && !TimekeeperSnapshotApi.isRewinding(world)
                && !KillerQueenWorldComponent.KEY.get(world).isRecruited(player.getUuid());
    }

    public static void select(ServerPlayerEntity owner, UUID id) {
        if (!canAct(owner) || owner.getUuid().equals(id)) return;
        var ability = AbilityPlayerComponent.KEY.get(owner);
        var state = FriskPlayerComponent.KEY.get(owner);
        // 时停者刷新冷却也不能叠加或无声覆盖尚未到期的标记。
        if (ability.cooldown > 0 || state.target() != null) return;
        var world = owner.getServerWorld();
        String name = FriskForgivenessManager.name(world, id);
        if (name == null) return;
        var target = world.getPlayerByUuid(id);
        if (!living(target)) {
            ability.setCooldown(FriskConstants.FAILURE_COOLDOWN);
            message(owner, "missing", name);
            FriskReplay.record(owner, id, target == null ? NoellesEventIds.FRISK_OFFLINE : NoellesEventIds.FRISK_FAILED);
            return;
        }
        state.mark(id);
        ability.setCooldown(FriskConstants.SUCCESS_COOLDOWN);
        FriskForgivenessManager.rememberSafePosition(owner);
        FriskReplay.record(owner, id, NoellesEventIds.FRISK_APPLIED);
        // 目标只在亲自触发 Wathe 致死请求后收到提示。
        message(owner, "success", name);
    }

    static void message(ServerPlayerEntity recipient, String key, String name) {
        recipient.sendMessage(Text.translatable("message.noellesroles.frisk." + key, name)
                .withColor(FriskConstants.ROLE_COLOR), true);
    }
}
