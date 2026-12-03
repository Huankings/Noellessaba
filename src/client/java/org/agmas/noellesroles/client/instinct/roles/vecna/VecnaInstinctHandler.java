package org.agmas.noellesroles.client.instinct.roles.vecna;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.client.instinct.NoellesInstinctHandlers;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.vecna.VecnaPlayerComponent;

/** 维克那对自己标记目标的被动透视颜色。 */
public final class VecnaInstinctHandler {
    private VecnaInstinctHandler() {}
    public static void register() {
        InstinctApi.registerHighlight(NoellesInstinctHandlers.id("vecna_mark"), NoellesInstinctHandlers.PRIORITY_ABILITY_MARK, (viewer, target) -> {
            if (!(target instanceof PlayerEntity targetPlayer)
                    || viewer.getWorld() != targetPlayer.getWorld()
                    || !GameFunctions.isPlayerAliveAndSurvival(viewer)
                    || GameFunctions.isPlayerSpectatingOrCreative(targetPlayer)) {
                return InstinctApi.HighlightResult.pass();
            }
            GameWorldComponent game = GameWorldComponent.KEY.get(viewer.getWorld());
            if (game.getAssignedRole(viewer.getUuid()) != NoellesRoleRegistry.VECNA
                    || !game.isRole(viewer, NoellesRoleRegistry.VECNA)) {
                return InstinctApi.HighlightResult.pass();
            }
            VecnaPlayerComponent mark = VecnaPlayerComponent.KEY.get(targetPlayer);
            // 主动本能真正生效时交还完整高亮判定，包含其他规则决定的颜色或不显示。
            return mark.isMarked() && viewer.getUuid().equals(mark.getMarker()) && !WatheClient.isInstinctEnabled()
                    ? InstinctApi.HighlightResult.color(NoellesRoleRegistry.VECNA.color())
                    : InstinctApi.HighlightResult.pass();
        });
    }
}
