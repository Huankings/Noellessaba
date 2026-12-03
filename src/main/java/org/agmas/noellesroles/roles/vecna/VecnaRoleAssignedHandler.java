package org.agmas.noellesroles.roles.vecna;

import dev.doctor4t.wathe.api.Role;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 维克那分配职业时设置开局技能冷却并清除旧的临时状态。 */
public final class VecnaRoleAssignedHandler {
    private VecnaRoleAssignedHandler() {}
    public static void onRoleAssigned(net.minecraft.entity.player.PlayerEntity player, Role role) {
        // 本方法处理玩家作为被标记者的状态；旧维克那向他人施加的标记由正式转职事件撤销。
        VecnaPlayerComponent state = VecnaPlayerComponent.KEY.get(player);
        if (state.isPermanentlyMarked()) {
            state.setPsychoInverted(false);
        } else {
            state.reset();
        }
        if (role == NoellesRoleRegistry.VECNA) {
            AbilityPlayerComponent.KEY.get(player).setCooldown(VecnaConstants.ABILITY_START_COOLDOWN_TICKS);
        }
    }
}
