package org.agmas.noellesroles.mixin.roles.demon_hunter;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterPlayerComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 移动 API 只负责速度，定身还需拦住 jump 自主起跳，保留外力位移。 */
@Mixin(LivingEntity.class)
public abstract class DemonHunterRootJumpMixin {
    @Inject(method = "jump", at = @At("HEAD"), cancellable = true)
    private void noellesroles$blockDemonMarkJump(CallbackInfo ci) {
        if ((Object) this instanceof PlayerEntity player && DemonHunterPlayerComponent.isRooted(player)) ci.cancel();
    }
}
