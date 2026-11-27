package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.api.PlayerLifeStateApi;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.noellesroles.api.timekeeper.TimekeeperRewindListener;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotParticipant;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import java.util.*;

/** 成对恢复会话和物品归属。名单、私人选择和邀请属于当前连接，不倒放。 */
public final class MediumRewind implements TimekeeperSnapshotParticipant, TimekeeperRewindListener {
    public static final Identifier ID = NoellesRolesCore.id("medium_sessions");
    /** 参与者快照与生命周期监听器共用唯一 ID 命名空间，因此监听器必须使用另一个 id。 */
    private static final Identifier LISTENER_ID = NoellesRolesCore.id("medium_rewind_listener");
    private final Map<ServerWorld, List<MediumSession>> original = new WeakHashMap<>();
    private final Map<ServerWorld, Set<UUID>> protectedPlayers = new WeakHashMap<>();

    static void init() {
        MediumRewind rewind = new MediumRewind();
        TimekeeperSnapshotApi.registerParticipant(rewind);
        TimekeeperSnapshotApi.registerRewindListener(LISTENER_ID, 0, rewind);
    }

    @Override public Identifier id() { return ID; }

    /** 如果现行会话的一方受保护，另一方也必须保留，避免从另一时点复制出同一物品栏。 */
    public static void includeCurrentPartners(ServerWorld world, Set<UUID> protectedIds) {
        MediumManager.Round round = MediumManager.round(world);
        if (round == null) return;
        for (MediumSession session : round.sessions.values()) {
            if (session.phase.attached() && (protectedIds.contains(session.medium) || protectedIds.contains(session.soul))) {
                protectedIds.add(session.medium);
                protectedIds.add(session.soul);
            }
        }
    }

    /** 历史帧中附身双方必须一起复原，或一起保留当下状态。 */
    public static boolean canRestoreFrame(ServerWorld world, NbtCompound data, Set<UUID> protectedIds) {
        if (data == null) return true;
        for (var value : data.getList("sessions", NbtList.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) value;
            UUID medium = entry.getUuid("medium");
            UUID soul = entry.getUuid("soul");
            if (protectedIds.contains(medium) && protectedIds.contains(soul)) continue;
            if (protectedIds.contains(medium) || protectedIds.contains(soul)
                    || MediumManager.player(world, medium) == null || MediumManager.player(world, soul) == null) return false;
        }
        return true;
    }

    @Override
    public NbtCompound captureWorldState(ServerWorld world, RegistryWrapper.WrapperLookup lookup) {
        MediumManager.Round round = MediumManager.round(world);
        if (round == null) return null;
        NbtCompound state = new NbtCompound();
        NbtList sessions = new NbtList();
        for (MediumSession session : round.sessions.values()) {
            if (!session.phase.attached()) continue;
            NbtCompound entry = new NbtCompound();
            entry.putUuid("id", session.id);
            entry.putUuid("medium", session.medium);
            entry.putUuid("soul", session.soul);
            entry.putString("phase", session.phase.name());
            entry.putLong("remaining", Math.max(0, session.deadline - world.getTime()));
            entry.put("original_soul", session.originalSoul.copy());
            // 身体姿态与同一会话归属一起倒放，旧快照缺失此字段时由恢复后的操作者补齐。
            if (session.lastBodyPose != null) entry.put("body_pose", session.lastBodyPose.toNbt());
            if (session.soulBodyColor != null) entry.putInt("soul_body_color", session.soulBodyColor);
            NbtList modifiers = new NbtList();
            for (Identifier modifier : session.suspendedModifiers) modifiers.add(NbtString.of(modifier.toString()));
            entry.put("modifiers", modifiers);
            sessions.add(entry);
        }
        state.put("sessions", sessions);
        NbtList cooldowns = new NbtList();
        round.cooldowns.forEach((id, deadline) -> {
            if (deadline <= world.getTime()) return;
            NbtCompound entry = new NbtCompound();
            entry.putUuid("id", id);
            entry.putLong("remaining", deadline - world.getTime());
            cooldowns.add(entry);
        });
        state.put("cooldowns", cooldowns);
        return state;
    }

    @Override
    public void onRewindStarted(ServerWorld world, Set<UUID> protectedIds) {
        MediumManager.Round round = MediumManager.round(world);
        if (round == null) return;
        protectedPlayers.put(world, Set.copyOf(protectedIds));
        original.put(world, List.copyOf(round.sessions.values()));
        for (MediumSession session : List.copyOf(round.sessions.values())) {
            if (session.phase == MediumPhase.INVITED) {
                MediumManager.finish(world, round, session, MediumManager.End.INVALID,
                        MediumManager.player(world, session.medium), MediumManager.player(world, session.soul));
            } else if (session.phase == MediumPhase.TRANSITION && protectedIds.contains(session.medium)) {
                session.deadline = Math.max(0, session.deadline - world.getTime());
            }
        }
    }

