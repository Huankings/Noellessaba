package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.death.DeathContext;
import dev.doctor4t.wathe.api.death.DeathDecision;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.magician.MagicianPlaybackFakePlayer;
import java.util.Set;
import java.util.UUID;

/** 在伪攻击、重复死亡等拦截之后，普通保护链与疯魔护盾之前消费一次指定来源的致死请求。 */
public final class FriskDeathHandler {
    private FriskDeathHandler() {}

    public static void init() {
        DeathApi.registerEarlyInterceptor(NoellesRolesCore.id("frisk/forgive"),
                DeathApi.PRIORITY_DEATH_PROCESS_STATE, FriskDeathHandler::intercept);
        DeathApi.registerAfterMarkedDead(NoellesRolesCore.id("frisk/cleanup"),
                DeathApi.PRIORITY_FINAL_CLEANUP, context -> {
                    var player = context.serverVictim();
                    if (player == null || context.isProxyDeath()) return;
                    FriskForgivenessManager.invalidate(player);
                    if (FriskPlayerComponent.KEY.get(player).nightVisionTicks > 0) FriskResetHandler.release(player);
                });
    }

    private static DeathDecision intercept(DeathContext context) {
        ServerPlayerEntity owner = context.serverVictim();
        if (owner == null || !context.victimAliveAtStart() || !FriskAbility.isFrisk(owner)
                || TimekeeperSnapshotApi.isRewinding(owner.getServerWorld())) return DeathDecision.PASS;
        var state = FriskPlayerComponent.KEY.get(owner);
        if (state.remaining() <= 0 || state.target() == null) return DeathDecision.PASS;
        // 直接播放攻击携带 magician_owner，延迟攻击可能由假玩家发起。此阶段早于
        // MagicianPlaybackDeathHandler 的 beforeAttempt，不能等待它补归因，更不能读 replay_actor。
        var extra = context.extraDeathDataAtStart();
        UUID source = context.killer() instanceof MagicianPlaybackFakePlayer proxy ? proxy.getMagicianOwnerUuid()
                : extra != null && extra.containsUuid("magician_owner") ? extra.getUuid("magician_owner")
                : context.attributedKillerUuid();
        if (!state.target().equals(source)
                || !(owner.getServerWorld().getPlayerByUuid(source) instanceof ServerPlayerEntity attacker)
                || !FriskAbility.living(attacker)) return DeathDecision.PASS;

        // 提前取出安全位置，先清标记再进入传送和转职事件，避免嵌套伤害二次消费。
        Vec3d safe = state.safe;
        // 皮套动作的外层线程上下文会替换所有回放 actor。临时解除它，让结束记录显示 Frisk，
        // 转职记录显示魔术师本人；离开此作用域后，原动作仍沿用皮套显示身份。
        try (var ignored = org.agmas.noellesroles.roles.magician.MagicianReplayActorContext.push(null, null, null)) {
            FriskForgivenessManager.end(owner);
            if (GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(context.deathReason())) {
                rescue(owner, attacker, safe);
            }
            FriskConversionHandler.forgive(owner, attacker);
        }
        FriskAbility.message(attacker, "forgiven", owner.getGameProfile().getName());
        return DeathDecision.CANCEL;
    }

    private static void rescue(ServerPlayerEntity owner, ServerPlayerEntity attacker, Vec3d fallback) {
        var world = owner.getServerWorld();
        var area = MapVariablesWorldComponent.KEY.get(world).getPlayArea();
        Vec3d destination = fallback;
        // 从最近格向外找有支撑的车内位置，攻击者一同坠下时优先回到标记期间最后一次安全站位。
        for (BlockPos pos : BlockPos.iterateOutwards(attacker.getBlockPos(), FriskConstants.SAFE_RADIUS,
                FriskConstants.SAFE_HEIGHT, FriskConstants.SAFE_RADIUS)) {
            Vec3d feet = Vec3d.ofBottomCenter(pos);
            if (!area.contains(feet) || world.getBlockState(pos.down()).getCollisionShape(world, pos.down()).isEmpty()) continue;
            if (!world.isSpaceEmpty(owner, owner.getBoundingBox().offset(feet.subtract(owner.getPos())))) continue;
            destination = feet;
            break;
        }
        if (destination == null) destination = area.contains(attacker.getPos()) ? attacker.getPos() : area.getCenter();
        owner.stopRiding();
        owner.teleport(world, destination.x, destination.y, destination.z, Set.of(), owner.getYaw(), owner.getPitch());
        owner.setVelocity(Vec3d.ZERO);
        owner.velocityModified = true;
        owner.fallDistance = 0;
    }
}
