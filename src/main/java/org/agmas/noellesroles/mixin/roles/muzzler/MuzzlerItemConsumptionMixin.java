package org.agmas.noellesroles.mixin.roles.muzzler;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConsumeHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class MuzzlerItemConsumptionMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void noellesroles$blockSilencedConsumption(World world, PlayerEntity player, Hand hand,
                                                       CallbackInfoReturnable<TypedActionResult<ItemStack>> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        // 走到实际物品使用再判断，因此不会拦在厨师投喂、交互方块等行为之前。
        if (player instanceof ServerPlayerEntity serverPlayer && MuzzlerConsumeHandler.blockHandConsumption(serverPlayer, stack)) {
            cir.setReturnValue(TypedActionResult.fail(stack));
        }
    }

    @Inject(method = "finishUsing", at = @At("HEAD"), cancellable = true)
    private void noellesroles$preventSilencedConsumptionEffects(World world, LivingEntity user,
                                                               CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = (ItemStack) (Object) this;
        // 进食中途被静语或回溯恢复了使用动作时，仍不能结算物品、药效或任务奖励。
        if (user instanceof ServerPlayerEntity player && MuzzlerConsumeHandler.blockHandConsumption(player, stack)) {
            cir.setReturnValue(stack);
        }
    }
}
