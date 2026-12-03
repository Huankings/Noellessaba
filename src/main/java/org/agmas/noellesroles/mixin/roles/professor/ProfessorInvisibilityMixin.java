package org.agmas.noellesroles.mixin.roles.professor;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.roles.professor.ProfessorInvisibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 原版只查询 INVISIBILITY；将教授独立状态并入同一隐身标记。 */
@Mixin(LivingEntity.class)
abstract class ProfessorInvisibilityMixin {
    @ModifyExpressionValue(method = "updatePotionVisibility",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"))
    private boolean noellesroles$includeProfessorInvisibility(boolean original) {
        return original || (Object) this instanceof PlayerEntity player && ProfessorInvisibility.hasEffect(player);
    }
}
