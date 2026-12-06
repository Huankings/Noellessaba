package org.agmas.noellesroles.client.roles.spring_trap;

import dev.doctor4t.wathe.api.client.gui.CrosshairHudApi;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapConstants;
import org.jetbrains.annotations.NotNull;

/**
 * 弹簧陷阱斧类准心。
 */
public final class SpringTrapAxeCrosshair {
    private SpringTrapAxeCrosshair() {
    }

    public static void register() {
        CrosshairHudApi.registerProvider(
                NoellesRolesCore.id("crosshair/spring_trap_axes"),
                CrosshairHudApi.DEFAULT_PRIORITY + 50,
                SpringTrapAxeCrosshair::render
        );
    }

    private static @NotNull CrosshairHudApi.Result render(@NotNull CrosshairHudApi.Context context) {
        if (context.mainHandStack().isOf(ModItems.BLOOD_AXE)) {
            boolean coolingDown = context.player().getItemCooldownManager().isCoolingDown(ModItems.BLOOD_AXE)
                    && !GameFunctions.isPlayerSpectatingOrCreative(context.player());
            boolean target = !coolingDown && hasTarget(context.player(), SpringTrapConstants.BLOOD_AXE_TARGET_RANGE);
            float progress = context.player().isUsingItem() && context.player().getActiveItem().isOf(ModItems.BLOOD_AXE)
                    ? Math.min(1.0F, context.player().getItemUseTime() / (float) SpringTrapConstants.BLOOD_AXE_MIN_USE_TICKS)
                    : 1.0F - context.player().getItemCooldownManager().getCooldownProgress(ModItems.BLOOD_AXE, context.tickDelta());
            CrosshairHudApi.renderKnifeProgressCrosshair(context, target, target && progress >= 1.0F, progress);
            return CrosshairHudApi.Result.HANDLED;
        }

        if (context.mainHandStack().isOf(ModItems.COLORFUL_AXE)) {
            boolean target = hasTarget(context.player(), SpringTrapConstants.COLORFUL_AXE_TARGET_RANGE);
            CrosshairHudApi.renderBatProgressCrosshair(context, target, target, 1.0F);
            return CrosshairHudApi.Result.HANDLED;
        }
        return CrosshairHudApi.Result.PASS;
    }

    private static boolean hasTarget(PlayerEntity player, double range) {
        // 显示和真实挥击使用相同的近战遮挡。更近的伪装目标可以命中，但准心不会显示为锁定。
        return WeaponTargetingApi.isSameEntityTarget(WeaponTargetingApi.getVisibleAlivePlayerTarget(player, range),
                WeaponTargetingApi.getAttackableAlivePlayerTarget(player, range));
    }
}
