package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 召唤回放使用稳定事件 ID 和玩家 UUID，由 Wathe 冻结并格式化事件发生时的身份。 */
public final class MediumReplay {
    private MediumReplay() {}

    enum Event {
        ALIVE(NoellesEventIds.MEDIUM_ALIVE_EVENT, "alive"),
        SENT(NoellesEventIds.MEDIUM_SENT_EVENT, "sent"),
        IGNORED(NoellesEventIds.MEDIUM_IGNORED_EVENT, "ignored"),
        ACCEPTED(NoellesEventIds.MEDIUM_ACCEPTED_EVENT, "accepted"),
        TRANSITION_OFFLINE(NoellesEventIds.MEDIUM_TRANSITION_OFFLINE_EVENT, "transition_offline"),
        POSSESSED(NoellesEventIds.MEDIUM_POSSESSED_EVENT, "possessed"),
        PASSIVE(NoellesEventIds.MEDIUM_PASSIVE_EVENT, "passive"),
        ACTIVE(NoellesEventIds.MEDIUM_ACTIVE_EVENT, "active");
        final Identifier id;
        final String translation;
        Event(Identifier id, String translation) {
            this.id = id;
            this.translation = "replay.global.noellesroles.medium_" + translation;
        }
    }

    public static void register() {
        for (Event event : Event.values()) {
            ReplayRegistry.registerGlobalEventFormatter(event.id, (record, match, world) -> {
                NbtCompound data = record.data();
                List<Text> args = new ArrayList<>();
                boolean hasActor = data.containsUuid("actor");
                if (hasActor) {
                    // Wathe 格式器从该局身份快照构造“阵营色玩家名(职业色职业名)”。
                    args.add(ReplayGenerator.formatPlayerName(
                            data.getUuid("actor"), ReplayGenerator.getPlayerInfoCache(match)));
                }

                NbtList targets = data.getList("target_players", NbtElement.INT_ARRAY_TYPE);
                for (NbtElement target : targets) {
                    args.add(ReplayGenerator.formatPlayerName(
                            NbtHelper.toUuid(target), ReplayGenerator.getPlayerInfoCache(match)));
                }

                // 兼容旧版已经写入的字符串回放；新事件一律使用 UUID 和 Wathe 身份样式。
                if (targets.isEmpty() && data.contains("names", NbtElement.LIST_TYPE)) {
                    NbtList legacyNames = data.getList("names", NbtElement.STRING_TYPE);
                    int firstLegacyTarget = hasActor ? 1 : 0;
                    if (!hasActor && legacyNames.size() > 0) {
                        args.add(Text.literal(legacyNames.getString(0)));
                        firstLegacyTarget = 1;
                    }
                    for (int i = firstLegacyTarget; i < legacyNames.size(); i++) {
                        args.add(Text.literal(legacyNames.getString(i)));
                    }
                }
                return Text.translatable(event.translation, args.toArray());
            });
        }
    }

    static void record(ServerWorld world, Event event, ServerPlayerEntity actor, UUID... targetPlayers) {
        NbtCompound data = new NbtCompound();
        NbtList targets = new NbtList();
        for (UUID targetPlayer : targetPlayers) targets.add(NbtHelper.fromUuid(targetPlayer));
        data.put("target_players", targets);
        GameRecordManager.recordGlobalEvent(world, event.id, actor, data);
    }
}
