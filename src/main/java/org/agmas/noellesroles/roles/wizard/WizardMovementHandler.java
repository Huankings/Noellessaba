package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.movement.PlayerMovementApi;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class WizardMovementHandler {
    private WizardMovementHandler() {}

    public static void init() {
        PlayerMovementApi.registerSpeedModifier(NoellesRolesCore.id("wizard/revived_speed"), WizardConstants.RULE_PRIORITY,
                context -> active(context.player()) ? PlayerMovementApi.MovementSpeedResult.multiply(WizardConstants.MOMENT_SPEED)
                        : PlayerMovementApi.MovementSpeedResult.pass());
        // 保留原本有限体力上限，只有消耗规则随绝境切换。
        PlayerStaminaApi.registerConsumptionRule(NoellesRolesCore.id("wizard/revived_stamina"), WizardConstants.RULE_PRIORITY,
                context -> active(context.player()) ? PlayerStaminaApi.StaminaConsumptionResult.SKIP
                        : PlayerStaminaApi.StaminaConsumptionResult.PASS);
    }

    private static boolean active(PlayerEntity player) {
        return WizardSpells.isWizard(player) && WizardPlayerComponent.KEY.get(player).isRevived();
    }
}
