package org.agmas.noellesroles.client.roles.medium;

import dev.doctor4t.wathe.api.client.hud.HudOverlayApi;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayer;
import dev.doctor4t.wathe.api.client.hud.HudOverlayLayout;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import org.agmas.noellesroles.roles.medium.MediumPhase;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import java.util.List;

/** 右下角显示灵媒状态，邀请和同意倒计时用独立文字层，不覆盖 actionbar。 */
public final class MediumStatusHud {
    private MediumStatusHud() {}

    public static void register() {
        // MAIN_HUD 先于 Wathe 黑幕绘制，开局时会被黑幕盖住，并随黑幕淡出自然显现。
        HudOverlayApi.register(NoellesRolesCore.id("medium_status"), HudOverlayLayer.MAIN_HUD, HudOverlayApi.DEFAULT_PRIORITY, context -> {
            var client = MinecraftClient.getInstance();
            var player = client.player;
            var state = MediumClient.state();
            if (player == null || state == null) return;
            var gameWorld = GameWorldComponent.KEY.get(player.getWorld());
            if (!gameWorld.isRunning()) return;
            int hudColor = MediumConstants.ROLE_COLOR;
            int seconds = MediumClient.seconds();
            Text key = MediumClient.keyName();
            if (state.medium() && GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.MEDIUM)
                    && GameFunctions.isPlayerAliveAndSurvival(player) && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift()) {
                Text status = switch (state.phase()) {
                    case INVITED -> text("sent", seconds);
                    case TRANSITION -> text("transition", seconds);
                    case POSSESSED -> text("release", key);
                    case IDLE -> seconds > 0 ? text("cooldown", seconds) : text("ready", key);
                };
                HudOverlayLayout.drawBottomRightLines(context, List.of(text("selected", MediumClient.selectedName()), status), hudColor);
            }
            Text prompt = null;
            if (!state.medium() && state.phase() == MediumPhase.INVITED && seconds > 0) {
                prompt = text("invitation", state.otherName(), seconds, key);
            } else if (state.phase() == MediumPhase.TRANSITION) {
                prompt = text(state.medium() ? "medium_transition" : "soul_transition", state.otherName(), seconds);
            }
            if (prompt != null) {
                var renderer = client.textRenderer;
                int y = context.height() - MediumConstants.INVITE_HUD_BOTTOM;
                for (var line : renderer.wrapLines(prompt, Math.max(1, context.width() - MediumConstants.HUD_EDGE_PADDING * 2))) {
                    context.drawContext().drawTextWithShadow(renderer, line, (context.width() - renderer.getWidth(line)) / 2, y, hudColor);
                    y += renderer.fontHeight;
                }
            }
        });
    }

    private static Text text(String key, Object... args) {
        return Text.translatable("hud.noellesroles.medium." + key, args);
    }
}
