package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 右键尸体时结算血迹勘察，客户端的提示不参与结算。 */
public final class DetectiveBodyExamineHandler {
    private DetectiveBodyExamineHandler() {}

    public static void init() {
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!(entity instanceof PlayerBodyEntity body) || hand != Hand.MAIN_HAND
                    || !(player instanceof ServerPlayerEntity detective)
                    || !DetectiveTargeting.canInvestigate(detective)) {
                return ActionResult.PASS;
            }
            DetectivePlayerComponent state = DetectivePlayerComponent.KEY.get(detective);
            if (state.bodyCooldown() > 0 || body.getPlayerUuid() == null
                    || DetectiveTargeting.lookedAtBody(detective) != body) {
                return ActionResult.PASS;
            }

            // 人工尸体按无凶手处理，自杀也不能留下指向另一名玩家的血迹。
            UUID killer = body.isSynthetic() ? null : body.getKillerUuid()
                    .filter(id -> !id.equals(body.getPlayerUuid())).orElse(null);
            state.examine(body.getUuid(), killer);
            detective.sendMessage(Text.translatable("tip.noellesroles.detective.body." + distanceResult(detective, killer))
                    .withColor(DetectiveConstants.ROLE_COLOR), true);

            // 使用真实尸体所有者供 Wathe 回放，离线玩家可用尸体快照兜底。
            NbtCompound extra = new NbtCompound();
            extra.putUuid("corpse_owner", body.getPlayerUuid());
            extra.putString("corpse_name", body.getPlayerNameSnapshot());
            extra.putString("corpse_role", body.getPlayerRoleId());
            GameRecordManager.recordGlobalEvent(detective.getServerWorld(), NoellesEventIds.DETECTIVE_BODY_EXAMINED_EVENT, detective, extra);
            return ActionResult.CONSUME;
        });
    }

    private static String distanceResult(ServerPlayerEntity detective, @Nullable UUID killerId) {
        if (killerId == null) {
            return "no_killer";
        }
        if (!(detective.getServerWorld().getPlayerByUuid(killerId) instanceof ServerPlayerEntity killer)
                || !GameFunctions.isPlayerAliveAndSurvival(killer)
                || TimekeeperPlayerComponent.KEY.get(killer).isInTimeRift()) {
            return "gone";
        }
        double distanceSquared = detective.squaredDistanceTo(killer);
        if (distanceSquared <= DetectiveConstants.NEARBY_RADIUS * DetectiveConstants.NEARBY_RADIUS) {
            return "nearby";
        }
        if (distanceSquared <= DetectiveConstants.SURROUNDING_RADIUS * DetectiveConstants.SURROUNDING_RADIUS) {
            return "surrounding";
        }
        return distanceSquared <= DetectiveConstants.DISTANT_RADIUS * DetectiveConstants.DISTANT_RADIUS ? "distant" : "gone";
    }
}
