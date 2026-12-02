package org.agmas.noellesroles.roles.muzzler;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.UUID;

/** 施法者持有倒计时和目标，受术者保存施法者 UUID，供饮食与语音按玩家直接查询。 */
public final class MuzzlerAbilityComponent implements AutoSyncedComponent, ClientTickingComponent, ServerTickingComponent {
    public static final ComponentKey<MuzzlerAbilityComponent> KEY = ComponentRegistry.getOrCreate(
            NoellesRolesCore.id("muzzler_ability"), MuzzlerAbilityComponent.class);

    private final PlayerEntity player;
    @Nullable UUID markedTarget;
    @Nullable UUID activeTarget;
    // Voice Chat 的线程也读该字段，游戏线程独占写入。
    @Nullable volatile UUID silencedBy;
    int cooldown;
    int markTicks;
    int activeTicks;

    public MuzzlerAbilityComponent(PlayerEntity player) {
        this.player = player;
    }

    public @Nullable UUID markedTarget() { return this.markedTarget; }
    public @Nullable UUID activeTarget() { return this.activeTarget; }
    public int cooldown() { return this.cooldown; }
    public int markTicks() { return this.markTicks; }

    @Override
    public void clientTick() {
        if (!MuzzlerAbility.isActiveRound(this.player)) return;
        if (this.cooldown > 0) this.cooldown--;
        if (this.markTicks > 0) this.markTicks--;
    }

    @Override
    public void serverTick() {
        if (this.player instanceof ServerPlayerEntity serverPlayer) {
            MuzzlerAbility.tick(serverPlayer, this);
        }
    }

    void sync() {
        KEY.sync(this.player);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        // 目标信息只供本人 HUD、施法者透视和受术者本地状态使用。
        return this.player.equals(recipient);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        this.markedTarget = tag.containsUuid("marked_target") ? tag.getUuid("marked_target") : null;
        this.activeTarget = tag.containsUuid("active_target") ? tag.getUuid("active_target") : null;
        this.silencedBy = tag.containsUuid("silenced_by") ? tag.getUuid("silenced_by") : null;
        this.cooldown = Math.max(0, tag.getInt("cooldown"));
        this.markTicks = Math.max(0, tag.getInt("mark_ticks"));
        this.activeTicks = Math.max(0, tag.getInt("active_ticks"));
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        if (this.markedTarget != null) tag.putUuid("marked_target", this.markedTarget);
        if (this.activeTarget != null) tag.putUuid("active_target", this.activeTarget);
        if (this.silencedBy != null) tag.putUuid("silenced_by", this.silencedBy);
        tag.putInt("cooldown", this.cooldown);
        tag.putInt("mark_ticks", this.markTicks);
        tag.putInt("active_ticks", this.activeTicks);
    }
}
