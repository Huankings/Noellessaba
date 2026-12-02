package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.input.BlindnessSprintApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;

public final class WizardBlindnessSprintHandler {
    private WizardBlindnessSprintHandler() {}

    public static void register() {
        BlindnessSprintApi.registerRule(NoellesRolesCore.id("wizard/exorcism_blindness"), WizardConstants.RULE_PRIORITY,
                (player, effect) -> WizardPlayerComponent.KEY.get(player).ownsBlindness(effect)
                        ? BlindnessSprintApi.Decision.ALLOW : BlindnessSprintApi.Decision.PASS);
    }
}
