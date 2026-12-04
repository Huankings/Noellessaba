package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuEffects.Potion;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** 本人的技能选择、冷却和伏特收入进度，以及该玩家受到的皮卡丘效果。 */
public final class PikachuPlayerComponent implements AutoSyncedComponent, ServerTickingComponent {
    public static final ComponentKey<PikachuPlayerComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("pikachu"), PikachuPlayerComponent.class);

    private final PlayerEntity player;
    private final int[] cooldowns = new int[PikachuSkill.values().length];
    private final Map<AppliedEffect, Integer> effects = new LinkedHashMap<>();
    private PikachuSkill selected = PikachuSkill.ATTACK;
    private boolean assigned;
    private int incomeTicks;
    private @Nullable UUID matchId;
    private boolean hasRangeTarget;
    private boolean clientStunned;
    private long clientSyncTick;

    public PikachuPlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public PikachuSkill selected() { return selected; }
    public boolean hasRangeTarget() { return hasRangeTarget; }

    public int cooldown(PikachuSkill skill) {
        long elapsed = player.getWorld().isClient ? Math.max(0, player.getWorld().getTime() - clientSyncTick) : 0;
        return (int) Math.max(0, cooldowns[skill.ordinal()] - elapsed);
    }

    public boolean isStunned() {
        return player.getWorld().isClient ? clientStunned : hasEffect(PikachuSkill.STUN);
    }

    void prepare(ServerPlayerEntity player) {
        validateMatch(player);
        if (assigned) return;
        assigned = true;
        Arrays.fill(cooldowns, PikachuConstants.STARTING_COOLDOWN);
        KEY.sync(player);
    }

    void select(ServerPlayerEntity player, PikachuSkill skill) {
        prepare(player);
        if (selected == skill) return;
        selected = skill;
        hasRangeTarget = preview(player);
        KEY.sync(player);
    }

    void startCooldown(PikachuSkill skill) {
        cooldowns[skill.ordinal()] = skill.cooldown();
        KEY.sync(player);
    }

    void receive(ServerPlayerEntity caster, PikachuSkill skill, int ticks) {
        validateMatch((ServerPlayerEntity) player);
        boolean alreadyStunned = hasEffect(PikachuSkill.STUN);
        // 同一施法者再次命中刷新时长，不为同一目标、同一来源排多个结束事件。
        effects.put(new AppliedEffect(caster.getUuid(), skill), ticks);
        if (skill == PikachuSkill.STUN && !alreadyStunned) KEY.sync(player);
    }

    @Override
    public void serverTick() {
        if (!(player instanceof ServerPlayerEntity server) || TimekeeperSnapshotApi.isRewinding(server.getServerWorld())) return;
        boolean canSelect = PikachuAbility.canSelect(player);
        if (!canSelect && effects.isEmpty()) return;
        validateMatch(server);
        if (GameWorldComponent.KEY.get(player.getWorld()).getGameStatus() != GameWorldComponent.GameStatus.ACTIVE
                || !PikachuAbility.isLiving(player)) {
            clearEffects();
            return;
        }

        tickEffects(server);
        if (!canSelect) return;
        prepare(server);
        for (int index = 0; index < cooldowns.length; index++) {
            if (cooldowns[index] > 0) cooldowns[index]--;
        }
        if (++incomeTicks >= PikachuConstants.PASSIVE_INCOME_INTERVAL) {
            incomeTicks = 0;
            PikachuEconomyHandler.addVolt(server, PikachuConstants.PASSIVE_INCOME);
        }
        if (player.getWorld().getTime() % PikachuConstants.TARGET_PREVIEW_INTERVAL == 0) {
            boolean available = preview(server);
            if (hasRangeTarget != available) {
                hasRangeTarget = available;
                KEY.sync(player);
            }
        }
    }

    private void tickEffects(ServerPlayerEntity target) {
        if (effects.isEmpty()) return;
        boolean wasStunned = hasEffect(PikachuSkill.STUN);
        var iterator = effects.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            int remaining = entry.getValue() - 1;
            if (remaining > 0) {
                entry.setValue(remaining);
                continue;
            }
            AppliedEffect effect = entry.getKey();
            iterator.remove();
            // 到期只关闭这一来源的逻辑记录。原版发光自行计时，另一来源的发光仍然有效。
            if (effect.skill() != PikachuSkill.CHARGE) {
                PikachuReplay.effect(target, effect.caster(), effect.skill(), true);
            }
        }
        if (wasStunned && !hasEffect(PikachuSkill.STUN)) KEY.sync(player);
    }

    private boolean hasEffect(PikachuSkill skill) {
        return effects.keySet().stream().anyMatch(effect -> effect.skill() == skill);
    }

    private boolean preview(ServerPlayerEntity server) {
        return !PikachuAbility.isRecruited(server)
                && (selected == PikachuSkill.STUN || selected == PikachuSkill.SEEK)
                && PikachuAbility.hasRangeTarget(server, selected);
    }

    private void validateMatch(ServerPlayerEntity server) {
        // 玩家下线时不会收到世界的清理事件。用 Wathe 的对局 UUID 隔离持久化的旧局冷却和效果。
        GameRecordManager.MatchRecord match = GameRecordManager.getCurrentMatch();
        UUID current = match != null && match.getDimensionId().equals(server.getServerWorld().getRegistryKey().getValue())
                ? match.getMatchId() : null;
        if (Objects.equals(matchId, current)) return;
        clearAbility();
        clearEffects();
        matchId = current;
    }

    void clearAbility() {
        if (!assigned) return;
        assigned = false;
        selected = PikachuSkill.ATTACK;
        Arrays.fill(cooldowns, 0);
        incomeTicks = 0;
        hasRangeTarget = false;
        KEY.sync(player);
    }

    void clearEffects() {
        if (effects.isEmpty()) return;
        if (hasEffect(PikachuSkill.STUN)) {
            Potion.NAUSEA.clear(player);
            Potion.SLOWNESS.clear(player);
        }
        if (hasEffect(PikachuSkill.SEEK) || hasEffect(PikachuSkill.CHARGE)) Potion.GLOW.clear(player);
        effects.clear();
        KEY.sync(player);
    }

    /** 全量 NBT 用于存档和时停快照，网络只传本人看得见的选择、倒计时、条件和震慑位。 */
    @Override public boolean shouldSyncWith(ServerPlayerEntity recipient) { return player == recipient; }

    @Override
    public void writeSyncPacket(RegistryByteBuf buf, ServerPlayerEntity recipient) {
        buf.writeEnumConstant(selected);
        for (int cooldown : cooldowns) buf.writeVarInt(cooldown);
        buf.writeBoolean(preview(recipient));
        buf.writeBoolean(hasEffect(PikachuSkill.STUN));
    }

    @Override
    public void applySyncPacket(RegistryByteBuf buf) {
        selected = buf.readEnumConstant(PikachuSkill.class);
        for (int index = 0; index < cooldowns.length; index++) cooldowns[index] = buf.readVarInt();
        hasRangeTarget = buf.readBoolean();
        clientStunned = buf.readBoolean();
        clientSyncTick = player.getWorld().getTime();
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        tag.putBoolean("assigned", assigned);
        tag.putString("selected", selected.name());
        tag.putIntArray("cooldowns", cooldowns);
        tag.putInt("income_ticks", incomeTicks);
        if (matchId != null) tag.putUuid("match", matchId);
        NbtList savedEffects = new NbtList();
        for (var entry : effects.entrySet()) {
            NbtCompound saved = new NbtCompound();
            saved.putUuid("caster", entry.getKey().caster());
            saved.putString("skill", entry.getKey().skill().name());
            saved.putInt("ticks", entry.getValue());
            savedEffects.add(saved);
        }
        tag.put("effects", savedEffects);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        assigned = tag.getBoolean("assigned");
        PikachuSkill stored = skill(tag.getString("selected"));
        selected = stored == null ? PikachuSkill.ATTACK : stored;
        Arrays.fill(cooldowns, 0);
        int[] saved = tag.getIntArray("cooldowns");
        System.arraycopy(saved, 0, cooldowns, 0, Math.min(saved.length, cooldowns.length));
        incomeTicks = tag.getInt("income_ticks");
        matchId = tag.containsUuid("match") ? tag.getUuid("match") : null;
        hasRangeTarget = false;
        effects.clear();
        for (NbtElement entry : tag.getList("effects", NbtElement.COMPOUND_TYPE)) {
            if (!(entry instanceof NbtCompound effect) || !effect.containsUuid("caster")) continue;
            PikachuSkill source = skill(effect.getString("skill"));
            int ticks = effect.getInt("ticks");
            if (source != null && source != PikachuSkill.ATTACK && ticks > 0) {
                effects.put(new AppliedEffect(effect.getUuid("caster"), source), ticks);
            }
        }
    }

    private static @Nullable PikachuSkill skill(String name) {
        for (PikachuSkill skill : PikachuSkill.values()) {
            if (skill.name().equals(name)) return skill;
        }
        return null;
    }

    private record AppliedEffect(UUID caster, PikachuSkill skill) {}
}
