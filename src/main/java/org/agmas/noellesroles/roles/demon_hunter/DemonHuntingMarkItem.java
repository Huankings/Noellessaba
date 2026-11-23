package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.jetbrains.annotations.Nullable;

/** 蓄满后保持使用状态，松手时由服务器按当时的准心决定目标。 */
public final class DemonHuntingMarkItem extends Item {
    public DemonHuntingMarkItem(Settings settings) {
        super(settings);
    }

    public static boolean canUse(PlayerEntity player) {
        return (DemonHunterRules.isDebugCreative(player)
                || DemonHunterRules.isPlaying(player) && DemonHunterRules.isHunter(player))
                && !DemonHunterPlayerComponent.isRooted(player) && !DemonHunterRules.isRewinding(player);
    }

    public static @Nullable PlayerEntity findTarget(PlayerEntity user) {
        // 施加和准心共用相同的方块阻挡、存活与目标可交互判定。
        var hit = ProjectileUtil.getCollision(user, entity -> entity instanceof PlayerEntity target
                && target != user && DemonHunterRules.isPlaying(target)
                && TargetVisibilityApi.canTargetEntity(user, target)
                && TargetVisibilityApi.canInteractWithPlayer(user, target), DemonHunterConstants.MARK_RANGE);
        return hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof PlayerEntity target
                ? target : null;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!canUse(user)) return TypedActionResult.pass(stack);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return DemonHunterConstants.MARK_MAX_USE_TICKS;
    }

    @Override
    public boolean isUsedOnRelease(ItemStack stack) {
        // 使用计时器归零时也继续等待松手，避免原版触发 finishUsing。
        return true;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof ServerPlayerEntity player) || !canUse(player)
                || player.getStackInHand(player.getActiveHand()) != stack) {
            return;
        }
        int chargedTicks = getMaxUseTime(stack, user) - remainingUseTicks;
        if (chargedTicks < DemonHunterConstants.MARK_CHARGE) {
            return;
        }

        // 只在有效松手时解析目标，蓄满后仍然可以移动准心。创造调试只对局内存活目标生效。
        PlayerEntity found = findTarget(player);
        if (!(found instanceof ServerPlayerEntity) && !DemonHunterRules.isPlaying(player)) return;
        ServerPlayerEntity target = found instanceof ServerPlayerEntity other ? other : player;
        DemonHunterPlayerComponent.KEY.get(target).applyMark(player.getUuid());
        if (!DemonHunterRules.isDebugCreative(player)) stack.decrement(1);
        player.sendMessage((target == player ? Text.translatable("message.noellesroles.demon_mark.self")
                : Text.translatable("message.noellesroles.demon_mark.other", target.getDisplayName()))
                .withColor(DemonHunterConstants.ROLE_COLOR), true);
        DemonHunterReplay.record(NoellesEventIds.DEMON_MARK_APPLIED, player, target);
    }
}
