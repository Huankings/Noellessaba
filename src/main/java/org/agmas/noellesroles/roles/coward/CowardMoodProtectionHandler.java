package org.agmas.noellesroles.roles.coward;

import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionResult;
import dev.doctor4t.wathe.api.sync.PlayerComponentSyncApi;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 镇静跟随实际服用者；自然衰减、左轮冷却与过量判定读取同一份状态。 */
public final class CowardMoodProtectionHandler {
    private CowardMoodProtectionHandler() {}

    public static void init() {
        // 镇静是扩展自有 NBT 组件；只向已有心情观察权限的客户端同步剩余计时。
        PlayerComponentSyncApi.registerNbtObserverRule(NoellesRolesCore.id("sync/sedative_mood_observers"),
                SedativePlayerComponent.KEY, PlayerComponentSyncApi.DEFAULT_PRIORITY,
                context -> PlayerComponentSyncApi.shouldSyncWith(
                        PlayerMoodComponent.KEY.getId(), context.owner(), context.recipient()));
        PlayerMoodReductionApi.registerRule(NoellesRolesCore.id("mood_reduction/sedative"),
                PlayerMoodReductionApi.DEFAULT_PRIORITY,
                context -> context.cause() == MoodReductionCause.TASK_DRAIN
                        && SedativePlayerComponent.KEY.get(context.player()).isActive()
                        ? MoodReductionResult.SKIP : MoodReductionResult.PASS);
    }
}
