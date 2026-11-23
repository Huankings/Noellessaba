package org.agmas.noellesroles.client.mixin.roles.demon_hunter;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.agmas.noellesroles.client.roles.demon_hunter.DemonHunterMuzzleEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 在手持矩阵传给模型前接入枪口火光，兼顾第一与第三人称。 */
@Mixin(HeldItemRenderer.class)
public abstract class DemonHunterMuzzleRenderMixin {
    @Inject(
            method = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At("HEAD"))
    private void noellesroles$renderDemonHunterMuzzle(LivingEntity entity, ItemStack stack, ModelTransformationMode mode,
                                                      boolean leftHanded, MatrixStack matrices, VertexConsumerProvider vertices,
                                                      int light, CallbackInfo ci) {
        if (entity instanceof PlayerEntity player) {
            DemonHunterMuzzleEffects.renderHeldGun(player, stack, mode, leftHanded, matrices, vertices, light);
        }
    }
}
