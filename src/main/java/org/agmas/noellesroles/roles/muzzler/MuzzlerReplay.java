package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.UUID;

/** 使用 Wathe 的事件身份快照和玩家格式器，职业只提供事件文案。 */
public final class MuzzlerReplay {
    private MuzzlerReplay() {
    }

    enum Event {
        MARKED(NoellesEventIds.MUZZLER_MARKED, "marked"),
        EXPIRED(NoellesEventIds.MUZZLER_MARK_EXPIRED, "mark_expired"),
        RELEASED(NoellesEventIds.MUZZLER_RELEASED, "released"),
        ENDED(NoellesEventIds.MUZZLER_SILENCE_ENDED, "silence_ended");

        private final Identifier id;
        private final String translation;

        Event(Identifier id, String suffix) {
            this.id = id;
            this.translation = "replay.global.noellesroles.muzzler_" + suffix;
        }
    }

    public static void register() {
        for (Event event : Event.values()) {
            ReplayRegistry.registerGlobalEventFormatter(event.id, (record, match, world) -> {
                var identities = ReplayGenerator.getPlayerInfoCache(match);
                NbtCompound data = record.data();
                return Text.translatable(event.translation,
                        ReplayGenerator.formatPlayerName(data.getUuid("actor"), identities),
                        ReplayGenerator.formatPlayerName(data.getUuid("target"), identities));
            });
        }
    }

    static void record(Event event, ServerPlayerEntity actor, UUID target) {
        NbtCompound extra = new NbtCompound();
        extra.putUuid("target", target);
        GameRecordManager.recordGlobalEvent(actor.getServerWorld(), event.id, actor, extra);
    }
}
