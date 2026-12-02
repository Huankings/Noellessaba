package org.agmas.noellesroles.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardMode;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

public final class WizardWandItem extends Item {
    public WizardWandItem(Settings settings) { super(settings); }

    public static WizardMode mode(ItemStack stack) {
        WizardMode mode = WizardMode.get(stack.getOrDefault(ModItems.WAND_MODE, 0));
        return mode == null ? WizardMode.ATTACK : mode;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (hand != Hand.MAIN_HAND || !WizardSpells.canUse(user)) return TypedActionResult.pass(stack);
        WizardMode mode = mode(stack);
        if (user instanceof ServerPlayerEntity player && !WizardSpells.canCast(player, mode, true)) {
            return TypedActionResult.fail(stack);
        }
        if (mode.charge() > 0) {
            user.setCurrentHand(hand);
            return TypedActionResult.consume(stack);
        }
        if (user instanceof ServerPlayerEntity player) WizardSpells.cast(player, mode, stack);
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        // 实际蓄力时间取原版服务端物品使用进度。客户端无法提交命中 UUID 或跳过蓄力。
        if (user instanceof ServerPlayerEntity player && player.getMainHandStack() == stack) {
            WizardMode mode = mode(stack);
            if (mode.charge() > 0 && getMaxUseTime(stack, user) - remainingUseTicks == mode.charge()) {
                WizardSpells.cast(player, mode, stack);
            }
        }
    }

    @Override public int getMaxUseTime(ItemStack stack, LivingEntity user) { return WizardConstants.MAX_USE_TIME; }

    @Override public UseAction getUseAction(ItemStack stack) { return UseAction.BOW; }
}
