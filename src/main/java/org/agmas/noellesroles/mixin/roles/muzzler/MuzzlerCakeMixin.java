package org.agmas.noellesroles.mixin.roles.muzzler;

import net.minecraft.block.BlockState;
import net.minecraft.block.CakeBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldAccess;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConsumeHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CakeBlock.class)
public abstract class MuzzlerCakeMixin {
    @Inject(method = "tryEat", at = @At("HEAD"), cancellable = true)
    private static void noellesroles$blockSilencedCake(WorldAccess world, BlockPos pos, BlockState state,
                                                     PlayerEntity player, CallbackInfoReturnable<ActionResult> cir) {
        // 方块蛋糕（包括带蜡烛的蛋糕）不经过 ItemStack 的进食入口。
        if (player instanceof ServerPlayerEntity serverPlayer && MuzzlerConsumeHandler.blockEating(serverPlayer)) {
            cir.setReturnValue(ActionResult.FAIL);
        }
    }
}
