package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesEventIds;
import java.util.List;
import java.util.UUID;

/** 记录命中时的物品快照与施法双方 UUID，不把翻译或当前职业名固化进回放。 */
public final class FriskReplay {
    private FriskReplay() {}

    public static void register() {
        ReplayRegistry.registerItemHitFormatter(Registries.ITEM.getId(ModItems.FORGIVE_BAT), (event, match, world) -> {
            var cache = ReplayGenerator.getPlayerInfoCache(match);
            return Text.translatable("replay.item_hit.noellesroles.forgive_bat",
                    ReplayGenerator.formatPlayerName(event.data().getUuid("actor"), cache),
                    ReplayGenerator.resolveItemName(event.data(), world),
                    ReplayGenerator.formatPlayerName(event.data().getUuid("target"), cache));
        });
        for (Identifier id : List.of(NoellesEventIds.FRISK_APPLIED, NoellesEventIds.FRISK_ENDED,
                NoellesEventIds.FRISK_FAILED, NoellesEventIds.FRISK_OFFLINE)) {
            ReplayRegistry.registerGlobalEventFormatter(id, (event, match, world) -> {
                var cache = ReplayGenerator.getPlayerInfoCache(match);
                Text owner = ReplayGenerator.formatPlayerName(event.data().getUuid("actor"), cache);
                Text target = ReplayGenerator.formatPlayerName(event.data().getUuid("target"), cache);
                String key = "replay.global.noellesroles." + id.getPath();
                return id.equals(NoellesEventIds.FRISK_FAILED) ? Text.translatable(key, owner, target, target)
                        : Text.translatable(key, owner, target);
            });
        }
    }

    static void record(ServerPlayerEntity owner, UUID target, Identifier event) {
        NbtCompound data = new NbtCompound();
        data.putUuid("target", target);
        GameRecordManager.recordGlobalEvent(owner.getServerWorld(), event, owner, data);
    }
}
