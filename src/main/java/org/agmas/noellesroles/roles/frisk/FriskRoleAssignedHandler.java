package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.Role;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 覆盖 Harpy 分配事件刚写入的通用冷却，中途转为 Frisk 也适用。 */
public final class FriskRoleAssignedHandler {
    private FriskRoleAssignedHandler() {}

    public static void onRoleAssigned(PlayerEntity player, Role role) {
        if (role != NoellesRoleRegistry.FRISK) return;
        FriskPlayerComponent.KEY.get(player).reset();
        AbilityPlayerComponent.KEY.get(player).setCooldown(FriskConstants.INITIAL_COOLDOWN);
    }
}
