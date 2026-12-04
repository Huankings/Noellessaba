package org.agmas.noellesroles.roles.detective;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** 一名侦探的尸体勘察和临时描边。尸体与凶手的对应只保留在服务端。 */
public final class DetectivePlayerComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<DetectivePlayerComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("detective"), DetectivePlayerComponent.class);

    private final PlayerEntity player;
    private final Map<UUID, UUID> examinedBodies = new HashMap<>();
    private final Map<UUID, Trace> traces = new HashMap<>();
    private @Nullable UUID round;
    private int bodyCooldown;

    public DetectivePlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public int bodyCooldown() {
        return bodyCooldown;
    }

    public @Nullable Trace trace(UUID entity) {
        return traces.get(entity);
    }

    public void examine(UUID body, @Nullable UUID killer) {
        bindToCurrentRound();
        examinedBodies.put(body, killer);
        bodyCooldown = DetectiveConstants.BODY_COOLDOWN_TICKS;
        KEY.sync(player);
    }

    public void showTrace(UUID target, boolean bloody) {
        bindToCurrentRound();
        Trace trace = new Trace(bloody, bloody ? DetectiveConstants.BLOODY_TICKS : DetectiveConstants.CLEAR_TICKS);
        traces.put(target, trace);
        if (bloody) {
            // 只有查验前已勘察的匹配尸体进入这次描边，尸体与目标共用同一时长。
            examinedBodies.forEach((body, killer) -> {
                if (target.equals(killer)) {
                    traces.put(body, trace);
                }
            });
        }
        KEY.sync(player);
    }

    private void bindToCurrentRound() {
        UUID currentRound = DetectiveWorldComponent.KEY.get(player.getWorld()).round();
        if (!Objects.equals(round, currentRound)) {
            clearState();
            round = currentRound;
        }
    }

    public void reset() {
        if (round == null && bodyCooldown == 0 && traces.isEmpty() && examinedBodies.isEmpty()) {
            return;
        }
        clearState();
        KEY.sync(player);
    }

    private void clearState() {
        round = null;
        bodyCooldown = 0;
        examinedBodies.clear();
        traces.clear();
    }

    @Override
    public void serverTick() {
        if (TimekeeperWorldComponent.KEY.get(player.getWorld()).isRewinding()) {
            return;
        }
        // 已离线的侦探在新回合上线时，旧世界批次的资料不能重新生效。
        if (round != null && (!Objects.equals(round, DetectiveWorldComponent.KEY.get(player.getWorld()).round())
                || !DetectiveTargeting.isActiveDetective(player))) {
            reset();
            return;
        }
        tickTimers();
    }

    @Override
    public void clientTick() {
        if (!TimekeeperWorldComponent.KEY.get(player.getWorld()).isRewinding()) {
            tickTimers();
        }
    }

    private void tickTimers() {
        if (bodyCooldown > 0) {
            bodyCooldown--;
        }
        // 保存剩余 tick，回溯与重新同步时以历史帧的剩余时长继续。
        traces.values().removeIf(trace -> trace.remainingTicks <= 1);
        traces.replaceAll((uuid, trace) -> new Trace(trace.bloody, trace.remainingTicks - 1));
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return player.equals(recipient);
    }

    @Override
    public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        NbtCompound tag = new NbtCompound();
        writeVisibleState(tag);
        buf.writeNbt(tag);
    }

    @Override
    public void applySyncPacket(RegistryByteBuf buf) {
        NbtCompound tag = buf.readNbt();
        readVisibleState(tag == null ? new NbtCompound() : tag);
    }

    private void writeVisibleState(NbtCompound tag) {
        tag.putInt("body_cooldown", bodyCooldown);
        NbtList visibleTraces = new NbtList();
        traces.forEach((target, trace) -> {
            NbtCompound entry = new NbtCompound();
            entry.putUuid("entity", target);
            entry.putBoolean("bloody", trace.bloody);
            entry.putInt("remaining", trace.remainingTicks);
            visibleTraces.add(entry);
        });
        tag.put("traces", visibleTraces);
    }

    private void readVisibleState(NbtCompound tag) {
        bodyCooldown = tag.getInt("body_cooldown");
        traces.clear();
        for (NbtElement element : tag.getList("traces", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) element;
            if (entry.containsUuid("entity") && entry.getInt("remaining") > 0) {
                traces.put(entry.getUuid("entity"), new Trace(entry.getBoolean("bloody"), entry.getInt("remaining")));
            }
        }
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        writeVisibleState(tag);
        if (round != null) {
            tag.putUuid("round", round);
        }
        NbtList examined = new NbtList();
        examinedBodies.forEach((body, killer) -> {
            NbtCompound entry = new NbtCompound();
            entry.putUuid("body", body);
            if (killer != null) {
                entry.putUuid("killer", killer);
            }
            examined.add(entry);
        });
        tag.put("examined", examined);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        readVisibleState(tag);
        round = tag.containsUuid("round") ? tag.getUuid("round") : null;
        examinedBodies.clear();
        for (NbtElement element : tag.getList("examined", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) element;
            if (entry.containsUuid("body")) {
                examinedBodies.put(entry.getUuid("body"), entry.containsUuid("killer") ? entry.getUuid("killer") : null);
            }
        }
    }

    public record Trace(boolean bloody, int remainingTicks) {}
}
