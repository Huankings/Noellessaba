package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.GameRecordTypes;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.jetbrains.annotations.Nullable;

/** 爪印和时刻事件使用 Wathe 的玩家身份快照与回放显示样式。 */
public final class DemonHunterReplay {
    private DemonHunterReplay() {
    }

    public static void record(Identifier event, ServerPlayerEntity actor, @Nullable ServerPlayerEntity target) {
        // 由 Wathe 写入标准 actor/target UUID，并在事件发生时冻结回放身份。
        GameRecordManager.event(GameRecordTypes.GLOBAL_EVENT)
                .actor(actor)
                .target(target)
                .put("event", event.toString())
                .record();
    }

    public static void init() {
        register(NoellesEventIds.DEMON_MARK_APPLIED, true);
        register(NoellesEventIds.DEMON_MARK_EXPIRED, false);
        register(NoellesEventIds.DEMON_MARK_VICTIM_ROOT, true);
        register(NoellesEventIds.DEMON_MARK_SELF_ROOT, false);
        register(NoellesEventIds.DEMON_MARK_ROOT_END, false);
        register(NoellesEventIds.DEMON_MOMENT_START, false);
    }

    private static void register(Identifier event, boolean hasTarget) {
        ReplayRegistry.registerGlobalEventFormatter(event, (entry, match, world) -> {
            NbtCompound data = entry.data();
            if (data == null || !data.containsUuid("actor")) {
                return null;
            }

            // 使用当前事件的身份缓存，让 Wathe 统一处理阵营色、职业色与回放显示模式。
            var playerInfo = ReplayGenerator.getPlayerInfoCache(match);
            Text actor = ReplayGenerator.formatPlayerName(data.getUuid("actor"), playerInfo);
            String key = "replay.global.noellesroles." + event.getPath();
            if (!hasTarget) {
                return Text.translatable(key, actor);
            }

            // 旧版的双人事件保留了目标 UUID，读取旧字段也能套用 Wathe 的身份样式。
            String targetKey = data.containsUuid("target") ? "target" : "mark_target";
            if (!data.containsUuid(targetKey)) {
                return null;
            }
            Text target = ReplayGenerator.formatPlayerName(data.getUuid(targetKey), playerInfo);
            return Text.translatable(key, actor, target);
        });
    }
}