    @Override
    public void restoreWorldState(ServerWorld world, NbtCompound data, RegistryWrapper.WrapperLookup lookup, boolean finalFrame) {
        MediumManager.Round round = MediumManager.round(world);
        if (round == null) return;
        Set<UUID> protectedIds = protectedPlayers.getOrDefault(world, Set.of());
        round.sessions.entrySet().removeIf(entry -> !protectedIds.contains(entry.getKey()));
        round.cooldowns.keySet().removeIf(id -> !protectedIds.contains(id));
        if (data == null) return;
        for (var value : data.getList("sessions", NbtList.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) value;
            UUID medium = entry.getUuid("medium");
            UUID soul = entry.getUuid("soul");
            if (protectedIds.contains(medium) || protectedIds.contains(soul)) continue;
            if (MediumManager.player(world, medium) == null || MediumManager.player(world, soul) == null) continue;
            MediumSession session = new MediumSession(entry.getUuid("id"), medium, soul,
                    MediumPhase.valueOf(entry.getString("phase")), world.getTime() + entry.getLong("remaining"));
            session.originalSoul = entry.getCompound("original_soul").copy();
            if (entry.contains("body_pose")) session.lastBodyPose = MediumBodyPose.fromNbt(entry.getCompound("body_pose"));
            if (entry.contains("soul_body_color")) session.soulBodyColor = entry.getInt("soul_body_color");
            for (var modifier : entry.getList("modifiers", NbtList.STRING_TYPE)) {
                Identifier id = Identifier.tryParse(modifier.asString());
                if (id != null) session.suspendedModifiers.add(id);
            }
            round.sessions.put(medium, session);
        }
        for (var value : data.getList("cooldowns", NbtList.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) value;
            UUID id = entry.getUuid("id");
            if (!protectedIds.contains(id) && !round.rejoinCooldown.contains(id)) {
                round.cooldowns.put(id, world.getTime() + entry.getLong("remaining"));
            }
        }
    }

    @Override
    public void onRewindFinished(ServerWorld world) {
        MediumManager.Round round = MediumManager.round(world);
        List<MediumSession> previous = original.remove(world);
        Set<UUID> protectedIds = protectedPlayers.remove(world);
        if (round == null || previous == null) return;
        for (MediumSession session : previous) {
            if (!session.phase.attached()) continue;
            MediumManager.clearCommunication(session);
            var oldSoul = MediumManager.player(world, session.soul);
            if (oldSoul != null && !org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent.KEY.get(oldSoul).isInTimeRift()) {
                PlayerLifeStateApi.setForensicallyDead(oldSoul, false);
            }
            MediumManager.broadcast(world, session, MediumPhase.IDLE);
            var oldWatcher = MediumManager.player(world, session.phase == MediumPhase.TRANSITION ? session.soul : session.medium);
            if (oldWatcher != null && !org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent.KEY.get(oldWatcher).isInTimeRift()) {
                oldWatcher.setCameraEntity(oldWatcher);
            }
        }
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(world);
        boolean dirty = false;
        for (MediumSession session : round.sessions.values()) {
            var medium = MediumManager.player(world, session.medium);
            var soul = MediumManager.player(world, session.soul);
            if (medium == null || soul == null) continue;
            if (protectedIds != null && protectedIds.contains(session.medium) && session.phase == MediumPhase.TRANSITION) {
                session.deadline += world.getTime();
            }
            dirty |= modifiers.clearModifiers(session.soul);
            MediumManager.updateCommunication(session);
            TrainVoicePlugin.resetPlayer(session.soul);
            PlayerLifeStateApi.setForensicallyDead(soul, true);
            // 玩家通用快照先恢复位置，这里补回属于同一历史会话的头部、身体和动作姿态。
            var controller = session.phase == MediumPhase.TRANSITION ? medium : soul;
            boolean protectedPair = protectedIds != null && protectedIds.contains(session.medium);
            if (!protectedPair && session.lastBodyPose != null) session.lastBodyPose.apply(controller);
            if (protectedPair && session.soulBodyColor != null) {
                // 受保护配对沿用当前身体方向及召唤前保存色，覆盖全局尸体快照的历史恢复。
                MediumBodyColorHandler.restoreColor(world, session.soul, session.soulBodyColor, false);
            }
            if (session.phase == MediumPhase.TRANSITION) MediumManager.lock(soul, medium);
            else MediumManager.lock(medium, soul);
            MediumManager.broadcast(world, session, session.phase);
            MediumManager.broadcastPose(world, session, controller.getUuid(), controller.getUuid(), session.lastBodyPose);
        }
        if (dirty) modifiers.sync();
        MediumBodyColorHandler.syncAfterRewind(world);
        for (var player : world.getPlayers()) MediumManager.syncPrivate(world, round, player);
    }

    @Override public void onRewindReset(ServerWorld world) {
        original.remove(world);
        protectedPlayers.remove(world);
        MediumManager.clear(world);
    }
}
