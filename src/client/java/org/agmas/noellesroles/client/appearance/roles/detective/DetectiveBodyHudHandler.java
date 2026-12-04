package org.agmas.noellesroles.client.appearance.roles.detective;

import dev.doctor4t.wathe.api.client.gui.PlayerBodyHudApi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.agmas.noellesroles.client.appearance.NoellesAppearanceSupport;
import org.agmas.noellesroles.roles.detective.DetectiveConstants;
import org.agmas.noellesroles.roles.detective.DetectivePlayerComponent;
import org.agmas.noellesroles.roles.detective.DetectiveTargeting;

import java.util.List;

/** 在 Wathe 尸体 HUD 上追加与服务端勘察距离一致的使用提示。 */
public final class DetectiveBodyHudHandler {
    private DetectiveBodyHudHandler() {}

    public static void register() {
        PlayerBodyHudApi.registerAdditionalLines(NoellesAppearanceSupport.id("body/detective_examine"),
                PlayerBodyHudApi.DEFAULT_PRIORITY, context -> {
                    var viewer = context.viewer();
                    if (!DetectiveTargeting.canInvestigate(viewer)
                            || DetectiveTargeting.lookedAtBody(viewer) != context.body()) {
                        return List.of();
                    }
                    int remaining = DetectivePlayerComponent.KEY.get(viewer).bodyCooldown();
                    // 绑定改过时展示当前的使用键，冷却则按剩余秒数向上取整。
                    MutableText hint = remaining > 0
                            ? Text.translatable("tip.noellesroles.detective.body.cooldown", DetectiveConstants.cooldownSeconds(remaining))
                            : Text.translatable("tip.noellesroles.detective.body.use",
                                    MinecraftClient.getInstance().options.useKey.getBoundKeyLocalizedText());
                    return List.of(hint.withColor(DetectiveConstants.ROLE_COLOR));
                });
    }
}
