package org.agmas.noellesroles.client.instinct.roles.detective;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.client.instinct.NoellesInstinctHandlers;
import org.agmas.noellesroles.roles.detective.DetectivePlayerComponent;
import org.agmas.noellesroles.roles.detective.DetectiveTargeting;

/** 由本人的同步结果驱动描边，无需开启主动本能。 */
public final class DetectiveInstinctHandler {
    private DetectiveInstinctHandler() {}

    public static void register() {
        InstinctApi.registerHighlight(NoellesInstinctHandlers.id("detective_trace"),
                NoellesInstinctHandlers.PRIORITY_ABILITY_MARK, (viewer, target) -> {
                    if (!DetectiveTargeting.canInvestigate(viewer)) {
                        return InstinctApi.HighlightResult.pass();
                    }
                    if (!(target instanceof PlayerBodyEntity)
                            && (!(target instanceof PlayerEntity player) || !GameFunctions.isPlayerAliveAndSurvival(player))) {
                        return InstinctApi.HighlightResult.pass();
                    }
                    var trace = DetectivePlayerComponent.KEY.get(viewer).trace(target.getUuid());
                    if (trace == null) {
                        return InstinctApi.HighlightResult.pass();
                    }
                    // 可见性与高优先级的本能隐藏均沿用 Wathe，颜色由实际查验结果决定。
                    Faction faction = trace.bloody() ? Faction.KILLER : Faction.CIVILIAN;
                    return InstinctApi.HighlightResult.color(faction.displayColor());
                });
    }
}
