package org.agmas.noellesroles.client.instinct.roles.frisk;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskPsychoHandler;

/** 仅在主动本能实际开启时隐藏，普通旁观视角和未开本能的职业被动仍然交回原规则。 */
public final class FriskInstinctHandler {
    private FriskInstinctHandler() {}
    public static void register() {
        InstinctApi.registerHighlight(NoellesRolesCore.id("frisk/instinct"), FriskConstants.INSTINCT_PRIORITY,
                (viewer, target) -> {
                    if (target instanceof PlayerEntity player && WatheClient.isInstinctEnabled()
                            && GameFunctions.isPlayerAliveAndSurvival(viewer) && FriskPsychoHandler.isActive(player)) {
                        var role = GameWorldComponent.KEY.get(viewer.getWorld()).getRole(viewer);
                        if (role != null && !role.isInnocent()) return InstinctApi.HighlightResult.hide();
                    }
                    return InstinctApi.HighlightResult.pass();
                });
    }
}
