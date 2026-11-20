package org.agmas.noellesroles.roles.phantom;

import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

public final class PhantomAbility {

    private PhantomAbility() {}

    /**
     * 处理幻灵的技能使用
     * @param player 幻灵玩家
     */
    public static void handle(ServerPlayerEntity player) {
        var gameWorld = GameWorldComponent.KEY.get(player.getWorld());
        // 狭缝属于特殊存活旁观，必须独立检查，避免直接调用能力时绕过网络入口的拦截。
        if (!gameWorld.isRole(player, NoellesRoleRegistry.PHANTOM)
                || !GameFunctions.isPlayerAliveAndSurvival(player)
                || TimekeeperPlayerComponent.KEY.get(player).isInTimeRift()) return;

        var ability = AbilityPlayerComponent.KEY.get(player);
        if (ability.cooldown > 0) return;

        // 添加固定时长隐身，并同步记录这次隐身的生命周期。
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, PhantomConstants.INVISIBILITY_DURATION_TICKS, 0, true, false, true));
        PhantomPlayerComponent.KEY.get(player).startInvisibility();
        GameRecordManager.recordGlobalEvent(player.getServerWorld(), NoellesEventIds.PHANTOM_INVISIBILITY_STARTED_EVENT, player, null);
        ability.cooldown = PhantomConstants.ABILITY_COOLDOWN_TICKS;
        ability.sync();
    }
}
