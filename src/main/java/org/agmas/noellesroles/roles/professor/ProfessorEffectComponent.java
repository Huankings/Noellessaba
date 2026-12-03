package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** 每种持续试剂独立计时。施加者只用 UUID 保存，离线或死亡时不会停止其他玩家的效果。 */
public final class ProfessorEffectComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<ProfessorEffectComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("professor_effects"), ProfessorEffectComponent.class);

    private final PlayerEntity player;
    private final EnumMap<ProfessorReagent, Effect> effects = new EnumMap<>(ProfessorReagent.class);
    private long nextOrder;

    public ProfessorEffectComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean has(ProfessorReagent reagent) {
        return effects.containsKey(reagent);
    }

    public @Nullable ProfessorReagent latest() {
        long order = -1;
        ProfessorReagent latest = null;
        for (var entry : effects.entrySet()) {
            if (entry.getValue().order > order) {
                order = entry.getValue().order;
                latest = entry.getKey();
            }
        }
        return latest;
    }

    /** 同种试剂刷新，替换施加者和时长。不同种类按各自计时。 */
    void apply(ProfessorReagent reagent, UUID actor, boolean professor) {
        effects.put(reagent, new Effect(reagent.ticks(), nextOrder++, actor, professor));
        reconcileInvisibility();
        sync();
    }

    public void clear() {
        boolean changed = !effects.isEmpty();
        effects.clear();
        nextOrder = 0;
        reconcileInvisibility();
        if (changed) sync();
    }

    public void sync() {
        KEY.sync(player);
    }

    /** 组件 NBT 由时停和灵媒恢复，隐身药效实体状态只由服务端按当前组件重建。 */
    public void reconcileInvisibility() {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            ProfessorInvisibility.setActive(serverPlayer, has(ProfessorReagent.INVISIBILITY));
        }
    }

    @Override
    public void serverTick() {
        if (!(player instanceof ServerPlayerEntity target) || TimekeeperSnapshotApi.isRewinding(target.getServerWorld())) return;
        if (!ProfessorFeeding.isActiveRound(player) || !ProfessorFeeding.isLivingTarget(player)) {
            if (!effects.isEmpty()) clear();
            return;
        }
        if (effects.isEmpty()) return;

        boolean changed = false;
        boolean doorExpired = false;
        for (Iterator<Map.Entry<ProfessorReagent, Effect>> iterator = effects.entrySet().iterator(); iterator.hasNext();) {
            var entry = iterator.next();
            ProfessorReagent reagent = entry.getKey();
            Effect effect = entry.getValue();
            if (--effect.ticks > 0) continue;
            iterator.remove();
            changed = true;
            doorExpired |= reagent == ProfessorReagent.DOOR;
            if (effect.professor) ProfessorReplay.expired(target, effect.actor, reagent);
        }

        reconcileInvisibility();
        if (doorExpired) ProfessorDoorHandler.moveOutOfDoor(target);
        if (changed) sync();
    }

    /** 对远端只发显示所需的效果摘要，施加者和剩余计时保留在服务端存档中。 */
    @Override
    public void writeSyncPacket(RegistryByteBuf buffer, ServerPlayerEntity recipient) {
        boolean ownState = player.getUuid().equals(recipient.getUuid());
        boolean professor = GameFunctions.isPlayerAliveAndSurvival(recipient)
                && GameWorldComponent.KEY.get(recipient.getWorld()).isRole(recipient, NoellesRoleRegistry.PROFESSOR);
        int mask = has(ProfessorReagent.INVISIBILITY) ? 1 << ProfessorReagent.INVISIBILITY.ordinal() : 0;
        if (ownState || professor) {
            for (ProfessorReagent reagent : effects.keySet()) mask |= 1 << reagent.ordinal();
        }
        buffer.writeVarInt(mask);
        ProfessorReagent latest = professor ? latest() : null;
        buffer.writeVarInt(latest == null ? -1 : latest.ordinal());
    }

    @Override
    public void applySyncPacket(RegistryByteBuf buffer) {
        effects.clear();
        int mask = buffer.readVarInt();
        int latest = buffer.readVarInt();
        for (ProfessorReagent reagent : ProfessorReagent.values()) {
            if ((mask & (1 << reagent.ordinal())) != 0) {
                effects.put(reagent, new Effect(0, reagent.ordinal() == latest ? 1 : 0, null, false));
            }
        }
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        effects.clear();
        nextOrder = tag.getLong("order");
        for (ProfessorReagent reagent : ProfessorReagent.values()) {
            NbtCompound stored = tag.getCompound(reagent.id());
            int ticks = stored.getInt("ticks");
            if (ticks > 0 && stored.containsUuid("actor")) {
                effects.put(reagent, new Effect(ticks, stored.getLong("order"), stored.getUuid("actor"), stored.getBoolean("professor")));
            }
        }
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        tag.putLong("order", nextOrder);
        effects.forEach((reagent, effect) -> {
            if (effect.actor == null) return; // 客户端摘要不包含可持久化的施加者。
            NbtCompound stored = new NbtCompound();
            stored.putInt("ticks", effect.ticks);
            stored.putLong("order", effect.order);
            stored.putUuid("actor", effect.actor);
            stored.putBoolean("professor", effect.professor);
            tag.put(reagent.id(), stored);
        });
    }

    private static final class Effect {
        private int ticks;
        private final long order;
        private final UUID actor;
        private final boolean professor;

        Effect(int ticks, long order, UUID actor, boolean professor) {
            this.ticks = ticks;
            this.order = order;
            this.actor = actor;
            this.professor = professor;
        }
    }
}
