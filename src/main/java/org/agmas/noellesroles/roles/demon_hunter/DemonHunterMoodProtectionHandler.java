package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 猎魔时刻免除任务自然衰减与普通扣减；Wathe 会先放行误伤惩罚和管理员指令。 */
public final class DemonHunterMoodProtectionHandler {
    private DemonHunterMoodProtectionHandler() {
    }

    public static void init() {
        // 两端都读取已同步的猎魔时刻和职业状态，结束或回溯后立即按当前状态重新判断。
        PlayerMoodReductionApi.registerRule(
                NoellesRolesCore.id("mood_reduction/demon_hunting_time"),
                PlayerMoodReductionApi.DEFAULT_PRIORITY,
                context -> DemonHunterPsychoHandler.isMomentActive(context.player())
                        ? MoodReductionResult.SKIP
                        : MoodReductionResult.PASS);
    }
}
