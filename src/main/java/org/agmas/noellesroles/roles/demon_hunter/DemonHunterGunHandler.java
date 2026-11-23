package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.combat.GunShotApi;
import dev.doctor4t.wathe.api.combat.GunShotContext;
import dev.doctor4t.wathe.api.combat.GunShotResult;
import dev.doctor4t.wathe.api.combat.RevolverPenaltyContext;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.entities.MagicianPlaybackEntity;
import org.agmas.noellesroles.packet.role.demon_hunter.DemonHunterMuzzleS2C;
import org.agmas.noellesroles.packet.role.demon_hunter.DemonHunterShotC2S;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;

/** 三把枪的命中、惩罚、双手独立冷却与回放共用一条服务端路径。 */
public final class DemonHunterGunHandler {
    private static final ThreadLocal<GunShotContext> VALIDATED_SHOT = new ThreadLocal<>();

    private DemonHunterGunHandler() {
    }

    public static void init() {
        GunShotApi.registerShotHandler(NoellesRolesCore.id("demon_hunter/gun_use_guard"), DemonHunterConstants.LEGACY_GUN_GUARD_PRIORITY,
                context -> DemonHunterPlayerComponent.isRooted(context.shooter())
                        || isGun(context.stack()) && VALIDATED_SHOT.get() != context
                        ? GunShotResult.CANCEL : GunShotResult.PASS);
    }

    public static boolean isDualGun(ItemStack stack) {
        return stack.isOf(ModItems.DEMON_HUNTING_RIGHT_GUN) || stack.isOf(ModItems.DEMON_HUNTING_LEFT_GUN);
    }

    public static boolean isGun(ItemStack stack) {
        return stack.isOf(ModItems.HUNTING_GUN) || isDualGun(stack);
    }

    public static double range(ItemStack stack) {
        return isDualGun(stack) ? DemonHunterConstants.DUAL_GUN_RANGE : DemonHunterConstants.HUNTING_GUN_RANGE;
    }

