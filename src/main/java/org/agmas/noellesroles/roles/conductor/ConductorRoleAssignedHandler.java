package org.agmas.noellesroles.roles.conductor;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.ModItems;

/**
 * 列车长职业分配处理器。
 */
public final class ConductorRoleAssignedHandler {

    private ConductorRoleAssignedHandler() {
    }

    /**
     * 保留旧开局物资：
     * 万能钥匙、开锁器、假左轮。
     */
    public static void onRoleAssigned(PlayerEntity player, Role role) {
        if (!role.equals(NoellesRoleRegistry.CONDUCTOR)) {
            return;
        }

        // 宽恕转职沿用原库存，满包时让新增开局物品落在脚下，避免无声丢失。
        player.getInventory().offerOrDrop(ModItems.MASTER_KEY.getDefaultStack());
        player.getInventory().offerOrDrop(WatheItems.LOCKPICK.getDefaultStack());
        player.getInventory().offerOrDrop(ModItems.FAKE_REVOLVER.getDefaultStack());
    }
}
