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
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PikachuAbility {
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

    /** 两端都解析准心所见与可攻击权限。方块会截断直击射线，命中天空没有落点。 */
    public static @Nullable LightningAim aim(PlayerEntity player) {
        EntityHitResult hit = WeaponTargetingApi.getVisibleAlivePlayerTarget(player, PikachuConstants.ATTACK_RANGE);
        if (hit != null && hit.getEntity() instanceof PlayerEntity target && isLiving(target)
                && WeaponTargetingApi.isSameEntityTarget(hit,
                        WeaponTargetingApi.getAttackableAlivePlayerTarget(player, PikachuConstants.ATTACK_RANGE))) {
            return new LightningAim(target.getPos(), target);
        }
        HitResult block = player.raycast(PikachuConstants.ATTACK_RANGE, 1.0F, false);
        return block.getType() == HitResult.Type.BLOCK ? new LightningAim(block.getPos(), null) : null;
    }

    private static List<ServerPlayerEntity> attackTargets(ServerPlayerEntity player, LightningAim aim) {
        // 直击落在玩家脚下但只作用于选中者；地面命中才使用 0.7 格范围。
        if (aim.target() instanceof ServerPlayerEntity target) return List.of(target);
        double radius = PikachuConstants.ATTACK_SPLASH_RADIUS;
        return player.getServerWorld().getPlayers(target -> target != player && isLiving(target)
                && TargetVisibilityApi.canAttackPlayer(player, target)
                && target.getBoundingBox().squaredMagnitude(aim.position()) <= radius * radius);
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
