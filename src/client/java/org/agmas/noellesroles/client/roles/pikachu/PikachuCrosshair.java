package org.agmas.noellesroles.client.roles.pikachu;

import dev.doctor4t.wathe.api.client.gui.CrosshairHudApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuAbility;
import org.agmas.noellesroles.roles.pikachu.PikachuPlayerComponent;
import org.agmas.noellesroles.roles.pikachu.PikachuSkill;

public final class PikachuCrosshair {
    private PikachuCrosshair() {}

    public static void register() {
        CrosshairHudApi.registerProvider(NoellesRolesCore.id("pikachu/attack"), CrosshairHudApi.DEFAULT_PRIORITY, context -> {
            var player = context.player();
            if (!PikachuAbility.canSelect(player) || PikachuAbility.isRecruited(player)
                    || PikachuPlayerComponent.KEY.get(player).selected() != PikachuSkill.ATTACK) {
                return CrosshairHudApi.Result.PASS;
            }

            // 只接管实际对准玩家的反馈，默认准心与其它手持物仍由 Wathe 绘制。
            var aim = PikachuAbility.aim(player);
            if (aim == null || aim.target() == null) return CrosshairHudApi.Result.PASS;
            CrosshairHudApi.renderStandardCrosshair(context, true);
            return CrosshairHudApi.Result.HANDLED;
        });
    }
}
