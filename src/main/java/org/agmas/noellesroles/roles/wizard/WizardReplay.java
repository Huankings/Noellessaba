package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.replay.ReplayGenerator;
import dev.doctor4t.wathe.record.replay.ReplayRegistry;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.UUID;

/** 回放只保存事件参与者和 Wathe 物品数据，玩家姓名与角色始终由 Wathe 的身份时间线格式化。 */
public final class WizardReplay {
    private WizardReplay() {}

    enum Event {
        ATTACK_HIT(NoellesEventIds.WIZARD_ATTACK_HIT, "attack_hit"),
        HEAL(NoellesEventIds.WIZARD_HEAL, "heal"),
        FLOAT_START(NoellesEventIds.WIZARD_FLOAT_START, "float_start"),
        FLOAT_END(NoellesEventIds.WIZARD_FLOAT_END, "float_end"),
        DISARM_HIT(NoellesEventIds.WIZARD_DISARM_HIT, "disarm_hit"),
        DISARM_DROP(NoellesEventIds.WIZARD_DISARM_DROP, "disarm_drop"),
        EXORCISE_START(NoellesEventIds.WIZARD_EXORCISE_START, "exorcise_start"),
        EXORCISE_ENTER(NoellesEventIds.WIZARD_EXORCISE_ENTER, "exorcise_enter"),
        EXORCISE_LEAVE(NoellesEventIds.WIZARD_EXORCISE_LEAVE, "exorcise_leave"),
        EXORCISE_END(NoellesEventIds.WIZARD_EXORCISE_END, "exorcise_end"),
        FAKE_DEATH(NoellesEventIds.WIZARD_FAKE_DEATH, "fake_death"),
        REVIVED(NoellesEventIds.WIZARD_REVIVED, "revived"),
        MOMENT_END(NoellesEventIds.WIZARD_MOMENT_END, "moment_end");

        private final Identifier id;
        private final String translation;

        Event(Identifier id, String translation) {
            this.id = id;
            this.translation = "replay.global.noellesroles.wizard_" + translation;
        }
    }

    public static void register() {
        ReplayRegistry.registerDeathReasonFormatter(NoellesDeathReasons.MAGIC_ATTACK, (record, match, world) ->
                Text.translatable("replay.death.noellesroles.magic_attack",
                        player(record.data(), "target", match), player(record.data(), "actor", match)));
        for (Event event : Event.values()) {
            ReplayRegistry.registerGlobalEventFormatter(event.id, (record, match, world) -> {
                NbtCompound data = record.data();
                Text actor = player(data, "wizard_actor", match);
                return switch (event) {
                    case HEAL -> Text.translatable(event.translation, player(data, "target", match), actor);
                    case DISARM_DROP -> Text.translatable(event.translation, player(data, "target", match),
                            ReplayGenerator.formatItemName(data, world), actor);
                    case ATTACK_HIT, FLOAT_START, FLOAT_END, DISARM_HIT ->
                            Text.translatable(event.translation, actor, player(data, "target", match));
                    default -> Text.translatable(event.translation, actor);
                };
            });
        }
    }

    static void record(ServerWorld world, Event event, ServerPlayerEntity actor, UUID target) {
        record(world, event, actor, actor.getUuid(), target);
    }

    static void record(ServerWorld world, Event event, ServerPlayerEntity actor, UUID actorId, UUID target) {
        GameRecordManager.recordGlobalEvent(world, event.id, actor, data(actorId, target));
    }

    static void recordItem(ServerWorld world, Event event, ServerPlayerEntity actor, UUID target, ItemStack stack) {
        NbtCompound data = data(actor.getUuid(), target);
        GameFunctions.putReplayItemData(data, world, stack);
        GameRecordManager.recordGlobalEvent(world, event.id, actor, data);
    }

    private static NbtCompound data(UUID actor, UUID target) {
        NbtCompound data = new NbtCompound();
        data.putUuid("wizard_actor", actor);
        if (target != null) data.putUuid("target", target);
        return data;
    }

    private static Text player(NbtCompound data, String field, GameRecordManager.MatchRecord match) {
        return data.containsUuid(field) ? ReplayGenerator.formatPlayerName(data.getUuid(field),
                ReplayGenerator.getPlayerInfoCache(match)) : Text.translatable("replay.noellesroles.wizard_unknown");
    }
}
