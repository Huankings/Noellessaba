package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.item.ItemPickupApi;
import dev.doctor4t.wathe.api.item.ItemPickupResult;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;

/** 猎枪继承普通枪械限拾，临时双枪只由猎魔时刻派发。 */
public final class DemonHunterItemPickupHandler {
    /** 必须先于仇杀客特权，避免招募缴械被持枪豁免绕过。 */
    private static final int PRIORITY = 310;

    private DemonHunterItemPickupHandler() {
    }

    public static void init() {
        ItemPickupApi.registerRule(NoellesRolesCore.id("demon_hunter/gun_pickup"), PRIORITY, context -> {
            if (DemonHunterGunHandler.isDualGun(context.stack())) return ItemPickupResult.DENY;
            boolean pickingHuntingGun = context.stack().isOf(ModItems.HUNTING_GUN);
            if (!pickingHuntingGun && !context.stack().isOf(WatheItems.REVOLVER)) return ItemPickupResult.PASS;
            var player = context.player();
            // 按 Wathe 的存活判定豁免旁观或创造玩家，有特殊存活授权时仍受猎魔枪与左轮的双向限拾约束。
            Item otherGun = pickingHuntingGun ? WatheItems.REVOLVER : ModItems.HUNTING_GUN;
            if (!GameFunctions.isPlayerSpectatingOrCreative(player)
                    && player.getInventory().contains(stack -> stack.isOf(otherGun))) {
                return ItemPickupResult.DENY;
            }
            if (!pickingHuntingGun) return ItemPickupResult.PASS;
            if (KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid())) return ItemPickupResult.DENY;
            if (DemonHunterRules.isDebugCreative(player)) return ItemPickupResult.PASS;
            if (DemonHunterRules.isHostile(player) && !context.game().isRole(player, NoellesRoleRegistry.EXECUTIONER)) {
                return ItemPickupResult.DENY;
            }
            return ItemPickupResult.PASS;
        });
    }

    public static void dropRecruitedHuntingGuns(ServerPlayerEntity player) {
        // 只缴普通猎枪。已开启猎魔时刻的护盾、双枪、计时器均继续运行。
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isOf(ModItems.HUNTING_GUN)) continue;
            if (player.dropItem(stack.copy(), true, false) != null) player.getInventory().setStack(slot, ItemStack.EMPTY);
        }
        player.playerScreenHandler.sendContentUpdates();
    }
}
