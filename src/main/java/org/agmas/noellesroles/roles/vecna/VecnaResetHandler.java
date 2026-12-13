package org.agmas.noellesroles.roles.vecna;

import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotParticipant;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;

/** 维克那标记与颠倒状态的玩家硬重置规则。 */
public final class VecnaResetHandler {
    // 服务端主线程使用。死亡批次可以回溯；对局和正式转职批次与 Wathe 的职业表持久边界一致。
    private static final Map<ServerWorld, Round> rounds = new WeakHashMap<>();

    private VecnaResetHandler() {}

    public static void init() {
        ResetPlayerEvent.EVENT.register(player -> VecnaPlayerComponent.KEY.get(player).reset());
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> rounds.put(world, new Round()));
        GameEvents.BEFORE_GAME_STOP.register(rounds::remove);
        GameEvents.ON_FINISH_FINALIZE.register((world, game) -> rounds.remove(world));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                VecnaPlayerComponent.KEY.get(handler.player).discardInvalidMark(handler.player.getServerWorld()));
        GameEvents.ON_ASSIGNED_ROLE_CHANGED.register((world, owner, oldRole, newRole) -> {
            if (oldRole == NoellesRoleRegistry.VECNA && newRole != NoellesRoleRegistry.VECNA) {
                rounds.computeIfAbsent(world, ignored -> new Round()).roleBatches.put(owner, UUID.randomUUID());
                clearOnlineMarksBy(world, owner);
                // 软转职也要释放旧 profile 锁定的标记球棒，否则新职业会继续被锁在不可用的球棒上。
                var player = world.getPlayerByUuid(owner);
                if (player != null && PsychoModeApi.isActive(player, VecnaPsychoHandler.PROFILE_ID)) {
                    PsychoModeApi.stop(player, true);
                }
            }
        });
        TimekeeperSnapshotApi.registerParticipant(new MarkBatchesSnapshot());
    }

    static void invalidateMarksBy(ServerWorld world, UUID owner) {
        if (!GameWorldComponent.KEY.get(world).isRunning() || TimekeeperSnapshotApi.isRewinding(world)) {
            return;
        }
        rounds.computeIfAbsent(world, ignored -> new Round()).ownerBatches.put(owner, UUID.randomUUID());
        clearOnlineMarksBy(world, owner);
    }

    private static void clearOnlineMarksBy(ServerWorld world, UUID owner) {
        // 在线目标立即同步；批次变化使离线目标下次登录也能识别旧标记，即使施加者已经转回维克那。
        for (ServerPlayerEntity player : world.getPlayers()) {
            VecnaPlayerComponent.KEY.get(player).clearMarkBy(owner);
        }
    }

    static UUID getRoundId(ServerWorld world) {
        return rounds.computeIfAbsent(world, ignored -> new Round()).id;
    }

    static @Nullable UUID getOwnerBatch(ServerWorld world, UUID owner) {
        Round round = rounds.get(world);
        return round == null ? null : round.ownerBatches.get(owner);
    }

    /** 宽恕回滚时与正式职业一同恢复，避免历史帧中的有效标记在下一刻被丢弃。 */
    public static void restoreRoleBatch(ServerWorld world, UUID owner, @Nullable UUID batch) {
        Round round = rounds.get(world);
        if (round == null) return;
        if (batch == null) round.roleBatches.remove(owner);
        else round.roleBatches.put(owner, batch);
    }

    public static @Nullable UUID getOwnerRoleBatch(ServerWorld world, UUID owner) {
        Round round = rounds.get(world);
        return round == null ? null : round.roleBatches.get(owner);
    }

    static boolean isCurrentRound(ServerWorld world, UUID roundId) {
        Round round = rounds.get(world);
        return round != null && Objects.equals(roundId, round.id);
    }

    private static final class Round {
        private final UUID id = UUID.randomUUID();
        private final Map<UUID, UUID> ownerBatches = new HashMap<>();
        // 原始职业表通常不随时停回溯，防止转职再转回后从旧历史帧恢复已经撤销的标记。
        private final Map<UUID, UUID> roleBatches = new HashMap<>();
    }

    /** 施加者的死亡可以回溯，恢复对应批次才能保住历史帧中的有效标记。 */
    private static final class MarkBatchesSnapshot implements TimekeeperSnapshotParticipant {
        @Override
        public Identifier id() {
            return NoellesRolesCore.id("vecna_mark_batches");
        }

        @Override
        public @Nullable NbtCompound captureWorldState(ServerWorld world, RegistryWrapper.WrapperLookup lookup) {
            Round round = rounds.get(world);
            if (round == null || round.ownerBatches.isEmpty()) {
                return null;
            }
            NbtList batches = new NbtList();
            round.ownerBatches.forEach((owner, batch) -> {
                NbtCompound entry = new NbtCompound();
                entry.putUuid("owner", owner);
                entry.putUuid("batch", batch);
                batches.add(entry);
            });
            NbtCompound state = new NbtCompound();
            state.put("batches", batches);
            return state;
        }

        @Override
        public void restoreWorldState(ServerWorld world, @Nullable NbtCompound data,
                                      RegistryWrapper.WrapperLookup lookup, boolean syncClientState) {
            Round round = rounds.get(world);
            if (round == null) {
                return;
            }
            round.ownerBatches.keySet().removeIf(owner -> !TimekeeperSnapshotApi.isProtectedFromCurrentRewind(world, owner));
            if (data == null) {
                return;
            }
            for (NbtElement element : data.getList("batches", NbtElement.COMPOUND_TYPE)) {
                NbtCompound entry = (NbtCompound) element;
                UUID owner = entry.getUuid("owner");
                if (!TimekeeperSnapshotApi.isProtectedFromCurrentRewind(world, owner)) {
                    round.ownerBatches.put(owner, entry.getUuid("batch"));
                }
            }
        }
    }
}
