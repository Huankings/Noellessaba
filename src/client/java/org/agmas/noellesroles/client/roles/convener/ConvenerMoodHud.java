package org.agmas.noellesroles.client.roles.convener;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import net.minecraft.util.Identifier;

/**
 * 召集者心情 HUD 样式。
 */
public final class ConvenerMoodHud {
    private static final Identifier CONVENER_MOOD = Identifier.of(NoellesRolesCore.MOD_ID, "hud/mood_convener");

    private ConvenerMoodHud() {
    }

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.CONVENER, MoodHudStyle
                .builder(CONVENER_MOOD)
                .barGradient(context -> {
                    // 一帧只读一次相位，保留蓝紫玫瑰色流动，条尾由 Wathe 按浮点坐标裁切。
                    float phase = ConvenerColorHelper.getCurrentPhase();
                    return position -> ConvenerColorHelper.getAnimatedColor(
                            phase + (float) position * ConvenerColorHelper.FLOW_COLORS.length, 1f);
                })
                .build());
    }

}
