package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.gui.CrosshairHudApi;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.item.WizardWandItem;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardMode;
import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

public final class WizardCrosshair {
    private WizardCrosshair() {}

    public static void register() {
        CrosshairHudApi.registerProvider(NoellesRolesCore.id("wizard/wand"), CrosshairHudApi.DEFAULT_PRIORITY,
                WizardCrosshair::render);
    }

    private static CrosshairHudApi.Result render(CrosshairHudApi.Context context) {
        var player = context.player();
        if (!context.mainHandStack().isOf(ModItems.WAND) || !WizardSpells.canUse(player)) return CrosshairHudApi.Result.PASS;
        WizardMode mode = WizardWandItem.mode(context.mainHandStack());
        if (mode != WizardMode.ATTACK && mode != WizardMode.FLOAT) return CrosshairHudApi.Result.PASS;
        double distance = mode == WizardMode.ATTACK ? WizardConstants.ATTACK_RANGE : WizardConstants.FLOAT_RANGE;
        var visible = WeaponTargetingApi.getVisibleAlivePlayerTarget(player, distance);
        var attackable = WeaponTargetingApi.getAttackableAlivePlayerTarget(player, distance);
        boolean target = visible != null && visible.getEntity() instanceof PlayerEntity selected && WizardSpells.isLiving(selected)
                && WeaponTargetingApi.isSameEntityTarget(visible, attackable);
        if (mode == WizardMode.ATTACK) {
            CrosshairHudApi.renderStandardCrosshair(context, target);
        } else {
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
            float progress = player.isUsingItem() ? MathHelper.clamp(player.getItemUseTime() / (float) mode.charge(), 0, 1)
                    : 1.0F - MathHelper.clamp(state.cooldown(mode) / (float) mode.cooldown(state.isRevived()), 0, 1);
            CrosshairHudApi.renderKnifeProgressCrosshair(context, target, target && progress >= 1.0F, progress);
        }
        return CrosshairHudApi.Result.HANDLED;
    }
}
