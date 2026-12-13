package org.agmas.noellesroles.roles.magician;

import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import com.mojang.authlib.GameProfile;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.api.body.PlayerBodyInfoApi;
import dev.doctor4t.wathe.api.body.PlayerBodyInfoSnapshot;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheEntities;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.NoellesRolesEntities;
import org.agmas.noellesroles.entities.MagicianPlaybackEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 魔术师播放阶段的统一服务端管理器。
 *
 * <p>这条链统一负责：</p>
 * <p>1. 生成 / 驱动可见皮套；</p>
 * <p>2. 维护一个只存在于服务端的代理玩家，去执行回放交互；</p>
 * <p>3. 统一处理自然结束、主动结束、被玩法武器强制结束；</p>
 * <p>4. 在强制结束时按普通玩家尸体逻辑生成尸体，并覆写职业显示为魔术师。</p>
 */
public final class MagicianPlaybackManager {

    private static final Map<UUID, ActivePlayback> ACTIVE_PLAYBACKS = new ConcurrentHashMap<>();
    private static final Map<Integer, UUID> PLAYBACK_ENTITY_TO_OWNER = new ConcurrentHashMap<>();
    private static final Map<UUID, RecordingData> READY_RECORDINGS = new ConcurrentHashMap<>();
    private static boolean initialized = false;

