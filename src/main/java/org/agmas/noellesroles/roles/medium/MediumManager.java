package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.api.PlayerLifeStateApi;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerLifeStateComponent;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.GameMode;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.packet.role.medium.*;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import java.util.*;

/** 灵媒回合内状态。玩家与会话只以 UUID 索引，掉线也能用同一收尾入口。 */
public final class MediumManager {
    private static final Map<ServerWorld, Round> ROUNDS = Collections.synchronizedMap(new WeakHashMap<>());
    // 语音线程只读这一份并发集合，避免跨线程读取世界和会话对象。
    private static final Set<UUID> ISOLATED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private MediumManager() {}

    static final class Round {
        final Map<UUID, String> roster = new LinkedHashMap<>();
        final Map<UUID, UUID> choices = new HashMap<>();
        final Map<UUID, Long> cooldowns = new HashMap<>();
        final Map<UUID, MediumSession> sessions = new LinkedHashMap<>();
        final Set<UUID> rejoinCooldown = new HashSet<>();
        final Set<UUID> deadVoice = new HashSet<>();
        final Set<UUID> rosterSent = new HashSet<>();
        boolean started;

        MediumSession find(UUID id) {
            for (MediumSession session : sessions.values()) {
                if (session.medium.equals(id) || session.soul.equals(id)) return session;
            }
            return null;
        }
    }

    enum End {
        IGNORED, PENDING_OFFLINE, TRANSITION_OFFLINE, SOUL_OFFLINE, SOUL_DEATH,
        RELEASE, MEDIUM_OFFLINE, MEDIUM_DEATH, INVALID, ROUND_END
    }

    public static void init() {
        GameEvents.ON_BEGIN_INITIALIZE.register((world, game) -> clear(world));
        GameEvents.ON_FINISH_INITIALIZE.register((world, game) -> {
            if (!(world instanceof ServerWorld serverWorld)) return;
            Round round = new Round();
            game.getRoles().keySet().forEach(id -> round.roster.put(id, resolveName(serverWorld, id)));
            ROUNDS.put(serverWorld, round);
        });
        GameEvents.BEFORE_ROUND_END_SNAPSHOT.register(MediumManager::clear);
        GameEvents.BEFORE_GAME_STOP.register(MediumManager::clear);
        GameEvents.ON_FINISH_FINALIZE.register((world, game) -> {
            if (world instanceof ServerWorld serverWorld) clear(serverWorld);
        });
        ServerTickEvents.END_WORLD_TICK.register(MediumManager::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> join(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> disconnect(handler.getPlayer()));
        MediumRules.init();
        MediumRewind.init();
    }

    static Round round(ServerWorld world) { return ROUNDS.get(world); }
    static MediumSession session(ServerWorld world, UUID player) {
        Round round = round(world);
        return round == null ? null : round.find(player);
    }

    public static boolean blocksCommunication(UUID id) { return ISOLATED.contains(id); }

    static void updateCommunication(MediumSession session) {
        if (session.phase.attached()) ISOLATED.add(session.soul);
        if (session.phase == MediumPhase.POSSESSED) ISOLATED.add(session.medium);
    }

    static void clearCommunication(MediumSession session) {
        ISOLATED.remove(session.soul);
        ISOLATED.remove(session.medium);
    }

    static boolean active(ServerWorld world) {
        return GameWorldComponent.KEY.get(world).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE;
    }

    static ServerPlayerEntity player(ServerWorld world, UUID id) {
        var player = world.getServer().getPlayerManager().getPlayer(id);
        return player != null && player.getServerWorld() == world ? player : null;
    }

    private static String resolveName(ServerWorld world, UUID id) {
        var player = player(world, id);
        if (player != null) return player.getGameProfile().getName();
        return world.getServer().getUserCache().getByUuid(id).map(profile -> profile.getName()).orElse(id.toString());
    }

    static boolean isMedium(ServerPlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).getAssignedRole(player.getUuid()) == NoellesRoleRegistry.MEDIUM;
    }

