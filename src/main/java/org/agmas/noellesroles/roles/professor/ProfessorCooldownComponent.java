package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

/** 远程冷却跟教授玩家走，效果跟受试者走；两套状态独立回溯和同步。 */
public final class ProfessorCooldownComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<ProfessorCooldownComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("professor_cooldown"), ProfessorCooldownComponent.class);

    private final PlayerEntity player;
    private int ticks;

    public ProfessorCooldownComponent(PlayerEntity player) {
        this.player = player;
    }

    public int ticks() { return ticks; }

    public void setTicks(int ticks) {
        if (this.ticks == ticks) return;
        this.ticks = ticks;
        KEY.sync(player);
    }

    public boolean clear() {
        if (ticks == 0) return false;
        setTicks(0);
        return true;
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return player.getUuid().equals(recipient.getUuid());
    }

    @Override
    public void serverTick() {
        if (ticks > 0 && ProfessorFeeding.isActiveRound(player)
                && player instanceof ServerPlayerEntity serverPlayer
                && !TimekeeperSnapshotApi.isRewinding(serverPlayer.getServerWorld()) && --ticks == 0) {
            KEY.sync(player);
        }
    }

    @Override
    public void clientTick() {
        if (ticks > 0 && ProfessorFeeding.isActiveRound(player)) --ticks;
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        ticks = Math.max(0, tag.getInt("ticks"));
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putInt("ticks", ticks);
    }
}
