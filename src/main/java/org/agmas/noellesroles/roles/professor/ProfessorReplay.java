package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.GameRecordTypes;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.UUID;

/** 职业只提供事件句式；玩家身份、阵营色和带括号物品名统一由 Wathe 回放格式器生成。 */
public final class ProfessorReplay {
    private ProfessorReplay() {}

    enum Kind {
        FEED("feed", NoellesEventIds.PROFESSOR_FEED),
        EXPIRED("expired", NoellesEventIds.PROFESSOR_EXPIRED),
        TRUTH("truth", NoellesEventIds.PROFESSOR_TRUTH),
        REMOTE("remote", NoellesEventIds.PROFESSOR_REMOTE),
        MISSING("missing", NoellesEventIds.PROFESSOR_REMOTE_MISSING),
        DEAD("dead", NoellesEventIds.PROFESSOR_REMOTE_DEAD),
        SILENCED("silenced", NoellesEventIds.PROFESSOR_REMOTE_SILENCED),
        UNAVAILABLE("unavailable", NoellesEventIds.PROFESSOR_REMOTE_UNAVAILABLE);

        private final String suffix;
        private final Identifier id;

        Kind(String suffix, Identifier id) {
            this.suffix = suffix;
            this.id = id;
        }

        String suffix() { return suffix; }
    }

    public static void register() {
        for (Kind kind : Kind.values()) {
            ReplayRegistry.registerGlobalEventFormatter(kind.id, (event, match, world) -> {
                var identities = ReplayGenerator.getPlayerInfoCache(match);
                var data = event.data();
                if (!data.containsUuid("actor") || !data.containsUuid("target")) return null;
                Text actor = ReplayGenerator.formatPlayerName(data.getUuid("actor"), identities);
                Text target = ReplayGenerator.formatPlayerName(data.getUuid("target"), identities);
                Text item = ReplayGenerator.formatItemName(data, world);
                String key = "replay.global.noellesroles.professor_" + kind.suffix;
                return switch (kind) {
                    case EXPIRED, REMOTE -> Text.translatable(key, actor, target, item);
                    case TRUTH -> Text.translatable(key, target, actor, item);
                    case DEAD, SILENCED -> Text.translatable(key, actor, item, target, target);
                    default -> Text.translatable(key, actor, item, target);
                };
            });
        }
    }

    static void log(Kind kind, ServerPlayerEntity actor, UUID target, ProfessorReagent reagent) {
        builder(kind, reagent).actor(actor).putUuid("target", target).record();
    }

    static void expired(ServerPlayerEntity target, UUID actor, ProfessorReagent reagent) {
        // 施加者可能已不在线，Wathe 仍可从事件 UUID 与对局快照恢复其身份。
        builder(Kind.EXPIRED, reagent).world(target.getServerWorld()).target(target).putUuid("actor", actor).record();
    }

    private static GameRecordManager.EventBuilder builder(Kind kind, ProfessorReagent reagent) {
        return GameRecordManager.event(GameRecordTypes.GLOBAL_EVENT)
                .put("event", kind.id.toString()).put("item", Registries.ITEM.getId(reagent.item()).toString());
    }
}
