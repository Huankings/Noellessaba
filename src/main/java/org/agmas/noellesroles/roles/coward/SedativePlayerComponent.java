package org.agmas.noellesroles.roles.coward;

import dev.doctor4t.wathe.api.death.DeathContext;

import org.agmas.noellesroles.registry.NoellesDeathReasons;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.sync.PlayerComponentSyncApi;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.UUID;

/**
 * 镇静效果玩家组件。
 */
public class SedativePlayerComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<SedativePlayerComponent> KEY = ComponentRegistry.getOrCreate(
            Identifier.of(NoellesRolesCore.MOD_ID, "sedative"),
            SedativePlayerComponent.class
    );

    private final PlayerEntity player;
    private int sedativeTicks = 0;
    private @Nullable UUID applierUuid;

    public SedativePlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public void sync() {
        KEY.sync(this.player);
    }

    public boolean isActive() {
        return this.sedativeTicks > 0;
    }

    public int getSedativeTicks() {
        return this.sedativeTicks;
    }

    public void reset() {
        this.sedativeTicks = 0;
        this.applierUuid = null;
        this.sync();
    }

    public void startSedative(ServerPlayerEntity player, @Nullable UUID applierUuid) {
        // 灵媒镜像不承载身体效果；真正服用的控制者才会得到镇静或触发过量。
        if (!PlayerParticipationApi.ticksMood(player)) {
            return;
        }
        if (this.isActive()) {
            NbtCompound deathData = new NbtCompound();
            if (applierUuid != null) {
                deathData.putUuid("replay_actor", applierUuid);
                // 镇静过量由施加者归因，保留原本无需在线攻击实体的死亡流程。
                deathData.putUuid(DeathContext.ATTRIBUTED_KILLER_KEY, applierUuid);
            }
            GameFunctions.killPlayer(player, true, null, NoellesDeathReasons.DEATH_REASON_SEDATIVE_OVERDOSE, deathData);
            return;
        }

        this.sedativeTicks = CowardConstants.SEDATIVE_DURATION_TICKS;
        this.applierUuid = applierUuid;
        // 自然衰减规则、枪械和过量判定都只读取这份镇静状态。
        this.sync();

        player.sendMessage(
                Text.translatable("message.noellesroles.coward.sedative_started").withColor(NoellesRoleRegistry.COWARD.color()),
                true
        );
        GameRecordManager.recordGlobalEvent(player.getServerWorld(), NoellesEventIds.SEDATIVE_STARTED_EVENT, player, null);
    }

    @Override
    public void serverTick() {
        if (!this.isActive()) {
            return;
        }

        if (!GameFunctions.isPlayerAliveAndSurvival(this.player)) {
            this.reset();
            return;
        }

        this.sedativeTicks--;

        if (this.player instanceof ServerPlayerEntity serverPlayer) {
            if (this.sedativeTicks == 0) {
                serverPlayer.sendMessage(
                        Text.translatable("message.noellesroles.coward.sedative_ended").withColor(NoellesRoleRegistry.COWARD.color()),
                        true
                );
                GameRecordManager.recordGlobalEvent(serverPlayer.getServerWorld(), NoellesEventIds.SEDATIVE_ENDED_EVENT, serverPlayer, null);
                this.reset();
                return;
            }
        }

        if (this.sedativeTicks % CowardConstants.SEDATIVE_SYNC_INTERVAL_TICKS == 0) {
            this.sync();
        }
    }

    @Override
    public void clientTick() {
        // 只预测倒计时，结束提示、回放及过量死亡由服务端处理。
        if (this.sedativeTicks > 0) {
            this.sedativeTicks--;
        }
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return PlayerComponentSyncApi.shouldSyncWith(KEY.getId(), this.player, recipient);
    }

    @Override
    public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        // 施加者只随服务端存档和身体交接保存。仍用 NBT 编码，以兼容 Wathe 撤销观察权限时发出的空 NBT。
        NbtCompound state = new NbtCompound();
        state.putInt("sedativeTicks", this.sedativeTicks);
        buf.writeNbt(state);
    }

    @Override
    public void writeToNbt(@NotNull NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        tag.putInt("sedativeTicks", this.sedativeTicks);
        if (this.applierUuid != null) {
            tag.putUuid("applierUuid", this.applierUuid);
        }
    }

    @Override
    public void readFromNbt(@NotNull NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        this.sedativeTicks = Math.max(0, tag.getInt("sedativeTicks"));
        this.applierUuid = tag.containsUuid("applierUuid") ? tag.getUuid("applierUuid") : null;
    }
}
