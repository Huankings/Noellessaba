package org.agmas.noellesroles.roles.vecna;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerLifeStateComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;
import dev.doctor4t.wathe.record.GameRecordManager;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.Objects;
import java.util.UUID;

/**
 * 维克那标记状态。
 * 被标记者保存施加者、能力键倒计时或球棒标记所属的对局，以及独立的疯魔逆转状态。
 */
public final class VecnaPlayerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<VecnaPlayerComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(NoellesRolesCore.MOD_ID, "vecna"), VecnaPlayerComponent.class);
    private final PlayerEntity player;
    /** 能力键施加的颠倒标记剩余时间。 */
    private int markTicks;
    /** 限时或永久颠倒标记的施加者。 */
    private UUID marker;
    /** 球棒永久标记所属的对局。非空时不倒计时，并能识别离线跨局的旧存档。 */
    private UUID permanentMarkRound;
    /** 标记所属的对局和施加批次，允许离线目标在登录后丢弃已失效的标记。 */
    private UUID markRound;
    private UUID ownerBatch;
    private UUID ownerRoleBatch;
    /** 颠倒疯魔造成的全场逆转状态；与上面的能力标记完全独立。 */
    private boolean psychoInverted;
    /** 本次刀击在同一服务端 tick 内的结算凭据，只供冷却修正消费，不同步、不存档、不进入回溯快照。 */
    private UUID knifeCooldownKiller;
    private int knifeCooldownTick;

    public VecnaPlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean isMarked() { return marker != null && (markTicks > 0 || isPermanentlyMarked()); }
    public UUID getMarker() { return marker; }
    public int getMarkTicks() { return markTicks; }
    public boolean isPsychoInverted() { return psychoInverted; }

    boolean isPermanentlyMarked() {
        return permanentMarkRound != null;
    }

    /** 只切换疯魔逆转状态，不修改能力标记目标。 */
    public void setPsychoInverted(boolean inverted) {
        if (psychoInverted == inverted) return;
        psychoInverted = inverted;
        sync();
    }

    public void applyMark(ServerPlayerEntity applier) {
        // G 键不会覆盖永久标记的施加者，也不会为永久标记启动新的倒计时。
        if (isPermanentlyMarked()) {
            return;
        }
        markTicks = VecnaConstants.MARK_DURATION_TICKS;
        rememberMarkOwner(applier, VecnaResetHandler.getRoundId(applier.getServerWorld()));
        sync();
    }

    boolean applyPermanentMark(ServerPlayerEntity applier) {
        UUID round = VecnaResetHandler.getRoundId(applier.getServerWorld());
        if (round.equals(permanentMarkRound)) {
            return false;
        }
        // 球棒把原有的限时标记升级成永久标记，后续归属以这次真正施加永久标记的玩家为准。
        markTicks = 0;
        rememberMarkOwner(applier, round);
        permanentMarkRound = round;
        sync();
        return true;
    }

    private void rememberMarkOwner(ServerPlayerEntity applier, UUID round) {
        marker = applier.getUuid();
        markRound = round;
        ownerBatch = VecnaResetHandler.getOwnerBatch(applier.getServerWorld(), marker);
        ownerRoleBatch = VecnaResetHandler.getOwnerRoleBatch(applier.getServerWorld(), marker);
    }

    void discardInvalidMark(ServerWorld world) {
        if (!isMarked() || TimekeeperSnapshotApi.isRewinding(world)) {
            return;
        }
        GameWorldComponent game = GameWorldComponent.KEY.get(world);
        if (!game.isRunning() || (markRound != null && !VecnaResetHandler.isCurrentRound(world, markRound))
                || game.getAssignedRole(marker) != NoellesRoleRegistry.VECNA
                || !Objects.equals(ownerRoleBatch, VecnaResetHandler.getOwnerRoleBatch(world, marker))
                || !Objects.equals(ownerBatch, VecnaResetHandler.getOwnerBatch(world, marker))) {
            // 旧局或离线期间已经失效的标记静默清掉，避免回放在玩家登录时重记结束事件。
            clearMark(false);
            sync();
        }
    }

    void clearMarkBy(UUID owner) {
        if (owner.equals(marker)) {
            clearMark(true);
            sync();
        }
    }

    public void reset() {
        knifeCooldownKiller = null;
        if (markTicks == 0 && marker == null && !psychoInverted) return;
        clearMark(true);
        psychoInverted = false;
        sync();
    }

    void clearAfterDeath(@Nullable ServerPlayerEntity knifeKiller) {
        // 死亡时立即清除标记，仅为击杀自己标记目标的这次普通匕首结算保留施加者归属。
        UUID markerAtDeath = isMarked() ? marker : null;
        reset();
        if (knifeKiller != null && knifeKiller.getUuid().equals(markerAtDeath)) {
            knifeCooldownKiller = knifeKiller.getUuid();
            knifeCooldownTick = knifeKiller.getServerWorld().getServer().getTicks();
        }
    }

    boolean consumeKnifeCooldownExemption(ServerPlayerEntity attacker) {
        if (!attacker.getUuid().equals(knifeCooldownKiller)) {
            return false;
        }
        knifeCooldownKiller = null;
        // 凭据只属于此目标的本次死亡。跨 tick 或目标已经复活，均不能影响后续刀击。
        return knifeCooldownTick == attacker.getServerWorld().getServer().getTicks()
                && PlayerLifeStateComponent.KEY.get(player).isRoundDead();
    }

    private void clearMark(boolean recordEnd) {
        UUID oldMarker = marker;
        boolean timed = oldMarker != null && !isPermanentlyMarked();
        markTicks = 0;
        marker = null;
        permanentMarkRound = null;
        markRound = null;
        ownerBatch = null;
        ownerRoleBatch = null;
        // 消失回放只表示限时标记结束。永久标记撤销时不生成倒计时消失回放。
        if (recordEnd && timed && player instanceof ServerPlayerEntity serverPlayer) {
            NbtCompound extra = new NbtCompound();
            extra.putUuid("target_player", serverPlayer.getUuid());
            extra.putUuid("marker_player", oldMarker);
            GameRecordManager.recordGlobalEvent(serverPlayer.getServerWorld(), NoellesEventIds.VECNA_MARK_ENDED_EVENT, serverPlayer, extra);
        }
    }

    @Override
    public void serverTick() {
        // 普通匕首在同一同步调用内消费凭据，非标准攻击入口留下的凭据到组件 tick 即清空。
        knifeCooldownKiller = null;
        if (player.getWorld() instanceof ServerWorld world) {
            // 回溯逐帧恢复标记与施加批次，等历史状态就绪后再做失效判定或递减倒计时。
            if (TimekeeperSnapshotApi.isRewinding(world)) return;
            discardInvalidMark(world);
        }
        if (psychoInverted && !GameFunctions.isPlayerAliveAndSurvival(player)) {
            psychoInverted = false;
            sync();
        }
        // 永久标记已由专用失效条件处理，仍有效时不递减倒计时。
        if (isPermanentlyMarked() || !isMarked()) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) {
            reset();
            return;
        }
        markTicks--;
        if (markTicks <= 0) reset(); else sync();
    }

    public void sync() { KEY.sync(player); }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putInt("markTicks", markTicks);
        if (marker != null) tag.putUuid("marker", marker);
        if (permanentMarkRound != null) tag.putUuid("permanentMarkRound", permanentMarkRound);
        if (markRound != null) tag.putUuid("markRound", markRound);
        if (ownerBatch != null) tag.putUuid("ownerBatch", ownerBatch);
        if (ownerRoleBatch != null) tag.putUuid("ownerRoleBatch", ownerRoleBatch);
        tag.putBoolean("psychoInverted", psychoInverted);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        knifeCooldownKiller = null;
        markTicks = Math.max(0, tag.getInt("markTicks"));
        marker = tag.containsUuid("marker") ? tag.getUuid("marker") : null;
        // 旧版 NBT 未保存这个字段，既有能力标记继续按 markTicks 解析。
        permanentMarkRound = marker != null && tag.containsUuid("permanentMarkRound") ? tag.getUuid("permanentMarkRound") : null;
        markRound = tag.containsUuid("markRound") ? tag.getUuid("markRound") : permanentMarkRound;
        ownerBatch = tag.containsUuid("ownerBatch") ? tag.getUuid("ownerBatch") : null;
        ownerRoleBatch = tag.containsUuid("ownerRoleBatch") ? tag.getUuid("ownerRoleBatch") : null;
        psychoInverted = tag.getBoolean("psychoInverted");
    }
}