    private MagicianPlaybackManager() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        ServerTickEvents.END_SERVER_TICK.register(MagicianPlaybackManager::tickServer);
    }

    public static void startPlayback(@NotNull ServerPlayerEntity player) {
        MagicianPlayerComponent component = MagicianPlayerComponent.KEY.get(player);
        RecordingData recordingData = RecordingData.fromComponent(component);
        if (recordingData == null) {
            recordingData = READY_RECORDINGS.get(player.getUuid());
        }
        if ((!component.isReadyPlayback() && recordingData == null) || recordingData == null) {
            return;
        }

        stopPlaybackSilently(player);

        ActivePlayback playback = ActivePlayback.create(player, component, recordingData);
        if (playback == null) {
            return;
        }

        component.beginPlaybackLock(recordingData.durationTicks());
        ACTIVE_PLAYBACKS.put(player.getUuid(), playback);
        if (!playback.spawnVisibleEntity()) {
            /*
             * 极端情况下世界可能拒绝生成实体。
             *
             * 之前 create() 会先把实体塞进世界，再继续准备代理玩家和动作表；
             * 如果后续步骤失败，就会出现“实体闪一下、没有播放事件、随后被清理”的半初始化状态。
             * 现在只有在完整上下文创建成功后才真正 spawn；若 spawn 仍失败，就立刻回滚阶段。
             */
            ACTIVE_PLAYBACKS.remove(player.getUuid());
            playback.cleanup();
            component.finishPlaybackStage();
            return;
        }
        READY_RECORDINGS.remove(player.getUuid());
        PLAYBACK_ENTITY_TO_OWNER.put(playback.visibleEntity.getId(), player.getUuid());

        NbtCompound extra = new NbtCompound();
        extra.putUuid("disguise_player", playback.disguiseUuid);
        extra.putString("disguise_name", playback.disguiseName);
        GameRecordManager.recordGlobalEvent(
                player.getServerWorld(),
                NoellesEventIds.MAGICIAN_PLAYBACK_STARTED_EVENT,
                player,
                extra
        );
    }

    /**
     * 录制完成后，把本轮播放所需数据放进服务端稳定缓存。
     *
     * <p>组件里的轨迹帧、动作和背包快照都是 transient 字段，
     * 理论上只存在服务端内存里；但 CCA 同步、玩家数据读写或其他 reset 链路
     * 一旦把这些字段清掉，客户端 HUD 仍可能停在“按 G 播放”，服务端却因为
     * recordedFrames 为空直接 return，表现就是按键完全没反应。
     *
     * <p>因此录制结束时额外保存一份只在服务端使用的缓存。缓存不写入存档，
     * 新录制、重置、播放成功结束时都会清理，不会跨局污染。</p>
     */
    public static void cacheFinishedRecording(@NotNull ServerPlayerEntity player, @NotNull MagicianPlayerComponent component) {
        RecordingData recordingData = RecordingData.fromComponent(component);
        if (recordingData == null) {
            return;
        }
        READY_RECORDINGS.put(player.getUuid(), recordingData);
    }

    public static boolean hasCachedRecording(@NotNull PlayerEntity player) {
        return READY_RECORDINGS.containsKey(player.getUuid());
    }

    public static void clearCachedRecording(@NotNull PlayerEntity player) {
        READY_RECORDINGS.remove(player.getUuid());
    }

    public static void stopPlaybackEarly(@NotNull ServerPlayerEntity player) {
        stopPlayback(player, StopReason.MANUAL, null);
    }

    public static void stopPlaybackSilently(@NotNull net.minecraft.entity.player.PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            stopPlayback(serverPlayer, StopReason.SILENT, null);
        }
    }

    public static void stopPlaybackByWeaponHit(
            @NotNull MagicianPlaybackEntity playbackEntity,
            @Nullable ServerPlayerEntity attacker,
            @NotNull String weaponName,
            @NotNull Identifier deathReason
    ) {
        UUID ownerUuid = playbackEntity.getMagicianOwnerUuid();
        if (ownerUuid == null || playbackEntity.getServer() == null) {
            return;
        }
        ServerPlayerEntity magician = playbackEntity.getServer().getPlayerManager().getPlayer(ownerUuid);
        if (magician == null) {
            return;
        }

        boolean activePlayback = ACTIVE_PLAYBACKS.containsKey(ownerUuid);
        if (activePlayback
                && attacker != null
                && !attacker.getUuid().equals(ownerUuid)
                && MagicianConstants.PLAYBACK_FORCED_END_REWARD_COINS > 0) {
            /*
             * 皮套被其他玩家打碎，本质上说明魔术师成功骗出了对方一次武器/攻击判断。
             * 这里给魔术师一笔小额补偿；自己打碎自己的皮套不奖励，避免自刷金币。
             */
            PlayerShopComponent.KEY.get(magician).addToBalance(MagicianConstants.PLAYBACK_FORCED_END_REWARD_COINS);
        }

        String attackerName = attacker == null ? "未知玩家" : attacker.getGameProfile().getName();
        stopPlayback(
                magician,
                StopReason.FORCED,
                new MagicianPlaybackHitInfo(
                        attacker == null ? null : attacker.getUuid(),
                        attackerName,
                        weaponName,
                        deathReason
                )
        );
    }

    public static int getPlaybackTicksRemaining(@NotNull net.minecraft.entity.player.PlayerEntity player) {
        ActivePlayback playback = ACTIVE_PLAYBACKS.get(player.getUuid());
        return playback == null ? 0 : playback.remainingTicks;
    }

    public static int getPlaybackPerformedTicks(@NotNull net.minecraft.entity.player.PlayerEntity player) {
        ActivePlayback playback = ACTIVE_PLAYBACKS.get(player.getUuid());
        return playback == null ? 0 : playback.performedTicks;
    }

    /**
     * 从魔术师玩家组件兜底推进某个拥有者的播放。
     *
     * <p>正常播放由 {@link ServerTickEvents#END_SERVER_TICK} 统一驱动。
     * 但你这次测试出现了“实体生成后定在原地、不自然结束”的现象，
     * 所以这里额外提供一个由组件 tick 调用的单人入口。
     * {@link ActivePlayback#tickAndShouldFinish()} 内部会按世界时间去重，
     * 因此同一 tick 被两个入口同时调用也不会导致播放加速。</p>
     */
    public static void tickPlaybackForOwner(@NotNull ServerPlayerEntity magician) {
        ActivePlayback playback = ACTIVE_PLAYBACKS.get(magician.getUuid());
        if (playback == null) {
            MagicianPlayerComponent component = MagicianPlayerComponent.KEY.get(magician);
            if (component.isPlaying()) {
                component.finishPlaybackStage();
            }
            cleanupOrphanPlaybackEntities(magician.getServerWorld());
            return;
        }

        if (playback.tickAndShouldFinish()) {
            stopPlayback(magician, StopReason.NATURAL, null);
        }
    }

    public static boolean isPlaybackOwner(@NotNull UUID magicianUuid) {
        return ACTIVE_PLAYBACKS.containsKey(magicianUuid);
    }

    public static boolean isPlaybackEntity(@Nullable net.minecraft.entity.Entity entity) {
        return entity instanceof MagicianPlaybackEntity;
    }

    public static @Nullable MagicianPlaybackEntity findPlaybackEntity(@Nullable net.minecraft.entity.Entity entity) {
        return entity instanceof MagicianPlaybackEntity magicianPlaybackEntity ? magicianPlaybackEntity : null;
    }

    public static @Nullable UUID findPlaybackOwner(@Nullable net.minecraft.entity.Entity entity) {
        if (entity instanceof MagicianPlaybackEntity playbackEntity) {
            return playbackEntity.getMagicianOwnerUuid();
        }
        return entity == null ? null : PLAYBACK_ENTITY_TO_OWNER.get(entity.getId());
    }

    private static void tickServer(MinecraftServer server) {
        List<UUID> finishedOwners = new ArrayList<>();
        for (Map.Entry<UUID, ActivePlayback> entry : ACTIVE_PLAYBACKS.entrySet()) {
            if (entry.getValue().tickAndShouldFinish()) {
                finishedOwners.add(entry.getKey());
            }
        }

        for (UUID ownerUuid : finishedOwners) {
            ServerPlayerEntity magician = server.getPlayerManager().getPlayer(ownerUuid);
            if (magician != null) {
                stopPlayback(magician, StopReason.NATURAL, null);
            } else {
                ActivePlayback playback = ACTIVE_PLAYBACKS.remove(ownerUuid);
                if (playback != null) {
                    PLAYBACK_ENTITY_TO_OWNER.remove(playback.visibleEntity.getId());
                    playback.cleanup();
                }
            }
        }

        /*
         * 兜底清理没有 manager 接管的“孤儿皮套”。
         *
         * 旧实现里如果播放阶段没被正常推进或清理，实体会留在世界里；
         * 因为它又拦截了原版伤害，结果就会出现 /kill 显示命中但实体仍在的幽灵皮套。
         * 这里每 tick 扫一次，修复版加载后会自动清掉旧残留。
         */
        for (ServerWorld world : server.getWorlds()) {
            cleanupOrphanPlaybackEntities(world);
        }
    }

    /**
     * 清理已经不属于任何有效播放流程的皮套实体。
     */
    public static void cleanupOrphanPlaybackEntities(@NotNull ServerWorld world) {
        for (MagicianPlaybackEntity entity : world.getEntitiesByType(
                NoellesRolesEntities.MAGICIAN_PLAYBACK_ENTITY_TYPE,
                ignored -> true
        )) {
            UUID ownerUuid = entity.getMagicianOwnerUuid();
            ActivePlayback activePlayback = ownerUuid == null ? null : ACTIVE_PLAYBACKS.get(ownerUuid);
            if (activePlayback != null) {
                if (activePlayback.visibleEntity == entity) {
                    continue;
                }
                PLAYBACK_ENTITY_TO_OWNER.remove(entity.getId());
                entity.discard();
                continue;
            }

            if (entity.age < MagicianConstants.ORPHAN_CLEANUP_GRACE_TICKS) {
                /*
                 * 刚生成的实体给一个很短的缓冲期。
                 *
                 * 这主要防止启动时序抖动：服务端生成、实体追踪同步和播放表注册
                 * 可能在同一个 tick 的不同回调里交错。旧残留实体 age 通常已经很大，
                 * 仍然会在保护期结束后被正常清掉。
                 */
                continue;
            }

            ServerPlayerEntity owner = ownerUuid == null ? null : world.getServer().getPlayerManager().getPlayer(ownerUuid);
            if (owner != null) {
                MagicianPlayerComponent component = MagicianPlayerComponent.KEY.get(owner);
                if (component.isPlaying()) {
                    component.finishPlaybackStage();
                }
            }

            PLAYBACK_ENTITY_TO_OWNER.remove(entity.getId());
            entity.discard();
        }
    }

    /**
     * 回合结束、地图重置等大清理场景使用的强制清空。
     *
     * <p>和 {@link #cleanupOrphanPlaybackEntities(ServerWorld)} 不同，这里不会保留正在播放的有效皮套。
     * 对局已经结束时，所有播放上下文、实体 id 映射和可见皮套都必须一起清掉，
     * 否则下一把就可能看到上一把留下来的“幽灵皮套”。</p>
     */
    public static void cleanupAllPlaybackEntities(@NotNull ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            READY_RECORDINGS.remove(player.getUuid());
        }

        List<UUID> ownersToRemove = new ArrayList<>();
        for (Map.Entry<UUID, ActivePlayback> entry : ACTIVE_PLAYBACKS.entrySet()) {
            ActivePlayback playback = entry.getValue();
            if (playback.visibleEntity.getWorld() == world) {
                PLAYBACK_ENTITY_TO_OWNER.remove(playback.visibleEntity.getId());
                playback.cleanup();
                ownersToRemove.add(entry.getKey());
            }
        }

        for (UUID ownerUuid : ownersToRemove) {
            ACTIVE_PLAYBACKS.remove(ownerUuid);
            ServerPlayerEntity owner = world.getServer().getPlayerManager().getPlayer(ownerUuid);
            if (owner != null) {
                MagicianPlayerComponent component = MagicianPlayerComponent.KEY.get(owner);
                if (component.isPlaying()) {
                    component.finishPlaybackStage();
                }
            }
        }

        for (MagicianPlaybackEntity entity : world.getEntitiesByType(
                NoellesRolesEntities.MAGICIAN_PLAYBACK_ENTITY_TYPE,
                ignored -> true
        )) {
            PLAYBACK_ENTITY_TO_OWNER.remove(entity.getId());
            entity.discard();
        }
    }

    private static void stopPlayback(
            @NotNull ServerPlayerEntity magician,
            @NotNull StopReason stopReason,
            @Nullable MagicianPlaybackHitInfo hitInfo
    ) {
        ActivePlayback playback = ACTIVE_PLAYBACKS.remove(magician.getUuid());
        MagicianPlayerComponent component = MagicianPlayerComponent.KEY.get(magician);
        boolean shouldCleanupStage = component.isPlaying() || playback != null;
        if (!shouldCleanupStage) {
            return;
        }

        if (playback != null) {
            PLAYBACK_ENTITY_TO_OWNER.remove(playback.visibleEntity.getId());
        }

        if (playback != null && stopReason == StopReason.FORCED && hitInfo != null) {
            spawnPlaybackCorpse(playback, hitInfo);
        }
        if (playback != null) {
            playback.cleanup();
        }

        UUID lockedDisguiseUuid = component.playbackDisguiseUuid == null ? component.getSelectedTarget() : component.playbackDisguiseUuid;
        String lockedDisguiseName = component.playbackDisguiseName == null || component.playbackDisguiseName.isBlank()
                ? component.getSelectedTargetName()
                : component.playbackDisguiseName;
        component.finishPlaybackStage();
        READY_RECORDINGS.remove(magician.getUuid());
        if (stopReason != StopReason.SILENT) {
            component.applyPlaybackCooldown();
        }

        if (stopReason == StopReason.SILENT) {
            return;
        }

        if (stopReason == StopReason.FORCED && hitInfo != null) {
            NbtCompound extra = new NbtCompound();
            extra.putUuid("disguise_player", lockedDisguiseUuid);
            extra.putString("disguise_name", lockedDisguiseName);
            if (hitInfo.attackerUuid() != null) {
                extra.putUuid("attacker_player", hitInfo.attackerUuid());
            }
            if (hitInfo.attackerName() != null) {
                extra.putString("attacker_name", hitInfo.attackerName());
            }
            extra.putString("weapon_name", hitInfo.weaponName());
            GameRecordManager.recordGlobalEvent(
                    magician.getServerWorld(),
                    NoellesEventIds.MAGICIAN_PLAYBACK_FORCED_END_EVENT,
                    magician,
                    extra
            );
            return;
        }

        GameRecordManager.recordGlobalEvent(
                magician.getServerWorld(),
                stopReason == StopReason.MANUAL
                        ? NoellesEventIds.MAGICIAN_PLAYBACK_STOPPED_EARLY_EVENT
                        : NoellesEventIds.MAGICIAN_PLAYBACK_FINISHED_EVENT,
                magician,
                null
        );
    }

    private static void spawnPlaybackCorpse(@NotNull ActivePlayback playback, @NotNull MagicianPlaybackHitInfo hitInfo) {
        PlayerBodyEntity body = WatheEntities.PLAYER_BODY.create(playback.magician.getWorld());
        if (body == null) {
            return;
        }

        PlayerBodyInfoApi.initializeSynthetic(body, new PlayerBodyInfoSnapshot(
                playback.disguiseUuid,
                playback.disguiseName,
                hitInfo.deathReason(),
                NoellesRoleRegistry.MAGICIAN.identifier(),
                null,
                null,
                null,
                true,
                playback.disguiseUuid
        ));

        MagicianReplayFrame deathFrame = playback.lastAppliedFrame;
        /*
         * 必须复刻 Wathe GameFunctions.killPlayer 的正常尸体定位方式：
         * 先按死亡瞬间的视线方向把尸体实体锚点前移一格，再保留死者脚底的 Y 坐标。
         *
         * 这里必须读取最后一帧已应用的录制快照，不能读取 visibleEntity 的瞬时世界坐标。
         * 可见皮套是 noClip 的 LivingEntity，同时保留了录制速度供动作和鞘翅表现使用；在两次
         * 服务端帧校正之间，它仍可能被原版实体 tick 按速度短暂移动，向下速度会让实体锚点进入
         * 地板。皮套 renderer 的视觉高度补偿会遮住这段误差，但尸体继承该 Y 后就会永久倒进地面。
         * 录制帧保存的则是原玩家经过碰撞结算后的脚底坐标，与 Wathe 正常死亡读取 PlayerEntity
         * 坐标的语义一致。
         */
        Vec3d deathPosition = new Vec3d(deathFrame.x(), deathFrame.y(), deathFrame.z());
        Vec3d deathRotation = Vec3d.fromPolar(deathFrame.pitch(), deathFrame.yaw());
        Vec3d spawnPos = deathPosition
                .add(deathRotation.normalize()
                        .multiply(MagicianConstants.PLAYBACK_CORPSE_FORWARD_OFFSET_BLOCKS));
        float deathYaw = deathFrame.headYaw();
        body.refreshPositionAndAngles(
                spawnPos.getX(),
                deathFrame.y(),
                spawnPos.getZ(),
                deathYaw,
                0.0F
        );

        /*
         * 正常玩家死亡只把尸体 yaw 与 headYaw 初始化为死亡瞬间视线朝向。
         * 这里不能再额外复制皮套的 bodyYaw / prevBodyYaw：玩家身体朝向本来就会滞后于视线，
         * 强写后会使“向前一格的生成方向”和尸体 renderer 的倒地方向不一致，最终造成偏心和穿地。
         */
        body.setYaw(deathYaw);
        body.setHeadYaw(deathYaw);
        playback.magician.getWorld().spawnEntity(body);

    }

    private enum StopReason {
        NATURAL,
        MANUAL,
        FORCED,
        SILENT
    }

    /** 宽恕转职时，普通 CCA 存档不包含的录制状态由服务端历史帧单独保存。 */
    public static final class RewindState {
        // 只持有不可变的录制帧与动作，不能跨时间线复用代理实体或把整段录制发到客户端。
        private final MagicianStage stage;
        private final int ticks, recorded, cursor;
        private final RecordingData data;
        private final GameProfile profile;
        private final double startX, startY, startZ, endX, endY, endZ;
        private final float startYaw, startPitch, endYaw, endPitch;

        public RewindState(ServerPlayerEntity player) {
            var c = MagicianPlayerComponent.KEY.get(player);
            var active = ACTIVE_PLAYBACKS.get(player.getUuid());
            stage = c.stage;
            ticks = c.stageTicksRemaining;
            recorded = c.recordedTicks;
            cursor = active == null ? 0 : active.frameIndex;
            profile = c.selectedTargetProfileSnapshot;
            startX = c.recordStartX;
            startY = c.recordStartY;
            startZ = c.recordStartZ;
            startYaw = c.recordStartYaw;
            startPitch = c.recordStartPitch;
            endX = c.recordEndX;
            endY = c.recordEndY;
            endZ = c.recordEndZ;
            endYaw = c.recordEndYaw;
            endPitch = c.recordEndPitch;
            // 正在录制的列表会继续增长，冻结列表结构。已经播放的帧不在恢复时重放。
            data = c.inventorySnapshot == null ? READY_RECORDINGS.get(player.getUuid())
                    : new RecordingData(c.inventorySnapshot, List.copyOf(c.recordedFrames), List.copyOf(c.recordedActions));
        }

        public void restore(ServerPlayerEntity player) {
            var c = MagicianPlayerComponent.KEY.get(player);
            c.selectedTargetProfileSnapshot = profile;
            if (data == null || stage == MagicianStage.IDLE) return;
            c.inventorySnapshot = data.inventorySnapshot;
            c.recordedFrames = new ArrayList<>(data.frames);
            c.recordedActions = new ArrayList<>(data.actions);
            c.recordedTicks = recorded;
            c.recordStartX = startX;
            c.recordStartY = startY;
            c.recordStartZ = startZ;
            c.recordStartYaw = startYaw;
            c.recordStartPitch = startPitch;
            c.recordEndX = endX;
            c.recordEndY = endY;
            c.recordEndZ = endZ;
            c.recordEndYaw = endYaw;
            c.recordEndPitch = endPitch;
            c.stage = stage;
            c.stageTicksRemaining = ticks;
            if (c.isReadyPlayback()) READY_RECORDINGS.put(player.getUuid(), data);
            if (c.isPlaying()) {
                // 仅重建皮套及游标，不调用 startPlayback，避免重写开始事件或再次执行历史攻击。
                ActivePlayback playback = data.frames.isEmpty() ? null : ActivePlayback.create(player, c, data);
                if (playback == null || !playback.spawnVisibleEntity()) {
                    c.finishPlaybackStage();
                    return;
                }
                ACTIVE_PLAYBACKS.put(player.getUuid(), playback);
                PLAYBACK_ENTITY_TO_OWNER.put(playback.visibleEntity.getId(), player.getUuid());
                playback.frameIndex = playback.performedTicks = Math.min(cursor, data.durationTicks());
                playback.remainingTicks = data.durationTicks() - playback.frameIndex;
                playback.lastAppliedFrame = data.frames.get(Math.max(0, playback.frameIndex - 1));
                playback.applyFrame(playback.lastAppliedFrame, false);
                playback.lastTickedWorldTime = player.getServerWorld().getTime();
                c.beginPlaybackLock(playback.remainingTicks);
                c.playbackPerformedTicks = playback.performedTicks;
            }
            c.sync();
        }
    }

    /**
     * 录制完成后可播放的数据快照。
     *
     * <p>它刻意只保存“录制内容”，不保存皮套目标。
     * 这样魔术师仍然可以在录制完成后继续切换背包选择，播放时再读取当前选中的玩家。</p>
     */
    private static final class RecordingData {
        private final MagicianInventorySnapshot inventorySnapshot;
        private final List<MagicianReplayFrame> frames;
        private final List<MagicianRecordedAction> actions;

        private RecordingData(
                @NotNull MagicianInventorySnapshot inventorySnapshot,
                @NotNull List<MagicianReplayFrame> frames,
                @NotNull List<MagicianRecordedAction> actions
        ) {
            this.inventorySnapshot = inventorySnapshot;
            this.frames = frames;
            this.actions = actions;
        }

        private static @Nullable RecordingData fromComponent(@NotNull MagicianPlayerComponent component) {
            if (component.inventorySnapshot == null || component.recordedFrames.isEmpty()) {
                return null;
            }
            return new RecordingData(
                    component.inventorySnapshot,
                    new ArrayList<>(component.recordedFrames),
                    new ArrayList<>(component.recordedActions)
            );
        }

        private int durationTicks() {
            return this.frames.size();
        }

        private @NotNull MagicianReplayFrame firstFrame() {
            return this.frames.getFirst();
        }
    }

    /**
     * 一次进行中的播放上下文。
     */
    private static final class ActivePlayback {
        private final ServerPlayerEntity magician;
        private final MagicianPlayerComponent component;
        private final MagicianPlaybackEntity visibleEntity;
        private final MagicianPlaybackFakePlayer proxyPlayer;
        private final MagicianInventorySnapshot inventorySnapshot;
        private final List<MagicianReplayFrame> frames;
        private final Map<Integer, List<MagicianRecordedAction>> actionsByTick;
        private final UUID disguiseUuid;
        private final String disguiseName;
        /**
         * 最近一次真正写入皮套和播放代理的录制帧。
         *
         * <p>尸体生成必须读取这份不可变快照，不能读取会在世界 tick 中发生 noClip 漂移的
         * 可见实体坐标，也不能读取可能被回放交互临时改变位置的 FakePlayer。</p>
         */
        private MagicianReplayFrame lastAppliedFrame;
        private int frameIndex = 0;
        private int remainingTicks;
        private int performedTicks = 0;
        private long lastTickedWorldTime = Long.MIN_VALUE;

        private ActivePlayback(
                @NotNull ServerPlayerEntity magician,
                @NotNull MagicianPlayerComponent component,
                @NotNull MagicianPlaybackEntity visibleEntity,
                @NotNull MagicianPlaybackFakePlayer proxyPlayer,
                @NotNull MagicianInventorySnapshot inventorySnapshot,
                @NotNull List<MagicianReplayFrame> frames,
                @NotNull Map<Integer, List<MagicianRecordedAction>> actionsByTick,
                @NotNull UUID disguiseUuid,
                @NotNull String disguiseName
        ) {
            this.magician = magician;
            this.component = component;
            this.visibleEntity = visibleEntity;
            this.proxyPlayer = proxyPlayer;
            this.inventorySnapshot = inventorySnapshot;
            this.frames = frames;
            this.actionsByTick = actionsByTick;
            this.disguiseUuid = disguiseUuid;
            this.disguiseName = disguiseName;
            this.lastAppliedFrame = frames.getFirst();
            this.remainingTicks = frames.size();
        }

        private static @Nullable ActivePlayback create(
                @NotNull ServerPlayerEntity magician,
                @NotNull MagicianPlayerComponent component,
                @NotNull RecordingData recordingData
        ) {
            ServerWorld world = magician.getServerWorld();
            MagicianInventorySnapshot inventorySnapshot = recordingData.inventorySnapshot;

            UUID disguiseUuid = component.getSelectedTarget();
            String disguiseName = component.getSelectedTargetName();
            MagicianReplayFrame firstFrame = recordingData.firstFrame();

            MagicianPlaybackEntity visibleEntity = new MagicianPlaybackEntity(org.agmas.noellesroles.NoellesRolesEntities.MAGICIAN_PLAYBACK_ENTITY_TYPE, world);
            visibleEntity.setPlaybackIdentity(magician.getUuid(), disguiseUuid, disguiseName);
            ServerPlayerEntity onlineDisguisePlayer = magician.getServer().getPlayerManager().getPlayer(disguiseUuid);
            visibleEntity.setDisguiseCapeVisible(onlineDisguisePlayer != null
                    ? onlineDisguisePlayer.isPartVisible(PlayerModelPart.CAPE)
                    : component.selectedTargetCapeVisible);
            visibleEntity.refreshPositionAndAngles(firstFrame.x(), firstFrame.y(), firstFrame.z(), firstFrame.yaw(), firstFrame.pitch());
            visibleEntity.setHeadYaw(firstFrame.headYaw());
            visibleEntity.bodyYaw = firstFrame.bodyYaw();
            visibleEntity.setReplaySitting(firstFrame.sitting());
            visibleEntity.setVelocity(firstFrame.velocityX(), firstFrame.velocityY(), firstFrame.velocityZ());
            visibleEntity.setReplayMovementState(
                    firstFrame.swimming(),
                    firstFrame.touchingWater(),
                    firstFrame.fallFlying(),
                    firstFrame.fallFlyingTicks(),
                    firstFrame.leaningPitch()
            );
            visibleEntity.setPose(parsePose(firstFrame.poseName()));
            firstFrame.syncVisibleEquipmentTo(visibleEntity);
            applyEntityUseState(visibleEntity, firstFrame, false);

            GameProfile proxyProfile = new GameProfile(magician.getUuid(), "[MagicianReplay] " + disguiseName);
            if (component.playbackProfileSnapshot != null) {
                component.playbackProfileSnapshot.getProperties().forEach((key, property) -> proxyProfile.getProperties().put(key, property));
            } else if (component.selectedTargetProfileSnapshot != null) {
                component.selectedTargetProfileSnapshot.getProperties().forEach((key, property) -> proxyProfile.getProperties().put(key, property));
            }

            MagicianPlaybackFakePlayer proxyPlayer = new MagicianPlaybackFakePlayer(
                    world,
                    proxyProfile,
                    magician.getUuid(),
                    disguiseUuid,
                    disguiseName
            );
            proxyPlayer.refreshPositionAndAngles(firstFrame.x(), firstFrame.y(), firstFrame.z(), firstFrame.yaw(), firstFrame.pitch());
            proxyPlayer.setHeadYaw(firstFrame.headYaw());
            proxyPlayer.bodyYaw = firstFrame.bodyYaw();
            proxyPlayer.setReplayGameMode(firstFrame.gameMode());
            proxyPlayer.setVelocity(firstFrame.velocityX(), firstFrame.velocityY(), firstFrame.velocityZ());
            proxyPlayer.setSwimming(firstFrame.swimming());
            proxyPlayer.setPose(parsePose(firstFrame.poseName()));
            firstFrame.applyInventoryTo(proxyPlayer);
            applyPlayerUseState(proxyPlayer, firstFrame, false);
            MagicianPlaybackActionExecutor.syncTransientState(magician, proxyPlayer);

            Map<Integer, List<MagicianRecordedAction>> actionsByTick = new HashMap<>();
            for (MagicianRecordedAction action : recordingData.actions) {
                actionsByTick.computeIfAbsent(action.tick, ignored -> new ArrayList<>()).add(action);
            }

            return new ActivePlayback(
                    magician,
                    component,
                    visibleEntity,
                    proxyPlayer,
                    inventorySnapshot,
                    new ArrayList<>(recordingData.frames),
                    actionsByTick,
                    disguiseUuid,
                    disguiseName
            );
        }

        private boolean spawnVisibleEntity() {
            return this.magician.getServerWorld().spawnEntity(this.visibleEntity);
        }

        private boolean tickAndShouldFinish() {
            long worldTime = this.magician.getServerWorld().getTime();
            if (this.lastTickedWorldTime == worldTime) {
                return false;
            }
            this.lastTickedWorldTime = worldTime;

            if (this.visibleEntity.isRemoved()) {
                return true;
            }
            if (!GameFunctions.isPlayerAliveAndSurvival(this.magician)) {
                cleanup();
                return true;
            }
            if (this.frameIndex >= this.frames.size()) {
                return true;
            }

            // 播放期间持续记住在线目标的最新披风开关，确保目标随后掉线时仍遵循最后一次设置。
            ServerPlayerEntity disguisePlayer = this.magician.getServer().getPlayerManager().getPlayer(this.disguiseUuid);
            if (disguisePlayer != null) {
                boolean capeVisible = disguisePlayer.isPartVisible(PlayerModelPart.CAPE);
                this.component.selectedTargetCapeVisible = capeVisible;
                this.visibleEntity.setDisguiseCapeVisible(capeVisible);
            }

            MagicianReplayFrame frame = this.frames.get(this.frameIndex);
            List<MagicianRecordedAction> actions = this.actionsByTick.get(this.frameIndex);
            // 先固定当前死亡语义帧；即使本帧动作随后触发强制结束，尸体也能使用正确的录制坐标。
            this.lastAppliedFrame = frame;
            applyFrame(frame, hasReleaseUseAction(actions));

            if (actions != null) {
                for (MagicianRecordedAction action : actions) {
                    // 宽恕可能在上一个动作的死亡回调中立即结束播放，不能让同帧剩余动作继续伤人。
                    if (ACTIVE_PLAYBACKS.get(this.magician.getUuid()) != this) return false;
                    MagicianPlaybackActionExecutor.performAction(this.magician, this.proxyPlayer, this.visibleEntity, action, this.disguiseName);
                }
                if (ACTIVE_PLAYBACKS.get(this.magician.getUuid()) != this) return false;
                syncVisibleStateFromProxy(this.proxyPlayer, this.visibleEntity);
            }

            this.frameIndex++;
            this.performedTicks = this.frameIndex;
            this.remainingTicks = Math.max(0, this.frames.size() - this.frameIndex);
            return this.frameIndex >= this.frames.size();
        }

        private void applyFrame(@NotNull MagicianReplayFrame frame, boolean deferStoppingUseUntilAction) {
            applyEntityFrame(this.visibleEntity, frame);
            applyPlayerFrame(this.proxyPlayer, frame, deferStoppingUseUntilAction);
            MagicianPlaybackActionExecutor.syncTransientState(this.magician, this.proxyPlayer);
        }

        private void cleanup() {
            this.visibleEntity.discard();
        }

        private static void applyEntityFrame(@NotNull MagicianPlaybackEntity entity, @NotNull MagicianReplayFrame frame) {
            frame.syncVisibleEquipmentTo(entity);
            entity.refreshPositionAndAngles(frame.x(), frame.y(), frame.z(), frame.yaw(), frame.pitch());
            entity.setHeadYaw(frame.headYaw());
            entity.bodyYaw = frame.bodyYaw();
            entity.setVelocity(frame.velocityX(), frame.velocityY(), frame.velocityZ());
            entity.setSneaking(frame.sneaking());
            entity.setSprinting(frame.sprinting());
            entity.setOnGround(frame.onGround());
            entity.setReplaySitting(frame.sitting());
            entity.setReplayMovementState(
                    frame.swimming(),
                    frame.touchingWater(),
                    frame.fallFlying(),
                    frame.fallFlyingTicks(),
                    frame.leaningPitch()
            );
            applySleepingState(entity, frame);
            entity.setPose(parsePose(frame.poseName()));
            applyEntityUseState(entity, frame, false);
            entity.noClip = true;
        }

        private static void applyPlayerFrame(
                @NotNull MagicianPlaybackFakePlayer proxyPlayer,
                @NotNull MagicianReplayFrame frame,
                boolean deferStoppingUseUntilAction
        ) {
            /*
             * 必须在恢复背包和执行本 tick 动作之前写入游戏模式。
             * BlockItem/ItemUsageContext 会读取 interactionManager 和玩家能力共同判断冒险模式权限。
             */
            proxyPlayer.setReplayGameMode(frame.gameMode());
            frame.applyInventoryTo(proxyPlayer);
            proxyPlayer.refreshPositionAndAngles(frame.x(), frame.y(), frame.z(), frame.yaw(), frame.pitch());
            proxyPlayer.setHeadYaw(frame.headYaw());
            proxyPlayer.bodyYaw = frame.bodyYaw();
            proxyPlayer.setVelocity(frame.velocityX(), frame.velocityY(), frame.velocityZ());
            proxyPlayer.setSneaking(frame.sneaking());
            proxyPlayer.setSprinting(frame.sprinting());
            proxyPlayer.setOnGround(frame.onGround());
            proxyPlayer.setSwimming(frame.swimming());
            applySleepingState(proxyPlayer, frame);
            proxyPlayer.setPose(parsePose(frame.poseName()));
            applyPlayerUseState(proxyPlayer, frame, deferStoppingUseUntilAction);
        }

        private static void applySleepingState(@NotNull LivingEntity entity, @NotNull MagicianReplayFrame frame) {
            if (frame.sleepingPosition() != null) {
                /*
                 * 原版/Wathe 睡觉渲染会从 sleepingPosition 推导床的朝向。
                 * 只设置 SLEEPING pose 会让模型使用默认方向，表现成横躺/反向躺。
                 */
                entity.setSleepingPosition(frame.sleepingPosition());
            } else {
                entity.clearSleepingPosition();
            }
        }

        private static void applyPlayerUseState(
                @NotNull MagicianPlaybackFakePlayer proxyPlayer,
                @NotNull MagicianReplayFrame frame,
                boolean deferStoppingUseUntilAction
        ) {
            applyUseState(proxyPlayer, frame, deferStoppingUseUntilAction);
            if (frame.usingItem() && frame.activeHand() != null) {
                proxyPlayer.setReplayItemUseTimeLeft(frame.itemUseTimeLeft());
            }
        }

        private static void applyEntityUseState(
                @NotNull MagicianPlaybackEntity entity,
                @NotNull MagicianReplayFrame frame,
                boolean deferStoppingUseUntilAction
        ) {
            /*
             * 可见皮套只负责“看起来正在使用物品”，不能真的进入 LivingEntity 的原版使用流程。
             *
             * 原版食物、药水、牛奶以及 Wathe 鸡尾酒这类物品会在使用时间走完后调用 finishUsing。
             * 如果让皮套实体 setCurrentHand，它被世界 tick 时就会真实触发 finishUsing；
             * 但皮套不是 PlayerEntity，也没有玩家组件，鸡尾酒等物品里的组件读取会直接崩服。
             *
             * 因此这里仅同步 noellesroles 自己的数据追踪状态给客户端 renderer 用，
             * 真正的服务端交互/蓄力/投掷仍交给 proxyPlayer 处理。
             */
            entity.setReplayUseState(frame.usingItem(), frame.activeHand());
            entity.setReplayItemUseTime(
                    frame.usingItem() && frame.activeHand() != null ? frame.itemUseTimeLeft() : 0,
                    frame.usingItem() && frame.activeHand() != null ? frame.itemUseMaxTime() : 0
            );
        }

        private static void applyUseState(
                @NotNull LivingEntity entity,
                @NotNull MagicianReplayFrame frame,
                boolean deferStoppingUseUntilAction
        ) {
            Hand activeHand = frame.activeHand();
            if (frame.usingItem() && activeHand != null && !entity.getStackInHand(activeHand).isEmpty()) {
                ItemStack currentStack = entity.getStackInHand(activeHand);
                if (!entity.isUsingItem()
                        || entity.getActiveHand() != activeHand
                        || !ItemStack.areItemsAndComponentsEqual(entity.getActiveItem(), currentStack)) {
                    entity.setCurrentHand(activeHand);
                }
                return;
            }

            if (!deferStoppingUseUntilAction && entity.isUsingItem()) {
                entity.stopUsingItem();
            }
        }

        private static void syncVisibleStateFromProxy(
                @NotNull MagicianPlaybackFakePlayer proxyPlayer,
                @NotNull MagicianPlaybackEntity visibleEntity
        ) {
            MagicianInventorySnapshot.syncVisibleEquipment(proxyPlayer, visibleEntity);
            if (!proxyPlayer.isUsingItem()) {
                visibleEntity.setReplayUseState(false, null);
                visibleEntity.setReplayItemUseTime(0, 0);
                return;
            }

            Hand activeHand = proxyPlayer.getActiveHand();
            visibleEntity.setReplayItemUseTime(
                    proxyPlayer.getItemUseTimeLeft(),
                    visibleEntity.getReplayItemUseMaxTime()
            );
            visibleEntity.setReplayUseState(true, activeHand);
        }

        private static boolean hasReleaseUseAction(@Nullable List<MagicianRecordedAction> actions) {
            if (actions == null) {
                return false;
            }
            for (MagicianRecordedAction action : actions) {
                if (action.type == MagicianRecordedAction.Type.RELEASE_USE_ITEM) {
                    return true;
                }
            }
            return false;
        }

        private static @NotNull EntityPose parsePose(@Nullable String poseName) {
            if (poseName == null || poseName.isBlank()) {
                return EntityPose.STANDING;
            }
            try {
                return EntityPose.valueOf(poseName);
            } catch (IllegalArgumentException exception) {
                return EntityPose.STANDING;
            }
        }
    }
}
