package org.agmas.noellesroles.roles.angel;

import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 只保护实际受到安抚的玩家；天使本职半速掉心情是独立的倍率。 */
public final class AngelMoodProtectionHandler {
    private AngelMoodProtectionHandler() {}

    public static void init() {
        PlayerMoodReductionApi.registerRule(NoellesRolesCore.id("mood_reduction/angel_soothe"),
                PlayerMoodReductionApi.DEFAULT_PRIORITY,
                context -> context.cause() == MoodReductionCause.TASK_DRAIN
                        && AngelPlayerComponent.KEY.get(context.player()).isSoothed()
                        ? MoodReductionResult.SKIP : MoodReductionResult.PASS);
    }
}
