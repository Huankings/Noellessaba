package org.agmas.noellesroles.client.instinct.roles.wizard;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

public final class WizardInstinctHandler {
    private WizardInstinctHandler() {}

    public static void register() {
        var id = NoellesRolesCore.id("wizard/moment_instinct");
        InstinctApi.registerAvailability(id, WizardConstants.RULE_PRIORITY,
                viewer -> active(viewer) ? InstinctApi.AvailabilityResult.ENABLE : InstinctApi.AvailabilityResult.PASS);
        InstinctApi.registerHighlight(id, WizardConstants.RULE_PRIORITY,
                (viewer, target) -> active(viewer) && target instanceof PlayerEntity player && player != viewer
                        && WizardSpells.isLiving(player) ? InstinctApi.HighlightResult.color(WizardConstants.INSTINCT_COLOR)
                        : InstinctApi.HighlightResult.pass());
    }

    private static boolean active(PlayerEntity viewer) {
        return WizardSpells.isLiving(viewer) && WizardSpells.isWizard(viewer) && WizardPlayerComponent.KEY.get(viewer).isRevived();
    }
}
