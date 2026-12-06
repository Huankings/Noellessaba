package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.blackout.BlackoutApi;
import dev.doctor4t.wathe.api.combat.GunShotApi;
import dev.doctor4t.wathe.api.combat.RevolverPenaltyContext;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PikachuAbility {
    private static final double SPLASH_SURFACE_OFFSET = 0.001D;

    private PikachuAbility() {}

    public static boolean isLiving(PlayerEntity player) {
        return GameFunctions.isPlayerAliveAndSurvival(player) && player.isAlive()
                && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();
    }

    public static boolean canSelect(PlayerEntity player) {
        if (!isLiving(player) || !PlayerParticipationApi.canUseShop(player)) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
                && game.isRole(player, NoellesRoleRegistry.PIKACHU);
    }

    /** 杀手皇后世界组件是招募状态的唯一来源，客户端和服务端都等正式清理后再解锁。 */
    public static boolean isRecruited(PlayerEntity player) {
        return KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid());
    }

    public static void select(ServerPlayerEntity player, int index) {
        PikachuSkill[] skills = PikachuSkill.values();
        if (index < 0 || index >= skills.length || !canSelect(player)
                || TimekeeperSnapshotApi.isRewinding(player.getServerWorld())) return;
        PikachuPlayerComponent.KEY.get(player).select(player, skills[index]);
    }

    public static void cast(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (!canSelect(player) || isRecruited(player) || TimekeeperSnapshotApi.isRewinding(world)) return;

        PikachuPlayerComponent state = PikachuPlayerComponent.KEY.get(player);
        state.prepare(player);
        PikachuSkill skill = state.selected();
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        if (state.cooldown(skill) > 0 || shop.getCurrencyAmount(PikachuConstants.VOLT) < skill.cost()) return;

        // 先在服务端完成所有可施放条件的判断，再统一扣费和启动单项冷却。
        LightningAim aim = skill == PikachuSkill.ATTACK ? aim(player) : null;
        if (skill == PikachuSkill.ATTACK && aim == null) return;
        if (skill == PikachuSkill.CHARGE && !BlackoutApi.isActive(world)) return;
        List<ServerPlayerEntity> targets = switch (skill) {
            case ATTACK -> attackTargets(player, aim);
            case STUN, SEEK -> world.getPlayers(target -> isRangeTarget(player, target, skill));
            case CHARGE -> world.getPlayers(PikachuAbility::isLiving);
        };
        if ((skill == PikachuSkill.STUN || skill == PikachuSkill.SEEK) && targets.isEmpty()) return;

        shop.addCurrencyAmount(PikachuConstants.VOLT, -skill.cost());
        state.startCooldown(skill);
        PikachuReplay.cast(player, skill);
        if (skill == PikachuSkill.STUN || skill == PikachuSkill.SEEK) {
            PikachuEffects.lightning(world, targets.stream().map(PlayerEntity::getPos).toList());
        }
        switch (skill) {
            case ATTACK -> attack(player, aim, targets);
            case STUN -> targets.forEach(target -> PikachuEffects.stun(player, target));
            case SEEK -> targets.forEach(target -> PikachuEffects.seek(player, target));
            case CHARGE -> {
                BlackoutApi.restorePower(world);
                // 逐个向本局玩家发雷声，免受爆点与观众的距离影响，旁观者也能听到。
                for (ServerPlayerEntity listener : world.getPlayers()) {
                    listener.playSoundToPlayer(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER,
                            PikachuConstants.CHARGE_THUNDER_VOLUME, PikachuConstants.CHARGE_THUNDER_PITCH);
                }
                targets.forEach(target -> PikachuEffects.charge(player, target));
            }
        }
    }

    static boolean hasRangeTarget(ServerPlayerEntity player, PikachuSkill skill) {
        return !player.getServerWorld().getPlayers(target -> isRangeTarget(player, target, skill), 1).isEmpty();
    }

    private static boolean isRangeTarget(PlayerEntity player, PlayerEntity target, PikachuSkill skill) {
        if (target == player || !isLiving(target)
                || !TargetVisibilityApi.canAttackPlayer(player, target)) return false;
        double distance = player.squaredDistanceTo(target);
        return switch (skill) {
            case STUN -> distance <= PikachuConstants.STUN_RADIUS * PikachuConstants.STUN_RADIUS;
            case SEEK -> distance > PikachuConstants.SEEK_MIN_RANGE * PikachuConstants.SEEK_MIN_RANGE;
            default -> false;
        };
    }

    public static boolean isNonInnocent(PlayerEntity player) {
        var role = GameWorldComponent.KEY.get(player.getWorld()).getRole(player);
        return role != null && role.getFaction() != Faction.CIVILIAN && role.getFaction() != Faction.VIGILANTE;
    }

    /** 客户端提示和服务端结算共用这条射线，优先尝试直击路径上的玩家。 */
    public static @Nullable LightningAim aim(PlayerEntity player) {
        Vec3d start = player.getEyePos();
        Vec3d end = start.add(player.getRotationVec(1.0F).normalize().multiply(PikachuConstants.ATTACK_RANGE));
        // 先比较直击候选，再查遮挡，才能把雷落在挡住玩家的实体表面，而不会落到它前面的草花轮廓。
        EntityHitResult visible = WeaponTargetingApi.raycastEntities(player, start, end,
                entity -> entity instanceof PlayerEntity candidate && !candidate.isSpectator() && isLiving(candidate)
                        && candidate.canHit() && TargetVisibilityApi.canTargetPlayer(player, candidate));
        EntityHitResult attackable = WeaponTargetingApi.raycastEntities(player, start, end,
                entity -> entity instanceof PlayerEntity candidate && !candidate.isSpectator() && isLiving(candidate)
                        && TargetVisibilityApi.canAttackPlayer(player, candidate));
        if (WeaponTargetingApi.isSameEntityTarget(visible, attackable) && visible.getEntity() instanceof PlayerEntity target) {
            // 闪电共用近战的实体形状规则。树叶、关门和台阶碰撞部分都能挡住闪电。
            HitResult obstruction = WeaponTargetingApi.raycastBlockingBlock(player, start, visible.getPos(),
                    WeaponTargetingApi.BlockPolicy.STANDARD);
            if (obstruction.getType() == HitResult.Type.BLOCK) {
                return new LightningAim(obstruction.getPos(), null);
            }
            return new LightningAim(target.getPos(), target);
        }

        // 没有可直击玩家时保留普通准心落点，命中天空不施放。
        HitResult block = player.raycast(PikachuConstants.ATTACK_RANGE, 1.0F, false);
        return block.getType() == HitResult.Type.BLOCK ? new LightningAim(block.getPos(), null) : null;
    }

    private static List<ServerPlayerEntity> attackTargets(ServerPlayerEntity player, LightningAim aim) {
        // 直击落在玩家脚下但只作用于选中者；地面命中才使用 0.7 格范围。
        if (aim.target() instanceof ServerPlayerEntity target) return List.of(target);
        double radius = PikachuConstants.ATTACK_SPLASH_RADIUS;
        // 从落点往施法者侧退出表面一点点，溅射可命中同侧玩家，但不能绕过叶子或门命中另一侧。
        Vec3d splashStart = aim.position().add(player.getEyePos().subtract(aim.position()).normalize()
                .multiply(SPLASH_SURFACE_OFFSET));
        return player.getServerWorld().getPlayers(target -> target != player && isLiving(target)
                && TargetVisibilityApi.canAttackPlayer(player, target)
                && target.getBoundingBox().squaredMagnitude(aim.position()) <= radius * radius
                && WeaponTargetingApi.hasClearPathToTarget(player, splashStart, target,
                        radius + SPLASH_SURFACE_OFFSET, WeaponTargetingApi.BlockPolicy.STANDARD));
    }

    private static void attack(ServerPlayerEntity player, LightningAim aim, List<ServerPlayerEntity> targets) {
        ServerWorld world = player.getServerWorld();
        PikachuEffects.lightning(world, List.of(aim.position()));
        GameWorldComponent game = GameWorldComponent.KEY.get(world);

        // 误伤以命中为准，先在同一时点查询 Wathe 豁免链，避免首名目标的临死转职改变其它判定。
        // 这里没有对应的武器物品，使用空堆栈，保留基于目标和施法者身份的枪械误伤豁免。
        boolean penalize = targets.stream().anyMatch(target -> GunShotApi.shouldApplyInnocentRevolverPenalty(
                new RevolverPenaltyContext(player, target, ItemStack.EMPTY, game, game.isInnocent(target))));
        if (penalize) {
            PlayerMoodComponent.KEY.get(player).setMoodWithCause(
                    GameConstants.GUN_FRIENDLY_FIRE_PENALTY_MOOD, MoodReductionCause.GUN_FRIENDLY_FIRE_PENALTY);
        }

        // 扣 SAN 与实际死亡分开。护盾或免死挡下的一击仍算命中，Wathe 自己决定是否产生死亡回放。
        for (ServerPlayerEntity target : targets) {
            if (isLiving(target) && TargetVisibilityApi.canAttackPlayer(player, target)) {
                GameFunctions.killPlayer(target, true, player, NoellesDeathReasons.LIGHTNING_ATTACK);
            }
        }
    }

    public record LightningAim(Vec3d position, @Nullable PlayerEntity target) {}
}