    private static boolean isOperator(ServerPlayerEntity player) {
        return isMedium(player) && GameFunctions.isPlayerAliveAndSurvival(player)
                && !player.isSpectator() && !player.isCreative() && !inRift(player);
    }

    private static boolean inRift(ServerPlayerEntity player) {
        return TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();
    }

    private static boolean canSummon(ServerPlayerEntity player) {
        return player != null && player.isSpectator() && GameFunctions.isPlayerSpectatingOrCreative(player)
                && PlayerLifeStateComponent.KEY.get(player).isRoundDead() && !inRift(player);
    }

    public static void handle(ServerPlayerEntity sender, MediumActionC2S packet) {
        ServerWorld world = sender.getServerWorld();
        Round round = round(world);
        if (round == null || !round.started || !active(world) || TimekeeperSnapshotApi.isRewinding(world)) return;
        UUID senderId = sender.getUuid();
        MediumSession session = round.find(senderId);
        if (packet.selection() != null) {
            if (!isOperator(sender) || !round.roster.containsKey(packet.selection())) return;
            if (packet.selection().equals(round.choices.put(senderId, packet.selection()))) return;
            syncPrivate(world, round, sender);
            return;
        }
        if (session != null) {
            if (!session.id.equals(packet.session())) return;
            if (session.soul.equals(senderId) && session.phase == MediumPhase.INVITED) {
                if (world.getTime() < session.deadline && canSummon(sender)) accept(world, round, session, sender);
            } else if (session.medium.equals(senderId) && session.phase == MediumPhase.POSSESSED) {
                if (isMedium(sender) && GameFunctions.isPlayerAliveAndSurvival(sender) && !inRift(sender)) {
                    finish(world, round, session, End.RELEASE, sender, player(world, session.soul));
                }
            }
            return;
        }
        if (packet.session() != null || !isOperator(sender) || round.cooldowns.getOrDefault(senderId, 0L) > world.getTime()) return;
        UUID selected = round.choices.get(senderId);
        if (selected == null || senderId.equals(selected)) return;
        String name = round.roster.get(selected);
        if (name == null) return;
        ServerPlayerEntity target = player(world, selected);
        if (target == null) {
            message(sender, "offline", name);
            return;
        }
        if (round.find(selected) != null) {
            message(sender, "busy", name);
            return;
        }
        if (!canSummon(target)) {
            if (GameFunctions.isPlayerAliveAndSurvival(target) || inRift(target)) {
                cooldown(world, round, senderId, MediumConstants.ALIVE_TARGET_TICKS);
                message(sender, "alive_target");
                sender.playSoundToPlayer(SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.PLAYERS, 1f, 1f);
                MediumReplay.record(world, MediumReplay.Event.ALIVE, sender, selected, selected);
                syncPrivate(world, round, sender);
            } else {
                message(sender, "not_dead", name);
            }
            return;
        }
        session = new MediumSession(UUID.randomUUID(), senderId, selected, MediumPhase.INVITED,
                world.getTime() + MediumConstants.INVITE_TICKS);
        round.sessions.put(senderId, session);
        message(sender, "sent", name);
        sender.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1f, 1f);
        MediumReplay.record(world, MediumReplay.Event.SENT, sender, selected);
        syncPair(world, round, session);
    }

    private static void accept(ServerWorld world, Round round, MediumSession session, ServerPlayerEntity soul) {
        ServerPlayerEntity medium = player(world, session.medium);
        if (medium == null || !isOperator(medium)) return;
        soul.closeHandledScreen();
        // 必须在 TRANSITION 的平民有效身份生效前读取真实分配职业，并冻结原尸体显示色。
        session.soulBodyColor = MediumBodyColorHandler.captureBeforeSummon(soul);
        // 记录死者自己的存档，先解除会产生死亡联动的绑定，再授予特殊存活。
        session.originalSoul = MediumBody.capture(soul);
        // 死者自有的镇静和安抚只保留在原身快照里，不在过渡期观察镜像上继续运行。
        MediumBody.clearBodyEffects(soul);
        MediumRules.detachOriginalAbilities(world, session);
        session.phase = MediumPhase.TRANSITION;
        session.deadline = world.getTime() + MediumConstants.TRANSITION_TICKS;
        updateCommunication(session);
        PlayerLifeStateApi.setForensicallyDead(soul, true);
        TrainVoicePlugin.resetPlayer(session.soul);
        round.deadVoice.remove(session.soul);
        lock(soul, medium);
        mirrorMood(world, session, medium, soul, true);
        MediumReplay.record(world, MediumReplay.Event.ACCEPTED, soul, session.medium);
        broadcast(world, session, session.phase);
        broadcastPose(world, session, session.medium, session.soul, session.lastBodyPose);
        syncPair(world, round, session);
    }

    private static void takeOver(ServerWorld world, Round round, MediumSession session,
                                 ServerPlayerEntity medium, ServerPlayerEntity soul) {
        medium.closeHandledScreen();
        soul.closeHandledScreen();
        // 在任何相机和模式变化之前捕获，保留头部与身体各自的朝向及潜行等姿态。
        MediumBodyPose pose = MediumBodyPose.capture(medium);
        session.lastBodyPose = pose;
        // 旧控制者先交出效果，镜像侧不保留镇静或安抚副本。
        NbtCompound body = MediumBody.take(medium);
        session.phase = MediumPhase.POSSESSED;
        session.deadline = 0;
        updateCommunication(session);
        PlayerLifeStateApi.clearAliveOverride(soul);
        soul.setCameraEntity(soul);
        soul.changeGameMode(GameMode.ADVENTURE);
        pose.moveTo(soul);
        MediumBody.apply(soul, body);
        // 观察方不推进中毒。毒和体力只在真实控制者一边运行。
        MediumRules.clearMirrorPoison(medium);
        lock(medium, soul);
        mirrorMood(world, session, soul, medium, true);
        MediumReplay.record(world, MediumReplay.Event.POSSESSED, soul, session.medium);
        broadcast(world, session, session.phase);
        broadcastPose(world, session, session.medium, session.soul, pose);
        syncPair(world, round, session);
    }

    static void lock(ServerPlayerEntity watcher, ServerPlayerEntity controller) {
        if (!watcher.isSpectator() || !PlayerLifeStateApi.hasAliveOverride(watcher)) {
            PlayerLifeStateApi.changeGameModeAsGameplayAlive(watcher, GameMode.SPECTATOR);
        }
        // 原版 setCameraEntity 的传送使用观察者自身 yaw/pitch，因此必须先镜像当前方向。
        MediumBodyPose pose = MediumBodyPose.capture(controller);
        pose.applyLook(watcher);
        MediumSession session = session(controller.getServerWorld(), controller.getUuid());
        if (session != null) session.lastBodyPose = pose;
        if (watcher.getCameraEntity() != controller) watcher.setCameraEntity(controller);
    }

    private static void mirrorMood(ServerWorld world, MediumSession session, ServerPlayerEntity source,
                                   ServerPlayerEntity target, boolean force) {
        NbtCompound state = MediumBody.capture(source, PlayerMoodComponent.KEY);
        // 任务列表和进度都复制，镜像端永远不会重新派发或确认任务。
        if (!force && state.equals(session.lastMood)) return;
        if (!force && world.getTime() - session.lastMoodSync < MediumConstants.MOOD_SYNC_INTERVAL
                && MediumRules.sameMoodTasks(state, session.lastMood)) return;
        MediumBody.restore(target, PlayerMoodComponent.KEY, state);
        session.lastMood = state;
        session.lastMoodSync = world.getTime();
    }

    static void finish(ServerWorld world, Round round, MediumSession session, End reason,
                       ServerPlayerEntity medium, ServerPlayerEntity soul) {
        // 先移除会话，回调、重入或迟到的网络包只能收尾一次。
        if (round.sessions.remove(session.medium) != session) return;
        clearCommunication(session);
        boolean possessed = session.phase == MediumPhase.POSSESSED;
        // Wathe 在 afterMarkedDead 前已切换旁观，致死时使用 beforeAttempt 保存的完整身体姿态。
        MediumBodyPose returnPose = reason == End.SOUL_DEATH || soul == null
                ? session.lastBodyPose : MediumBodyPose.capture(soul);
        if (possessed && soul != null && medium != null) {
            soul.closeHandledScreen();
            medium.closeHandledScreen();
            // 解除时归还附身期间的最新状态，包含在附身期间获得或消耗的效果时间。
            NbtCompound body = MediumBody.take(soul);
            MediumBody.apply(medium, body);
        }
        if (possessed && medium != null) {
            if (returnPose != null) returnPose.moveTo(medium);
            medium.setCameraEntity(medium);
            PlayerLifeStateApi.clearAliveOverride(medium);
            if (reason != End.MEDIUM_DEATH) medium.changeGameMode(GameMode.ADVENTURE);
            // 模式切换可能重置潜行/冲刺，恢复 Adventure 后再应用一次身体姿态。
            if (returnPose != null) returnPose.apply(medium);
        }
        if (session.phase.attached()) {
            MediumRules.restoreOriginalModifiers(world, session);
            if (soul != null) {
                soul.setCameraEntity(soul);
                PlayerLifeStateApi.clearAliveOverride(soul);
                soul.changeGameMode(GameMode.SPECTATOR);
                PlayerLifeStateApi.setForensicallyDead(soul, true);
                if (session.originalSoul != null) MediumBody.apply(soul, session.originalSoul);
                if (reason != End.ROUND_END) {
                    TrainVoicePlugin.addPlayer(session.soul);
                    round.deadVoice.add(session.soul);
                }
            }
            broadcast(world, session, MediumPhase.IDLE);
            if (possessed && medium != null && returnPose != null) {
                broadcastPose(world, session, session.soul, session.medium, returnPose);
            }
        }
        int ticks = switch (reason) {
            case IGNORED, PENDING_OFFLINE, INVALID -> MediumConstants.IGNORED_TICKS;
            case TRANSITION_OFFLINE -> MediumConstants.TRANSITION_DISCONNECT_TICKS;
            case SOUL_OFFLINE -> MediumConstants.POSSESSION_DISCONNECT_TICKS;
            case SOUL_DEATH -> MediumConstants.SOUL_DEATH_TICKS;
            case RELEASE -> MediumConstants.RELEASE_TICKS;
            default -> 0;
        };
        if (ticks > 0) cooldown(world, round, session.medium, ticks);
        String soulName = round.roster.get(session.soul);
        String mediumName = round.roster.get(session.medium);
        switch (reason) {
            case IGNORED -> {
                message(medium, "ignored", soulName);
                MediumReplay.record(world, MediumReplay.Event.IGNORED, soul, session.medium);
            }
            case PENDING_OFFLINE, INVALID -> message(medium, "unavailable", soulName);
            case TRANSITION_OFFLINE -> {
                message(medium, "transition_offline");
                MediumReplay.record(world, MediumReplay.Event.TRANSITION_OFFLINE, medium);
            }
            case SOUL_OFFLINE, SOUL_DEATH -> {
                message(medium, reason == End.SOUL_DEATH ? "soul_death" : "soul_offline", soulName);
                MediumReplay.record(world, MediumReplay.Event.PASSIVE, medium);
            }
            case RELEASE -> {
                message(medium, "released", soulName);
                MediumReplay.record(world, MediumReplay.Event.ACTIVE, medium);
            }
            case MEDIUM_OFFLINE -> round.rejoinCooldown.add(session.medium);
            default -> { }
        }
        syncPrivate(world, round, medium);
        syncPrivate(world, round, soul);
    }

    private static void cooldown(ServerWorld world, Round round, UUID id, int ticks) {
        round.cooldowns.put(id, world.getTime() + ticks);
    }

    static void clear(ServerWorld world) {
        Round round = round(world);
        if (round == null) return;
        for (MediumSession session : List.copyOf(round.sessions.values())) {
            finish(world, round, session, End.ROUND_END, player(world, session.medium), player(world, session.soul));
        }
        ROUNDS.remove(world);
    }

    private static void tick(ServerWorld world) {
        Round round = round(world);
        if (round == null || !active(world) || TimekeeperSnapshotApi.isRewinding(world)) return;
        if (!round.started) {
            round.started = true;
        }
        for (ServerPlayerEntity player : world.getPlayers(MediumManager::isMedium)) {
            if (round.rosterSent.add(player.getUuid())) {
                cooldown(world, round, player.getUuid(), MediumConstants.START_TICKS);
                sendRoster(round, player);
                syncPrivate(world, round, player);
            }
        }
        // 其他职业复活后清除旧死亡证明，避免稍后由管理员切旁观被误认成死者。
        for (ServerPlayerEntity online : world.getPlayers()) {
            if (!online.isSpectator() && !online.isCreative() && !inRift(online)
                    && dev.doctor4t.wathe.api.PlayerParticipationApi.countsForVictory(online)) {
                PlayerLifeStateComponent.KEY.get(online).setRoundDead(false);
            }
        }
        for (MediumSession session : List.copyOf(round.sessions.values())) {
            ServerPlayerEntity medium = player(world, session.medium);
            ServerPlayerEntity soul = player(world, session.soul);
            if (medium == null) {
                finish(world, round, session, End.MEDIUM_OFFLINE, null, soul);
                continue;
            }
            if (soul == null) {
                finish(world, round, session, offlineReason(session), medium, null);
                continue;
            }
            if (!isMedium(medium) || inRift(medium) || !GameFunctions.isPlayerAliveAndSurvival(medium)) {
                finish(world, round, session, End.MEDIUM_DEATH, medium, soul);
                continue;
            }
            if (session.phase == MediumPhase.INVITED) {
                if (!canSummon(soul)) finish(world, round, session, End.INVALID, medium, soul);
                else if (world.getTime() >= session.deadline) finish(world, round, session, End.IGNORED, medium, soul);
            } else if (session.phase == MediumPhase.TRANSITION) {
                if (!isOperator(medium)) finish(world, round, session, End.INVALID, medium, soul);
                else if (world.getTime() >= session.deadline) takeOver(world, round, session, medium, soul);
                else {
                    lock(soul, medium);
                    mirrorMood(world, session, medium, soul, false);
                }
            } else {
                if (!GameFunctions.isPlayerAliveAndSurvival(soul) || inRift(soul)) {
                    finish(world, round, session, End.SOUL_DEATH, medium, soul);
                } else {
                    lock(medium, soul);
                    mirrorMood(world, session, soul, medium, false);
                }
            }
        }
        if (world.getTime() % MediumConstants.VOICE_RETRY_INTERVAL == 0) {
            round.deadVoice.removeIf(id -> updateDeadVoice(world, id));
        }
    }

    private static boolean updateDeadVoice(ServerWorld world, UUID id) {
        ServerPlayerEntity player = player(world, id);
        if (player == null) return false;
        if (!canSummon(player) || blocksCommunication(id)) return true;
        if (TrainVoicePlugin.SERVER_API == null || TrainVoicePlugin.SERVER_API.getConnectionOf(id) == null) return false;
        TrainVoicePlugin.addPlayer(id);
        return true;
    }

    private static End offlineReason(MediumSession session) {
        return switch (session.phase) {
            case INVITED -> End.PENDING_OFFLINE;
            case TRANSITION -> End.TRANSITION_OFFLINE;
            default -> End.SOUL_OFFLINE;
        };
    }

    private static void disconnect(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Round round = round(world);
        if (round == null) return;
        UUID id = player.getUuid();
        MediumSession session = round.find(id);
        if (session != null) {
            if (session.medium.equals(id)) finish(world, round, session, End.MEDIUM_OFFLINE, player, player(world, session.soul));
            else finish(world, round, session, offlineReason(session), player(world, session.medium), player);
        }
    }

    private static void join(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Round round = round(world);
        if (round == null) return;
        UUID id = player.getUuid();
        if (round.rejoinCooldown.remove(id)) cooldown(world, round, id, MediumConstants.MEDIUM_REJOIN_TICKS);
        if (round.deadVoice.contains(id)) updateDeadVoice(world, id);
        for (MediumSession session : round.sessions.values()) {
            if (session.phase.attached()) {
                send(player, new MediumAppearanceS2C(session.id, session.medium, session.soul, session.phase));
                UUID controller = session.phase == MediumPhase.TRANSITION ? session.medium : session.soul;
                ServerPlayerEntity body = player(world, controller);
                if (body != null) send(player, new MediumPoseS2C(session.id, controller, controller, MediumBodyPose.capture(body)));
            }
        }
        if (isMedium(player)) sendRoster(round, player);
        syncPrivate(world, round, player);
    }

    static void syncPair(ServerWorld world, Round round, MediumSession session) {
        syncPrivate(world, round, player(world, session.medium));
        syncPrivate(world, round, player(world, session.soul));
    }

    static void syncPrivate(ServerWorld world, Round round, ServerPlayerEntity player) {
        if (player == null) return;
        UUID id = player.getUuid();
        MediumSession session = round.find(id);
        UUID selected = round.choices.get(id);
        if (id.equals(selected)) selected = null;
        String other = session == null ? "" : round.roster.getOrDefault(session.medium.equals(id) ? session.soul : session.medium, "");
        long expires = session == null ? round.cooldowns.getOrDefault(id, 0L) : session.deadline;
        send(player, new MediumStateS2C(session == null ? MediumPhase.IDLE : session.phase,
                session == null ? null : session.id, session == null ? isMedium(player) : session.medium.equals(id), selected,
                selected == null ? "" : round.roster.getOrDefault(selected, ""), other,
                (int) Math.max(0, expires - world.getTime())));
    }

    private static void sendRoster(Round round, ServerPlayerEntity player) {
        send(player, new MediumRosterS2C(round.roster.entrySet().stream().limit(MediumConstants.MAX_ROSTER_SIZE)
                .map(entry -> new MediumRosterS2C.Entry(entry.getKey(), entry.getValue())).toList()));
    }

    static void broadcast(ServerWorld world, MediumSession session, MediumPhase phase) {
        var packet = new MediumAppearanceS2C(session.id, session.medium, session.soul, phase);
        for (ServerPlayerEntity viewer : world.getPlayers()) send(viewer, packet);
    }

    /** 阶段包先发送，姿态包随后关联同一会话；日常锁视角只在本地镜像方向。 */
    static void broadcastPose(ServerWorld world, MediumSession session, UUID source, UUID target, MediumBodyPose pose) {
        if (pose == null) return;
        var packet = new MediumPoseS2C(session.id, source, target, pose);
        for (ServerPlayerEntity viewer : world.getPlayers()) send(viewer, packet);
    }

    private static void send(ServerPlayerEntity player, net.minecraft.network.packet.CustomPayload packet) {
        if (ServerPlayNetworking.canSend(player, packet.getId())) ServerPlayNetworking.send(player, packet);
    }

    private static void message(ServerPlayerEntity player, String key, Object... args) {
        if (player != null) player.sendMessage(Text.translatable("message.noellesroles.medium." + key, args)
                .withColor(MediumConstants.ROLE_COLOR), true);
    }
}
