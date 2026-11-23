package org.agmas.noellesroles.roles.demon_hunter;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.UUID;

/** 爪印跟随被标记者；定身单独计时，不会被其它职业的眩晕覆盖。 */
public final class DemonHunterPlayerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<DemonHunterPlayerComponent> KEY = ComponentRegistry.getOrCreate(
            NoellesRolesCore.id("demon_hunter"), DemonHunterPlayerComponent.class);

    /** 同步给施加者的爪印描边位。 */
    private static final int SYNC_MARK_SOURCE = 1;
    /** 同步给被标记者的移速开关位。 */
    private static final int SYNC_SELF_MARK = 1 << 1;
    /** 同步给被定身者的输入锁开关位。 */
    private static final int SYNC_SELF_ROOT = 1 << 2;

    private final PlayerEntity player;
    private @Nullable UUID marker;
    private int markTicks;
    private int rootTicks;
    // 只由服务端使用，随 CCA 保存和回溯，用于区分猎魔夜视与其他夜视来源。
    private boolean ownsMomentNightVision;

    public DemonHunterPlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean isMarked() {
        return markTicks > 0 && marker != null;
    }

    public boolean isMarkedBy(UUID uuid) {
        return isMarked() && uuid.equals(marker);
    }

    public boolean isRooted() {
        return rootTicks > 0 && DemonHunterRules.isPlaying(player);
    }

    public static boolean isRooted(PlayerEntity player) {
        return KEY.get(player).isRooted();
    }

    boolean ownsMomentNightVision() {
        return ownsMomentNightVision;
    }

    void setOwnsMomentNightVision(boolean ownsMomentNightVision) {
        this.ownsMomentNightVision = ownsMomentNightVision;
    }

    public void applyMark(UUID source) {
        marker = source;
        markTicks = DemonHunterConstants.MARK_DURATION;
        KEY.sync(player);
    }

    public void root(int ticks) {
        // 已有较长的定身时保留剩余时长；清理蓄力时不能触发松手射击或使用效果。
        rootTicks = Math.max(rootTicks, ticks);
        player.clearActiveItem();
        KEY.sync(player);
    }

    public void clear() {
        if (marker == null && rootTicks <= 0) return;
        marker = null;
        markTicks = 0;
        rootTicks = 0;
        KEY.sync(player);
    }

    @Override
    public void serverTick() {
        if (!(player instanceof ServerPlayerEntity serverPlayer) || DemonHunterRules.isRewinding(player)) return;
        // 创造调试不上冷却；清除玩家切换模式前遗留的普通猎枪冷却。
        if (DemonHunterRules.isDebugCreative(player)
                && player.getItemCooldownManager().isCoolingDown(ModItems.HUNTING_GUN)) {
            player.getItemCooldownManager().remove(ModItems.HUNTING_GUN);
        }
        if (!DemonHunterRules.isPlaying(player)) {
            clear();
            return;
        }
        boolean changed = false;
        if (markTicks > 0 && --markTicks == 0) {
            marker = null;
            DemonHunterReplay.record(NoellesEventIds.DEMON_MARK_EXPIRED, serverPlayer, null);
            changed = true;
        }
        if (rootTicks > 0 && --rootTicks == 0) {
            DemonHunterReplay.record(NoellesEventIds.DEMON_MARK_ROOT_END, serverPlayer, null);
            changed = true;
        }
        // 客户端只需要描边和输入锁的开关；应用、移除或回溯时同步即可。
        if (changed) KEY.sync(player);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        // 仅本人需要移速和输入锁，猎魔人需要接收爪印开启及清除。改换施加者时旧施加者也会收到关闭。
        return recipient == player || DemonHunterRules.isHunter(recipient);
    }

    @Override
    public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        boolean self = recipient == player;
        boolean appliedByRecipient = isMarkedBy(recipient.getUuid());
        int flags = (appliedByRecipient ? SYNC_MARK_SOURCE : 0)
                | (self && isMarked() ? SYNC_SELF_MARK : 0)
                | (self && isRooted() ? SYNC_SELF_ROOT : 0);
        buf.writeByte(flags);
        if (appliedByRecipient) buf.writeUuid(recipient.getUuid());
    }

    @Override
    public void applySyncPacket(RegistryByteBuf buf) {
        int flags = buf.readUnsignedByte();
        // 客户端只保存条件开关，真实 tick 只在服务端和回溯 NBT 中使用。
        marker = (flags & SYNC_MARK_SOURCE) != 0 ? buf.readUuid()
                : (flags & SYNC_SELF_MARK) != 0 ? player.getUuid() : null;
        markTicks = marker == null ? 0 : 1;
        rootTicks = (flags & SYNC_SELF_ROOT) == 0 ? 0 : 1;
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        if (marker != null) tag.putUuid("marker", marker);
        tag.putInt("mark_ticks", markTicks);
        tag.putInt("root_ticks", rootTicks);
        if (ownsMomentNightVision) tag.putBoolean("moment_night_vision", true);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        marker = tag.containsUuid("marker") ? tag.getUuid("marker") : null;
        markTicks = marker == null ? 0 : Math.max(0, tag.getInt("mark_ticks"));
        rootTicks = Math.max(0, tag.getInt("root_ticks"));
        ownsMomentNightVision = tag.getBoolean("moment_night_vision");
    }
}
