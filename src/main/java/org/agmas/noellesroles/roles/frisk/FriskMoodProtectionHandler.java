package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 宽恕时刻按已同步的 profile 免除自然衰减，不覆盖其它职业或效果的倍率。 */
public final class FriskMoodProtectionHandler {
    private FriskMoodProtectionHandler() {}

    public static void init() {
        PlayerMoodReductionApi.registerRule(NoellesRolesCore.id("mood_reduction/frisk_psycho"),
                PlayerMoodReductionApi.DEFAULT_PRIORITY,
                context -> context.cause() == MoodReductionCause.TASK_DRAIN
                        && FriskPsychoHandler.isActive(context.player())
                        ? MoodReductionResult.SKIP : MoodReductionResult.PASS);
    }
}
