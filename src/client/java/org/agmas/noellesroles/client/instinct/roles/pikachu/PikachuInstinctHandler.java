package org.agmas.noellesroles.client.instinct.roles.pikachu;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuAbility;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;
import org.agmas.noellesroles.roles.pikachu.PikachuPlayerComponent;

public final class PikachuInstinctHandler {
    private PikachuInstinctHandler() {}

    public static void register() {
        InstinctApi.registerAvailability(NoellesRolesCore.id("pikachu/stun_availability"),
                PikachuConstants.INSTINCT_SUPPRESSION_PRIORITY, viewer -> suppressed(viewer)
                        ? InstinctApi.AvailabilityResult.DISABLE : InstinctApi.AvailabilityResult.PASS);
        // 有些被动标记不读取是否开启主动本能。再拦描边接口，原版发光叠层仍照常绘制。
        InstinctApi.registerHighlight(NoellesRolesCore.id("pikachu/stun_highlight"),
                PikachuConstants.INSTINCT_SUPPRESSION_PRIORITY, (viewer, target) -> suppressed(viewer)
                        ? InstinctApi.HighlightResult.hide() : InstinctApi.HighlightResult.pass());
    }

    private static boolean suppressed(PlayerEntity viewer) {
        return PikachuPlayerComponent.KEY.get(viewer).isStunned()
                && PikachuAbility.isLiving(viewer) && PikachuAbility.isNonInnocent(viewer);
    }
}
