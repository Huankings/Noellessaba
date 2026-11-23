package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.combat.KnifeAttackApi;
import dev.doctor4t.wathe.api.combat.KnifeStabResult;
import dev.doctor4t.wathe.api.movement.PlayerMovementApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 移速修正与定身的服务端动作限制。 */
public final class DemonHunterMovementHandler {
    private DemonHunterMovementHandler() {
    }

    public static void init() {
        PlayerMovementApi.registerSpeedModifier(NoellesRolesCore.id("demon_hunter/mark_speed"),
                PlayerMovementApi.DEFAULT_PRIORITY, context -> DemonHunterRules.isPlaying(context.player())
                        && DemonHunterRules.isFriendly(context.player()) && PsychoModeApi.isActive(context.player())
                        && DemonHunterPlayerComponent.KEY.get(context.player()).isMarked()
                        ? PlayerMovementApi.MovementSpeedResult.multiply(DemonHunterConstants.MARK_SPEED_MULTIPLIER)
                        : PlayerMovementApi.MovementSpeedResult.pass());
        PlayerMovementApi.registerSpeedModifier(NoellesRolesCore.id("demon_hunter/root_speed"), DemonHunterConstants.ROOT_SPEED_PRIORITY,
                context -> DemonHunterPlayerComponent.isRooted(context.player())
                        ? PlayerMovementApi.MovementSpeedResult.override(0) : PlayerMovementApi.MovementSpeedResult.pass());

        // 客户端输入锁用于反馈，这组注册负责实际拒绝服务端交互和 Wathe 专用匕首包。
        UseItemCallback.EVENT.register((player, world, hand) -> DemonHunterPlayerComponent.isRooted(player)
                ? TypedActionResult.fail(player.getStackInHand(hand)) : TypedActionResult.pass(player.getStackInHand(hand)));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> DemonHunterPlayerComponent.isRooted(player)
                ? ActionResult.FAIL : ActionResult.PASS);
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> DemonHunterPlayerComponent.isRooted(player)
                ? ActionResult.FAIL : ActionResult.PASS);
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> DemonHunterPlayerComponent.isRooted(player)
                ? ActionResult.FAIL : ActionResult.PASS);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> DemonHunterPlayerComponent.isRooted(player)
                ? ActionResult.FAIL : ActionResult.PASS);
        KnifeAttackApi.registerStabHandler(NoellesRolesCore.id("demon_hunter/root_knife"), DemonHunterConstants.ROOT_INPUT_PRIORITY,
                context -> DemonHunterPlayerComponent.isRooted(context.attacker()) ? KnifeStabResult.CANCEL : KnifeStabResult.PASS);
    }
}
