package org.agmas.noellesroles.client.mixin.roles.professor;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.agmas.noellesroles.client.instinct.roles.professor.ProfessorInstinctHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** 本能 HIDE 还需覆盖原版发光回退，例如大嗓门赋予的原版发光描边。 */
@Mixin(value = MinecraftClient.class, priority = 900)
abstract class ProfessorOutlineMixin {
    @Shadow public ClientPlayerEntity player;

    @ModifyReturnValue(method = "hasOutline", at = @At("RETURN"))
    private boolean noellesroles$hideProfessorPotionOutline(boolean original, Entity entity) {
        return original && (player == null || !ProfessorInstinctHandler.blocksOutline(player, entity));
    }
}
