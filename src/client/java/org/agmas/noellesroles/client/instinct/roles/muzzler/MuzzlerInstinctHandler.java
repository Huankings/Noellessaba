package org.agmas.noellesroles.client.instinct.roles.muzzler;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbility;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbilityComponent;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConstants;

/** 只向施法者显示当前受术者，优先级低于 Wathe 主动本能与其他身份规则。 */
public final class MuzzlerInstinctHandler {
    private MuzzlerInstinctHandler() {
    }

    public static void register() {
        InstinctApi.registerHighlight(NoellesRolesCore.id("muzzler/silenced_target"),
                MuzzlerConstants.PASSIVE_HIGHLIGHT_PRIORITY, (viewer, target) -> {
                    if (target instanceof PlayerEntity player && MuzzlerAbility.canCast(viewer)
                            && MuzzlerAbility.canParticipate(player) && TargetVisibilityApi.canRenderPlayer(viewer, player)
                            && player.getUuid().equals(MuzzlerAbilityComponent.KEY.get(viewer).activeTarget())) {
                        return InstinctApi.HighlightResult.color(MuzzlerConstants.ROLE_COLOR);
                    }
                    return InstinctApi.HighlightResult.pass();
                });
    }
}
