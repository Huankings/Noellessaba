package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.item.ItemPickupApi;
import dev.doctor4t.wathe.api.item.ItemPickupResult;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class WizardItemPickupHandler {
    private WizardItemPickupHandler() {}

    public static void init() {
        // 标记同时带掉落实体 UUID，其他人拿走再主动交回的物品不会永久禁止原持有者拾取。
        ItemPickupApi.registerRule(NoellesRolesCore.id("wizard/disarm_owner"), WizardConstants.PICKUP_PRIORITY,
                context -> (context.player().getUuid() + "/" + context.itemEntity().getUuid())
                        .equals(context.stack().get(ModItems.WAND_DISARM_LOCK)) ? ItemPickupResult.DENY : ItemPickupResult.PASS);
    }
}
