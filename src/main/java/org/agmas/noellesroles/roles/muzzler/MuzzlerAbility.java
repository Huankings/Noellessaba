package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 静语的服务端状态机，并为 HUD 提供与服务端一致的首次准心选取规则。 */
public final class MuzzlerAbility {
    private MuzzlerAbility() {
    }

    public static @Nullable PlayerEntity findMarkTarget(PlayerEntity caster) {
        var hit = ProjectileUtil.getCollision(caster, entity -> entity instanceof PlayerEntity target
                && target != caster && canParticipate(target)
                && TargetVisibilityApi.canTargetPlayer(caster, target)
                && TargetVisibilityApi.canInteractWithPlayer(caster, target), MuzzlerConstants.MARK_RANGE);
        return hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof PlayerEntity target
                ? target : null;
    }

    public static boolean canParticipate(PlayerEntity player) {
        return !GameFunctions.isPlayerSpectatingOrCreative(player)
                && GameFunctions.isPlayerAliveAndSurvival(player)
                && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();
    }

    public static boolean canCast(PlayerEntity player) {
        return isActiveRound(player) && canParticipate(player)
                && GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.MUZZLER);
    }

    public static boolean isSilenced(PlayerEntity player) {
        return canParticipate(player) && isActiveRound(player)
                && MuzzlerAbilityComponent.KEY.get(player).silencedBy != null;
    }

    static boolean isActiveRound(PlayerEntity player) {
        // Wathe 的 isRunning 包括 STOPPING。结算清理后不得再开始新的标记或推进倒计时。
        return GameWorldComponent.KEY.get(player.getWorld()).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE;
    }

    public static void handle(ServerPlayerEntity caster) {
        if (!canCast(caster) || TimekeeperSnapshotApi.isRewinding(caster.getServerWorld())) return;
        MuzzlerAbilityComponent state = MuzzlerAbilityComponent.KEY.get(caster);
        if (state.cooldown > 0 || state.activeTarget != null) return;

        if (state.markedTarget == null) {
            // 服务端重算准心射线，首次标记不接受客户端指定的远程实体。
            if (!(findMarkTarget(caster) instanceof ServerPlayerEntity target)) return;
            state.markedTarget = target.getUuid();
            state.markTicks = MuzzlerConstants.MARK_WINDOW;
            state.sync();
            notify(caster, "marked", target.getDisplayName());
            MuzzlerReplay.record(MuzzlerReplay.Event.MARKED, caster, target.getUuid());
            return;
        }

        // 释放阶段只使用标记时保存的 UUID，距离、遮挡和当前准心都不再参与判定。
        ServerPlayerEntity target = resolve(caster, state.markedTarget);
        if (target == null || !canParticipate(target) || isSilenced(target)) {
            finishMark(state);
            return;
        }
        state.activeTarget = target.getUuid();
        state.activeTicks = MuzzlerConstants.SILENCE_DURATION;
        state.markedTarget = null;
        state.markTicks = 0;
        state.cooldown = MuzzlerConstants.RELEASE_COOLDOWN;
        MuzzlerAbilityComponent received = MuzzlerAbilityComponent.KEY.get(target);
        received.silencedBy = caster.getUuid();
        state.sync();
        received.sync();
        MuzzlerConsumeHandler.cancelActiveConsumption(target);
        notify(caster, "released", target.getDisplayName());
        MuzzlerReplay.record(MuzzlerReplay.Event.RELEASED, caster, target.getUuid());
    }

    static void tick(ServerPlayerEntity player, MuzzlerAbilityComponent state) {
        if (!isActiveRound(player) || TimekeeperSnapshotApi.isRewinding(player.getServerWorld())) return;

        // 回溯保护可能只保留关系的一端。校验两端并移除失效状态，期间不生成自然结束回放。
        if (state.silencedBy != null) {
            ServerPlayerEntity source = resolve(player, state.silencedBy);
            if (!canParticipate(player) || source == null || !canCast(source)
                    || !player.getUuid().equals(MuzzlerAbilityComponent.KEY.get(source).activeTarget)) {
                state.silencedBy = null;
                state.sync();
            }
        }
        if (!canCast(player)) {
            clearOutgoing(player, state);
            return;
        }

        if (state.cooldown > 0 && --state.cooldown % MuzzlerConstants.TICKS_PER_SECOND == 0) state.sync();
        if (state.markedTarget != null) {
            ServerPlayerEntity target = resolve(player, state.markedTarget);
            if (target == null || !canParticipate(target)) {
                finishMark(state);
            } else if (--state.markTicks <= 0) {
                MuzzlerReplay.record(MuzzlerReplay.Event.EXPIRED, player, state.markedTarget);
                finishMark(state);
            } else if (state.markTicks % MuzzlerConstants.TICKS_PER_SECOND == 0) {
                state.sync();
            }
        }
        if (state.activeTarget != null) {
            ServerPlayerEntity target = resolve(player, state.activeTarget);
            if (target == null || !canParticipate(target)
                    || !player.getUuid().equals(MuzzlerAbilityComponent.KEY.get(target).silencedBy)) {
                finishSilence(player, state);
            } else if (--state.activeTicks <= 0) {
                // 自然到期是唯一生成结束回放的入口。死亡、停局和回溯收束只清理状态。
                MuzzlerReplay.record(MuzzlerReplay.Event.ENDED, player, state.activeTarget);
                finishSilence(player, state);
            }
        }
    }

    private static void finishMark(MuzzlerAbilityComponent state) {
        state.markedTarget = null;
        state.markTicks = 0;
        state.cooldown = MuzzlerConstants.EXPIRED_MARK_COOLDOWN;
        state.sync();
    }

    private static void finishSilence(ServerPlayerEntity caster, MuzzlerAbilityComponent state) {
        // 清理时跨维度找回对端，避免施法者切维度后留下旧世界的受术状态。
        ServerPlayerEntity target = state.activeTarget == null || caster.getServer() == null ? null
                : caster.getServer().getPlayerManager().getPlayer(state.activeTarget);
        if (target != null) {
            MuzzlerAbilityComponent received = MuzzlerAbilityComponent.KEY.get(target);
            if (caster.getUuid().equals(received.silencedBy)) {
                received.silencedBy = null;
                received.sync();
            }
        }
        state.activeTarget = null;
        state.activeTicks = 0;
        state.sync();
    }

    static void initializeCooldown(PlayerEntity player) {
        MuzzlerAbilityComponent state = MuzzlerAbilityComponent.KEY.get(player);
        state.cooldown = MuzzlerConstants.INITIAL_COOLDOWN;
        state.sync();
    }

    static void clearPlayer(ServerPlayerEntity player) {
        clearOutgoing(player, MuzzlerAbilityComponent.KEY.get(player));
        clearRelationships(player, player.getServerWorld());
    }

    static void clearRelationships(ServerPlayerEntity player, ServerWorld previousWorld) {
        MuzzlerAbilityComponent state = MuzzlerAbilityComponent.KEY.get(player);
        // 换维度或短暂离线会打断关系，但不能借此跳过已有冷却。
        if (state.markedTarget != null) finishMark(state);
        if (state.activeTarget != null) finishSilence(player, state);
        UUID uuid = player.getUuid();
        // 死亡、断线和切维度时立即清掉原世界施法者对该玩家持有的标记或静语。
        for (ServerPlayerEntity caster : previousWorld.getPlayers()) {
            MuzzlerAbilityComponent other = MuzzlerAbilityComponent.KEY.get(caster);
            if (uuid.equals(other.markedTarget)) finishMark(other);
            if (uuid.equals(other.activeTarget)) finishSilence(caster, other);
        }
        if (state.silencedBy != null) {
            state.silencedBy = null;
            state.sync();
        }
    }

    static void clearWorld(ServerWorld world) {
        // 整个世界收尾时一次遍历清全部双方组件，避免把自然结束与回合清理混在一起。
        for (ServerPlayerEntity player : world.getPlayers()) {
            MuzzlerAbilityComponent state = MuzzlerAbilityComponent.KEY.get(player);
            if (state.markedTarget == null && state.activeTarget == null && state.silencedBy == null
                    && state.cooldown == 0) continue;
            state.markedTarget = null;
            state.markTicks = 0;
            state.activeTarget = null;
            state.activeTicks = 0;
            state.silencedBy = null;
            state.cooldown = 0;
            state.sync();
        }
    }

    private static void clearOutgoing(ServerPlayerEntity player, MuzzlerAbilityComponent state) {
        boolean changed = state.markedTarget != null || state.cooldown != 0;
        state.markedTarget = null;
        state.markTicks = 0;
        state.cooldown = 0;
        if (state.activeTarget != null) finishSilence(player, state);
        else if (changed) state.sync();
    }

    private static @Nullable ServerPlayerEntity resolve(ServerPlayerEntity player, @Nullable UUID uuid) {
        if (uuid == null || player.getServer() == null) return null;
        ServerPlayerEntity target = player.getServer().getPlayerManager().getPlayer(uuid);
        return target != null && target.getWorld() == player.getWorld() ? target : null;
    }

    static void notify(ServerPlayerEntity player, String action, Object... args) {
        player.sendMessage(Text.translatable("message.noellesroles.muzzler." + action, args)
                .styled(style -> style.withColor(MuzzlerConstants.ROLE_COLOR)), true);
    }
}
