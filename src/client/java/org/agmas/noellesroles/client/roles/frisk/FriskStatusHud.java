package org.agmas.noellesroles.client.roles.frisk;

import dev.doctor4t.wathe.api.client.hud.HudOverlayApi;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayer;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayout;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.frisk.FriskAbility;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskPlayerComponent;
import java.util.List;

/** 效果优先于并行倒计时的能力冷却，失效后直接显示实际剩余冷却。 */
public final class FriskStatusHud {
    private FriskStatusHud() {}

    public static void register() {
        HudOverlayApi.register(NoellesRolesCore.id("frisk_status"), HudOverlayLayer.MAIN_HUD,
                HudOverlayApi.DEFAULT_PRIORITY, context -> {
                    var player = MinecraftClient.getInstance().player;
                    if (!FriskAbility.isFrisk(player) || !GameWorldComponent.KEY.get(player.getWorld()).isRunning()) return;
                    var mark = FriskPlayerComponent.KEY.get(player);
                    int cooldown = AbilityPlayerComponent.KEY.get(player).cooldown;
                    Text status;
                    if (mark.target() != null && mark.remaining() > 0) {
                        status = Text.translatable("hud.noellesroles.frisk.active",
                                Math.ceilDiv(mark.remaining(), FriskConstants.TICKS_PER_SECOND), FriskClient.name(mark.target()));
                    } else if (cooldown > 0) {
                        status = Text.translatable("hud.noellesroles.frisk.cooldown",
                                Math.ceilDiv(cooldown, FriskConstants.TICKS_PER_SECOND));
                    } else {
                        status = Text.translatable("hud.noellesroles.frisk.ready");
                    }
                    HudOverlayLayout.drawBottomRightLines(context, List.of(status), FriskConstants.ROLE_COLOR);
                });
    }
}
