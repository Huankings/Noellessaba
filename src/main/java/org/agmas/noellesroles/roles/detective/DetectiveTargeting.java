package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;
import org.jetbrains.annotations.Nullable;

/** 提示与实际操作共享距离、遮挡和准心候选的判定。 */
public final class DetectiveTargeting {
    private DetectiveTargeting() {}

    public static boolean isActiveDetective(PlayerEntity player) {
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
                && game.isRole(player, NoellesRoleRegistry.DETECTIVE)
                && GameFunctions.isPlayerAliveAndSurvival(player);
    }

    public static boolean canInvestigate(PlayerEntity player) {
        return isActiveDetective(player) && !TimekeeperWorldComponent.KEY.get(player.getWorld()).isRewinding();
    }

    public static @Nullable PlayerEntity lookedAtPlayer(PlayerEntity viewer) {
        return lookedAtEntity(viewer, DetectiveConstants.TARGET_RANGE) instanceof PlayerEntity target
                && GameFunctions.isPlayerAliveAndSurvival(target) ? target : null;
    }

    public static @Nullable PlayerBodyEntity lookedAtBody(PlayerEntity viewer) {
        return lookedAtEntity(viewer, DetectiveConstants.BODY_RANGE) instanceof PlayerBodyEntity body
                && TargetVisibilityApi.canInteractWithBody(viewer, body) ? body : null;
    }

    private static @Nullable Entity lookedAtEntity(PlayerEntity viewer, float range) {
        // 可选中的活人和尸体都会占据准心，不能透过前面的实体去勘察后方目标。
        if (ProjectileUtil.getCollision(viewer, entity -> {
            if (entity instanceof PlayerBodyEntity body) {
                return TargetVisibilityApi.canTargetBody(viewer, body);
            }
            return entity instanceof PlayerEntity target
                    && GameFunctions.isPlayerAliveAndSurvival(target)
                    && TargetVisibilityApi.canTargetPlayer(viewer, target);
        }, range) instanceof EntityHitResult hit) {
            return hit.getEntity();
        }
        return null;
    }
}
