package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.api.client.gui.CrosshairHudApi;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunHandler;
import org.agmas.noellesroles.roles.demon_hunter.DemonHuntingMarkItem;

/** 按当前可开火手部或爪印蓄力状态渲染准心。 */
public final class DemonHunterCrosshair {
    private DemonHunterCrosshair() {
    }

    public static void register() {
        CrosshairHudApi.registerProvider(NoellesRolesCore.id("crosshair/demon_hunter"),
                DemonHunterConstants.CROSSHAIR_PRIORITY, DemonHunterCrosshair::render);
    }

    private static CrosshairHudApi.Result render(CrosshairHudApi.Context context) {
        var player = context.player();
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        if ((main.isOf(ModItems.DEMON_HUNTING_MARK) || off.isOf(ModItems.DEMON_HUNTING_MARK))
                && DemonHuntingMarkItem.canUse(player)) {
            boolean locked = DemonHuntingMarkItem.findTarget(player) != null;
            float charge = player.isUsingItem() && player.getActiveItem().isOf(ModItems.DEMON_HUNTING_MARK)
                    ? Math.min(1.0F, (player.getItemUseTime() + context.tickDelta()) / DemonHunterConstants.MARK_CHARGE) : 0;
            CrosshairHudApi.renderKnifeProgressCrosshair(context, locked, locked && charge >= 1, charge);
            return CrosshairHudApi.Result.HANDLED;
        }
        ItemStack firing = ItemStack.EMPTY;
        if (DemonHunterGunHandler.canFire(player, Hand.MAIN_HAND, main)) {
            firing = main;
        } else if ((main.isEmpty() || DemonHunterGunHandler.isGun(main))
                && DemonHunterGunHandler.canFire(player, Hand.OFF_HAND, off)) {
            firing = off;
        } else if (!DemonHunterGunHandler.isGun(main) && !DemonHunterGunHandler.isGun(off)) {
            return CrosshairHudApi.Result.PASS;
        }
        boolean locked = false;
        if (!firing.isEmpty()) {
            double range = DemonHunterGunHandler.range(firing);
            locked = WeaponTargetingApi.isSameEntityTarget(WeaponTargetingApi.resolveVisibleGunTarget(player, firing, range),
                    WeaponTargetingApi.resolveAttackableGunTarget(player, firing, range));
        }
        CrosshairHudApi.renderStandardCrosshair(context, locked);
        return CrosshairHudApi.Result.HANDLED;
    }
}