    public static boolean canFire(PlayerEntity player, Hand hand, ItemStack stack) {
        if (!isGun(stack) || DemonHunterPlayerComponent.isRooted(player) || DemonHunterRules.isRewinding(player)) return false;
        if (isDualGun(stack)) {
            if (!DemonHunterRules.isPlaying(player) || !DemonHunterRules.isHunter(player)
                    || !DemonHunterPsychoHandler.isGrantedGun(stack)
                    || !PsychoModeApi.isActive(player, DemonHunterPsychoHandler.PROFILE_ID)
                    || (hand == Hand.MAIN_HAND) != stack.isOf(ModItems.DEMON_HUNTING_RIGHT_GUN)) return false;
        } else if (DemonHunterRules.isDebugCreative(player)) {
            return true;
        } else if (!DemonHunterRules.isPlaying(player)
                || KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid())) return false;
        return !player.getItemCooldownManager().isCoolingDown(stack.getItem());
    }

    public static void fire(ServerPlayerEntity shooter, DemonHunterShotC2S shot) {
        Hand hand = shot.hand();
        ItemStack stack = shooter.getStackInHand(hand);
        // 网络传输期间换枪时丢弃旧请求，所有权限、疯魔来源和冷却仍用服务端手里的实物判定。
        if (!stack.isOf(shot.weapon()) || !canFire(shooter, hand, stack)) return;
        // 左枪只能作为右枪冷却时的后备，同一右键不同时消耗两把枪。
        if (stack.isOf(ModItems.DEMON_HUNTING_LEFT_GUN)
                && shooter.getMainHandStack().isOf(ModItems.DEMON_HUNTING_RIGHT_GUN)
                && canFire(shooter, Hand.MAIN_HAND, shooter.getMainHandStack())) return;
        double range = range(stack);
        int validatedTargetId = validateTarget(shooter, shot.targetId(), range);
        GunShotContext context = new GunShotContext(shooter, stack, validatedTargetId);
        // 允许魔术师等扩展观察这次已验证的枪击，原版主手枪击包不能冒用这条入口。
        VALIDATED_SHOT.set(context);
        try {
            if (GunShotApi.handleShot(context) != GunShotResult.PASS) return;
        } finally {
            VALIDATED_SHOT.remove();
        }
        // 先发送已确认的枪口事件。反火或缴械随后可能移除武器，观察者仍能看到这次开火。
        sendMuzzle(shooter, hand);
        boolean debug = DemonHunterRules.isDebugCreative(shooter);
        boolean dual = isDualGun(stack);
        int cooldown = dual ? DemonHunterConstants.DUAL_GUN_COOLDOWN : GameConstants.getRevolverCooldown(shooter);
        context.playDefaultClickSound();
        if (context.alivePlayerTarget(range) instanceof ServerPlayerEntity target && target != shooter
                && DemonHunterRules.isPlaying(target)) {
            GameWorldComponent game = GameWorldComponent.KEY.get(shooter.getWorld());
            context.recordGunHit(target);
            // 只认命中前已经处于疯魔的目标；本发唤醒的狂信者不会再挨第二段。
            boolean antiPsycho = !debug && DemonHunterRules.isHunter(shooter)
                    && DemonHunterRules.isHostile(target) && PsychoModeApi.isActive(target);
            var jesterProfile = antiPsycho && game.isRole(target, NoellesRoleRegistry.JESTER) ? PsychoModeApi.getActiveProfile(target) : null;
            if (antiPsycho) cooldown = dual ? DemonHunterConstants.DUAL_GUN_PSYCHO_COOLDOWN
                    : DemonHunterConstants.HUNTING_GUN_PSYCHO_COOLDOWN;
            var itemData = GameFunctions.createReplayItemData(shooter.getServerWorld(), stack);
            boolean penalty = !debug && GunShotApi.shouldApplyInnocentRevolverPenalty(new RevolverPenaltyContext(
                    shooter, target, stack, game, DemonHunterRules.isFriendly(target)));
            if (penalty && DemonHunterRules.isFriendly(shooter) && shooter.getRandom().nextFloat() <= game.getBackfireChance()) {
                GameFunctions.killPlayer(shooter, true, shooter, GameConstants.DeathReasons.GUN, itemData);
            } else {
                if (antiPsycho && jesterProfile == null) PsychoModeApi.stop(target, true);
                GameFunctions.killPlayer(target, true, shooter, GameConstants.DeathReasons.GUN, itemData);
                if (jesterProfile != null && DemonHunterRules.isPlaying(target) && PsychoModeApi.isActive(target, jesterProfile.id())) {
                    // 同一发的第二次伤害保留死亡链、免死和护盾顺序，并用实际开火物品归因。
                    GameFunctions.killPlayer(target, true, shooter, GameConstants.DeathReasons.GUN, itemData);
                }
                if (penalty) applyPenalty(shooter, hand, stack, dual);
            }
        }
        context.playDefaultShootSound();
        if (!debug) context.applyCooldown(cooldown);
    }

    private static int validateTarget(ServerPlayerEntity shooter, int targetId, double range) {
        if (targetId < 0) return DemonHunterConstants.MISSED_SHOT_TARGET;
        Entity target = shooter.getServerWorld().getEntityById(targetId);
        if (target == null || target == shooter || !target.isAlive()
                || !WeaponTargetingApi.isWithinTargetingRange(shooter, target, range)
                || !TargetVisibilityApi.canAttackEntity(shooter, target)) {
            return DemonHunterConstants.MISSED_SHOT_TARGET;
        }
        if (target instanceof PlayerEntity player) {
            if (!DemonHunterRules.isPlaying(player)) return DemonHunterConstants.MISSED_SHOT_TARGET;
        } else if (!(target instanceof MagicianPlaybackEntity)) {
            return DemonHunterConstants.MISSED_SHOT_TARGET;
        }

        // 沿服务器上的实体碰撞箱检查遮挡。移动目标可以偏离收到包时的准心，墙后的目标仍判打空。
        Vec3d eye = shooter.getEyePos();
        Box box = target.getBoundingBox().expand(target.getTargetingMargin());
        Vec3d closest = new Vec3d(
                MathHelper.clamp(eye.x, box.minX, box.maxX),
                MathHelper.clamp(eye.y, box.minY, box.maxY),
                MathHelper.clamp(eye.z, box.minZ, box.maxZ));
        double rangeSquared = range * range + DemonHunterConstants.RAY_EPSILON;
        return isClear(shooter, eye, closest, rangeSquared)
                || isClear(shooter, eye, target.getEyePos(), rangeSquared)
                || isClear(shooter, eye, box.getCenter(), rangeSquared)
                ? targetId : DemonHunterConstants.MISSED_SHOT_TARGET;
    }

    private static boolean isClear(ServerPlayerEntity shooter, Vec3d from, Vec3d to, double rangeSquared) {
        return from.squaredDistanceTo(to) <= rangeSquared
                && shooter.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.OUTLINE,
                RaycastContext.FluidHandling.NONE, shooter)).getType() == HitResult.Type.MISS;
    }

    private static void sendMuzzle(ServerPlayerEntity shooter, Hand hand) {
        DemonHunterMuzzleS2C payload = new DemonHunterMuzzleS2C(shooter.getId(), hand);
        for (ServerPlayerEntity viewer : PlayerLookup.tracking(shooter)) {
            if (viewer != shooter) ServerPlayNetworking.send(viewer, payload);
        }
        ServerPlayNetworking.send(shooter, payload);
    }

    private static void applyPenalty(ServerPlayerEntity shooter, Hand hand, ItemStack stack, boolean dual) {
        if (!DemonHunterRules.isPlaying(shooter)) return;
        // 已成立的误伤惩罚优先于猎魔时刻的心情保护，三把枪共用此结算。
        PlayerMoodComponent.KEY.get(shooter).setMoodWithCause(
                GameConstants.GUN_FRIENDLY_FIRE_PENALTY_MOOD, MoodReductionCause.GUN_FRIENDLY_FIRE_PENALTY);
        // 两把临时手枪承担反火与心情惩罚。普通猎枪只在它自己误伤时缴械。
        if (dual || shooter.getStackInHand(hand) != stack) return;
        ItemEntity drop = shooter.dropItem(stack.copy(), false, false);
        if (drop != null) {
            shooter.setStackInHand(hand, ItemStack.EMPTY);
            drop.setPickupDelay(DemonHunterConstants.PENALTY_PICKUP_DELAY);
            drop.setThrower(shooter);
            shooter.playerScreenHandler.sendContentUpdates();
        }
    }
}
