package org.agmas.noellesroles.client.roles.dreamer;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import dev.doctor4t.wathe.api.client.mood.MoodHudApi;
import dev.doctor4t.wathe.api.client.mood.MoodHudStyle;
import net.minecraft.util.Util;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * 梦者心情 HUD。
 */
public final class DreamerMoodHud {
    private static final Identifier DREAMER_MOOD = Identifier.of(NoellesRolesCore.MOD_ID, "hud/mood_dreamer");

    private DreamerMoodHud() {
    }

    public static void register() {
        MoodHudApi.registerRoleStyle(NoellesRoleRegistry.DREAMER, MoodHudStyle
                .builder(DREAMER_MOOD)
                .barColor(context -> rainbowColor())
                .build());
    }

    private static int rainbowColor() {
        // 保留六秒循环，单调时钟避免系统时间改变时突然变色，进度和透明度由 Wathe 处理。
        float rainbowTime = Math.floorMod(Util.getMeasuringTimeMs(), 6000L) / 6000f;
        return MathHelper.hsvToRgb(rainbowTime, 1f, 1f);
    }
}
