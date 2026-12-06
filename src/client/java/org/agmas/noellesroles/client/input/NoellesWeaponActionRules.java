package org.agmas.noellesroles.client.input;

import dev.doctor4t.wathe.api.client.input.ClientInputApi;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.client.roles.spiritualist.SpiritualistClientController;
import org.agmas.noellesroles.client.roles.timekeeper.TimekeeperRewindInputLock;
import org.agmas.noellesroles.packet.item.BayonetKnockbackC2SPacket;
import org.agmas.noellesroles.packet.item.BloodAxeKnockbackC2SPacket;
import org.agmas.noellesroles.packet.item.ColorfulAxeAttackC2SPacket;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapConstants;

/** 原版准心被草花轮廓或伪装挡住时，补发 Noelles 左键武器的真实近战命中。 */
public final class NoellesWeaponActionRules {
    private static final int PRIORITY = 4000;

    private NoellesWeaponActionRules() {
    }

    public static void register() {
        ClientInputApi.registerActionRule(NoellesRolesCore.id("input/custom_weapon_hidden_target"), PRIORITY, context -> {
            if (context.action() != ClientInputApi.ClientAction.ATTACK) {
                return ClientInputApi.ActionResult.pass();
            }

            ClientPlayerEntity localPlayer = context.client().player;
            if (localPlayer == null || context.client().attackCooldown > 0 || !GameFunctions.isPlayerAliveAndSurvival(localPlayer)
                    || SpiritualistClientController.isProjectionActive()
                    || SpiritualistClientController.isPossessionViewActive()
                    || TimekeeperRewindInputLock.isInputLocked(context.client())) {
                return ClientInputApi.ActionResult.pass();
            }

            ItemStack stack = localPlayer.getMainHandStack();
            double range;
            if (stack.isOf(ModItems.BAYONET)) {
                range = 3.0D;
            } else if (stack.isOf(ModItems.BLOOD_AXE)) {
                range = SpringTrapConstants.BLOOD_AXE_TARGET_RANGE;
            } else if (stack.isOf(ModItems.COLORFUL_AXE)) {
                range = SpringTrapConstants.COLORFUL_AXE_TARGET_RANGE;
            } else {
                return ClientInputApi.ActionResult.pass();
            }

            EntityHitResult hitResult = WeaponTargetingApi.getAttackableAlivePlayerTarget(localPlayer, range);
            var vanillaTarget = context.client().crosshairTarget;
            if (hitResult == null || !(hitResult.getEntity() instanceof PlayerEntity target)
                    || WeaponTargetingApi.isSameEntityTarget(vanillaTarget, hitResult)
                    || (vanillaTarget instanceof EntityHitResult vanillaHit && !(vanillaHit.getEntity() instanceof PlayerEntity)
                    && localPlayer.getEyePos().squaredDistanceTo(vanillaHit.getPos()) <= localPlayer.getEyePos().squaredDistanceTo(hitResult.getPos()))) {
                return ClientInputApi.ActionResult.pass();
            }

            /*
             * 公共近战射线已按碰撞形状截断，不重复检查草花的原版选取轮廓。服务端重新验证距离、遮挡和物品；
             * 返回 handled(true) 会阻止原版 doAttack 重复处理，同时保留“本次点击已成功处理”的返回值。
             */
            if (stack.isOf(ModItems.BAYONET)) {
                ClientPlayNetworking.send(new BayonetKnockbackC2SPacket(target.getId()));
            } else if (stack.isOf(ModItems.BLOOD_AXE)) {
                ClientPlayNetworking.send(new BloodAxeKnockbackC2SPacket(target.getId()));
            } else {
                ClientPlayNetworking.send(new ColorfulAxeAttackC2SPacket(target.getId()));
            }
            localPlayer.swingHand(Hand.MAIN_HAND, true);
            return ClientInputApi.ActionResult.handled(true);
        });
    }

}
