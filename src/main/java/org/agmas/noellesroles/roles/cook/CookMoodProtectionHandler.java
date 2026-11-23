package org.agmas.noellesroles.roles.cook;

import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 厨师疯魔按已同步的 profile 免除自然衰减，不覆盖其它职业或效果的倍率。 */
public final class CookMoodProtectionHandler {
    private CookMoodProtectionHandler() {}

    public static void init() {
        PlayerMoodReductionApi.registerRule(NoellesRolesCore.id("mood_reduction/cook_psycho"),
                PlayerMoodReductionApi.DEFAULT_PRIORITY,
                context -> context.cause() == MoodReductionCause.TASK_DRAIN
                        && CookPsychoHandler.isCookPsychoActive(context.player())
                        ? MoodReductionResult.SKIP : MoodReductionResult.PASS);
    }
}
