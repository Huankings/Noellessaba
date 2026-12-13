package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeProfile;
import dev.doctor4t.wathe.api.psycho.PsychoShieldResult;
import dev.doctor4t.wathe.api.psycho.PsychoVisualSettings;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.NoellesRolesSounds;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import java.util.List;

/** 宽恕时刻的服务端状态始终以 Wathe profile 为准，亡命时刻只抢占客户端音乐。 */
public final class FriskPsychoHandler {
    public static final Identifier PROFILE_ID = NoellesRolesCore.id("forgive_time");
    private FriskPsychoHandler() {}

    public static void init() {
        PsychoModeApi.registerProfile(PsychoModeProfile.copyOf(PsychoModeApi.createDefaultProfile(), PROFILE_ID)
                .nameTranslationKey("psycho_mode.noellesroles.frisk")
                .shieldNameTranslationKey("psycho_shield.noellesroles.frisk")
                .endEventId(Wathe.id("psycho_mode_end"))
                .durationTicks(FriskConstants.FORGIVE_TIME_DURATION_TICKS)
                .cooldownItem(ModItems.FORGIVE_TIME)
                .armour(FriskConstants.ARMOUR)
                .grantedItems(List.of(ModItems.FORGIVE_BAT.getDefaultStack()))
                // 交还 BatAttackApi 自定义命中，严禁同时使用普通疯魔的致死判定。
                .meleeKill(false, GameConstants.DeathReasons.BAT)
                .backgroundSound(NoellesRolesSounds.AMBIENT_HOPES_AND_DREAMS, true)
                .visualSettings(PsychoVisualSettings.skin(NoellesRolesCore.id("textures/entity/frisk.png"),
                        NoellesRolesCore.id("textures/entity/frisk_thin.png"), true))
                .build());

        PsychoModeApi.registerShieldRule(NoellesRolesCore.id("frisk/shield"), FriskConstants.SHIELD_PRIORITY, context -> {
            if (!PROFILE_ID.equals(context.profile().id())) return PsychoShieldResult.PASS;
            // 被标记者造成的坠车已在早期拦截。其余坠车穿盾，其他 Wathe 死因一律拦下。
            if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(context.deathReason())) return PsychoShieldResult.BYPASS;
            // Wathe 在 BLOCK 后统一扣一层，先补足这次抵扣量，连续多次命中也不会出现空盾窗口。
            var victim = context.victim();
            int missing = FriskConstants.ARMOUR + 1 - PsychoModeApi.getArmour(victim);
            if (missing > 0) PsychoModeApi.addArmourLayers(victim, PROFILE_ID, missing);
            FriskPlayerComponent.KEY.get(victim).flash();
            return PsychoShieldResult.BLOCK;
        });
    }

    public static boolean isActive(PlayerEntity player) {
        return PsychoModeApi.isActive(player, PROFILE_ID);
    }

    public static boolean start(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity owner) || !FriskAbility.canAct(owner)
                || !PlayerParticipationApi.canUseShop(owner)
                || player.getItemCooldownManager().isCoolingDown(ModItems.FORGIVE_TIME)
                || !PsychoModeApi.start(player, PROFILE_ID)) return false;
        // start 内先验证锁栏空位和现有 profile；成功后才施加所有配套收益与冷却。
        PlayerStaminaApi.fillStamina(player);
        player.getItemCooldownManager().set(ModItems.FORGIVE_TIME, FriskConstants.FORGIVE_TIME_COOLDOWN_TICKS);
        var state = FriskPlayerComponent.KEY.get(player);
        var old = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        int duration = FriskConstants.FORGIVE_TIME_DURATION_TICKS;
        if (old == null || (!old.isInfinite() && old.getDuration() < duration
                && old.getAmplifier() == FriskConstants.NIGHT_VISION_AMPLIFIER)) {
            state.previousVisionTicks = old == null ? 0 : old.getDuration();
            state.nightVisionTicks = duration;
            player.addStatusEffect(vision(duration));
        }
        return true;
    }

    private static StatusEffectInstance vision(int duration) {
        return new StatusEffectInstance(StatusEffects.NIGHT_VISION, duration,
                FriskConstants.NIGHT_VISION_AMPLIFIER, false, false, true);
    }

    /** 只回收与发放记录仍相符的效果，强制结束时接回原先尚未到期的夜视。 */
    static void updateVision(ServerPlayerEntity player, FriskPlayerComponent state, boolean end) {
        if (state.nightVisionTicks <= 0) return;
        var current = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (current == null || current.getAmplifier() != FriskConstants.NIGHT_VISION_AMPLIFIER
                || Math.abs(current.getDuration() - state.nightVisionTicks) > 1) {
            state.nightVisionTicks = state.previousVisionTicks = 0;
            return;
        }
        state.previousVisionTicks = Math.max(0, state.previousVisionTicks + current.getDuration() - state.nightVisionTicks);
        state.nightVisionTicks = current.getDuration();
        if (!end) return;
        player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        if (state.previousVisionTicks > 0) player.addStatusEffect(vision(state.previousVisionTicks));
        state.nightVisionTicks = state.previousVisionTicks = 0;
    }
}
