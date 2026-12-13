package org.agmas.noellesroles.roles.mimic;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import dev.doctor4t.wathe.api.Role;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.ModItems;

/**
 * 模仿者职业分配处理器。
 */
public final class MimicRoleAssignedHandler {

    private MimicRoleAssignedHandler() {
    }

    /**
     * 保留旧逻辑：模仿者开局获得一把假匕首。
     */
    public static void onRoleAssigned(PlayerEntity player, Role role) {
        if (!role.equals(NoellesRoleRegistry.MIMIC)) {
            return;
        }

        // 宽恕转职沿用原库存，满包时让新增开局物品落在脚下，避免无声丢失。
        player.getInventory().offerOrDrop(ModItems.FAKE_KNIFE.getDefaultStack());
    }
}
