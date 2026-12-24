package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.death.DeathContext;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import dev.doctor4t.wathe.game.GameFunctions;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import java.util.HashSet;
import java.util.Set;

/** 强化时减少移动耗体力，并在可消耗护盾挡下第一段伤害时补一次相同的死亡请求。 */
public final class ProfessorPowerHandler {
    private static final ThreadLocal<Set<DeathContext>> EMPOWERED = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> FOLLOW_UP = new ThreadLocal<>();

    private ProfessorPowerHandler() {}

    public static void registerStamina() {
        PlayerStaminaApi.registerConsumptionMultiplier(NoellesRolesCore.id("professor_power"),
                PlayerStaminaApi.DEFAULT_PRIORITY, context ->
                        (context.cause() == PlayerStaminaApi.StaminaConsumptionCause.SPRINT
                                || context.cause() == PlayerStaminaApi.StaminaConsumptionCause.WALK)
                                && ProfessorEffectComponent.KEY.get(context.player()).has(ProfessorReagent.POWER)
                                ? ProfessorConstants.POWER_STAMINA_MULTIPLIER : 1.0F);
    }

    public static void registerDeath() {
        DeathApi.registerBeforeAttempt(NoellesRolesCore.id("professor_power_capture"),
                DeathApi.PRIORITY_DEATH_PROCESS_STATE, ProfessorPowerHandler::capture);
        // 等其他 afterAttempt（含死亡防重入）全部复位，再提交第二段。
        DeathApi.registerAfterAttempt(NoellesRolesCore.id("professor_power_follow_up"),
                Integer.MIN_VALUE, ProfessorPowerHandler::followUp);
    }

    private static void capture(DeathContext context) {
        // 每轮考核每人只请求一次伤害，护盾挡下后即使发动者服用力量试剂也不能补第二次。
        if (org.agmas.noellesroles.registry.NoellesDeathReasons.GOT_FIRED_DEATH_REASON.equals(context.deathReason())
                || org.agmas.noellesroles.registry.NoellesDeathReasons.FAILED_MANAGEMENT_DEATH_REASON.equals(context.deathReason())) return;
        var attacker = context.serverKiller();
        var victim = context.serverVictim();
        if (Boolean.TRUE.equals(FOLLOW_UP.get()) || attacker == null || victim == null || victim == attacker
                || !ProfessorFeeding.isLivingTarget(attacker) || !ProfessorFeeding.isLivingTarget(victim)
                || !ProfessorFeeding.isActiveRound(attacker) || TimekeeperSnapshotApi.isRewinding(victim.getServerWorld())
                || !ProfessorEffectComponent.KEY.get(attacker).has(ProfessorReagent.POWER)) return;
        // 延迟伤害到这里才判断强化。武器发射/下毒时的状态不会被提前锁定。
        Set<DeathContext> pending = EMPOWERED.get();
        if (pending == null) {
            pending = new HashSet<>();
            EMPOWERED.set(pending);
        }
        pending.add(context);
    }

    private static void followUp(DeathContext context) {
        Set<DeathContext> pending = EMPOWERED.get();
        if (pending == null || !pending.remove(context)) return;
        if (pending.isEmpty()) EMPOWERED.remove();
        if (!context.blockedByShield() || context.markedDead() || context.isProxyDeath()
                || !ProfessorFeeding.isLivingTarget(context.victim())) return;

        // 只补一次死亡伤害，沿用原死因、尸体请求和物品数据。同一次攻击不会递归补伤害。
        var extras = GameFunctions.createBlockedDamageReplayData(context.killer(), context.deathReason());
        if (context.extraDeathDataAtStart() != null) extras.copyFrom(context.extraDeathDataAtStart());
        FOLLOW_UP.set(true);
        try {
            GameFunctions.killPlayer(context.victim(), context.shouldSpawnBody(), context.killer(), context.deathReason(), extras);
        } finally {
            FOLLOW_UP.remove();
        }
    }
}
