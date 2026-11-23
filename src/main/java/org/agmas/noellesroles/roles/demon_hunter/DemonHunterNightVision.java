package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import org.jetbrains.annotations.Nullable;

/** 以猎魔时刻的剩余时间提供原版夜视，并记录本职业发放的效果。 */
final class DemonHunterNightVision {
    private DemonHunterNightVision() {
    }

    static void reconcile(PlayerEntity player) {
        DemonHunterPlayerComponent state = DemonHunterPlayerComponent.KEY.get(player);
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        int remaining = PsychoModeApi.getRemainingTicks(player);
        if (remaining <= 0) return;

        if (current == null) {
            // 药水或停电已经提供夜视时先由原效果覆盖，消失后再补到时刻结束。
            state.setOwnsMomentNightVision(player.addStatusEffect(createEffect(remaining)));
        } else if (state.ownsMomentNightVision()) {
            if (!hasMomentAppearance(current)) {
                // 原版会合并同种药水。如果另一来源修改了效果，交还归属，结束时保留它。
                state.setOwnsMomentNightVision(false);
            } else if (Math.abs(current.getDuration() - remaining) > DemonHunterConstants.MOMENT_NIGHT_VISION_TICK_TOLERANCE) {
                // 回溯或 profile 时长变更后按实际剩余时长校正。普通 tick 无需重复发效果包。
                player.setStatusEffect(createEffect(remaining), null);
            }
        }
    }

    static void clear(PlayerEntity player) {
        DemonHunterPlayerComponent state = DemonHunterPlayerComponent.KEY.get(player);
        if (!state.ownsMomentNightVision()) return;
        state.setOwnsMomentNightVision(false);
        if (hasMomentAppearance(player.getStatusEffect(StatusEffects.NIGHT_VISION))) {
            player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    private static StatusEffectInstance createEffect(int ticks) {
        // 环境效果保留夜视图标，不播放粒子。此组合也可在回溯复制药水实例后识别来源。
        return new StatusEffectInstance(StatusEffects.NIGHT_VISION, ticks,
                DemonHunterConstants.MOMENT_NIGHT_VISION_AMPLIFIER, true, false, true);
    }

    private static boolean hasMomentAppearance(@Nullable StatusEffectInstance effect) {
        return effect != null && effect.getAmplifier() == DemonHunterConstants.MOMENT_NIGHT_VISION_AMPLIFIER
                && effect.isAmbient() && !effect.shouldShowParticles() && effect.shouldShowIcon();
    }
}
