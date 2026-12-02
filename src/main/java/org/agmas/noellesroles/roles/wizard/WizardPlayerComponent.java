package org.agmas.noellesroles.roles.wizard;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

import java.util.Arrays;
import java.util.UUID;

/** 施法冷却、假死与正常复活共用一个时间线。本人读取倒计时，全场音乐由世界组件单独同步。 */
public final class WizardPlayerComponent implements AutoSyncedComponent {
    public static final ComponentKey<WizardPlayerComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("wizard"), WizardPlayerComponent.class);

    enum Phase { READY, PREPARING, WAITING, MUSIC, REVIVED, SPENT }

    final PlayerEntity player;
    private final int[] cooldowns = new int[WizardMode.values().length];
    private long clientCooldownAnchor;
    Phase phase = Phase.READY;
    int phaseTicks;
    int manaTicks;
    UUID corpse;
    Vec3d roundStart;
    String startDimension;
    float startYaw;
    float startPitch;
    boolean needsReplacementWand;
    private boolean ownsBlindness;

    public WizardPlayerComponent(PlayerEntity player) {
        this.player = player;
    }

    public boolean isRevived() { return phase == Phase.REVIVED; }

    public boolean isWaiting() { return phase == Phase.WAITING || phase == Phase.MUSIC; }

    public boolean isPreparingRevival() { return phase == Phase.PREPARING || isWaiting(); }

    boolean music() { return phase == Phase.MUSIC || phase == Phase.REVIVED; }

    public int cooldown(WizardMode mode) {
        long elapsed = player.getWorld().isClient ? Math.max(0, player.getWorld().getTime() - clientCooldownAnchor) : 0;
        return (int) Math.max(0, cooldowns[mode.ordinal()] - elapsed);
    }

    void tickCooldowns() {
        for (int index = 0; index < cooldowns.length; index++) {
            if (cooldowns[index] > 0) cooldowns[index]--;
        }
    }

    void setCooldown(WizardMode mode, int ticks) {
        cooldowns[mode.ordinal()] = ticks;
        sync();
    }

    public void clearCooldowns() {
        if (Arrays.stream(cooldowns).noneMatch(ticks -> ticks > 0)) return;
        resetCooldowns();
        sync();
    }

    /** 清空所有魔杖模式的冷却，由调用方与同次状态变更一起同步。 */
    void resetCooldowns() {
        Arrays.fill(cooldowns, 0);
    }

    void captureStart(ServerPlayerEntity serverPlayer) {
        roundStart = serverPlayer.getPos();
        startYaw = serverPlayer.getYaw();
        startPitch = serverPlayer.getPitch();
        startDimension = serverPlayer.getServerWorld().getRegistryKey().getValue().toString();
    }

    /** 驱魔使用自己的短失明签名。其它失明已存在时不覆盖，起跑也不会错误豁免。 */
    public boolean ownsBlindness(StatusEffectInstance effect) {
        return ownsBlindness && !effect.isAmbient() && !effect.shouldShowParticles() && effect.shouldShowIcon()
                && effect.getAmplifier() == 0 && effect.getDuration() > 0
                && effect.getDuration() <= WizardConstants.BLIND_TAIL;
    }

    void refreshBlindness() {
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.BLINDNESS);
        if (current != null && !ownsBlindness(current)) return;
        if (current != null && current.getDuration() > WizardConstants.BLIND_TAIL - WizardConstants.EFFECT_REFRESH) return;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS,
                WizardConstants.BLIND_TAIL, 0, false, false, true));
        if (!ownsBlindness) {
            ownsBlindness = true;
            sync();
        }
    }

    void checkBlindness() {
        if (!ownsBlindness) return;
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.BLINDNESS);
        if (current == null || !ownsBlindness(current)) {
            ownsBlindness = false;
            sync();
        }
    }

    void reset() {
        if (phase == Phase.READY && roundStart == null && manaTicks == 0 && !needsReplacementWand
                && !ownsBlindness && Arrays.stream(cooldowns).noneMatch(ticks -> ticks > 0)) return;
        StatusEffectInstance current = player.getStatusEffect(StatusEffects.BLINDNESS);
        if (current != null && ownsBlindness(current)) player.removeStatusEffect(StatusEffects.BLINDNESS);
        ownsBlindness = false;
        phase = Phase.READY;
        phaseTicks = 0;
        manaTicks = 0;
        corpse = null;
        roundStart = null;
        startDimension = null;
        needsReplacementWand = false;
        resetCooldowns();
        sync();
    }

    void sync() {
        if (!player.getWorld().isClient && !TimekeeperSnapshotApi.isRewinding((ServerWorld) player.getWorld())) {
            KEY.sync(player);
        }
    }

    @Override public boolean shouldSyncWith(ServerPlayerEntity recipient) { return player == recipient; }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        tag.putInt("phase", phase.ordinal());
        tag.putInt("phase_ticks", phaseTicks);
        tag.putInt("mana_ticks", manaTicks);
        tag.putIntArray("cooldowns", cooldowns);
        tag.putBoolean("blind", ownsBlindness);
        tag.putBoolean("replacement", needsReplacementWand);
        if (corpse != null) tag.putUuid("corpse", corpse);
        if (roundStart != null && startDimension != null) {
            tag.putString("dimension", startDimension);
            tag.putDouble("start_x", roundStart.x);
            tag.putDouble("start_y", roundStart.y);
            tag.putDouble("start_z", roundStart.z);
            tag.putFloat("start_yaw", startYaw);
            tag.putFloat("start_pitch", startPitch);
        }
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registry) {
        int stage = tag.getInt("phase");
        Phase[] phases = Phase.values();
        phase = stage >= 0 && stage < phases.length ? phases[stage] : Phase.READY;
        phaseTicks = tag.getInt("phase_ticks");
        manaTicks = tag.getInt("mana_ticks");
        int[] saved = tag.getIntArray("cooldowns");
        Arrays.fill(cooldowns, 0);
        System.arraycopy(saved, 0, cooldowns, 0, Math.min(cooldowns.length, saved.length));
        if (player.getWorld().isClient) clientCooldownAnchor = player.getWorld().getTime();
        ownsBlindness = tag.getBoolean("blind");
        needsReplacementWand = tag.getBoolean("replacement");
        corpse = tag.containsUuid("corpse") ? tag.getUuid("corpse") : null;
        startDimension = tag.contains("dimension") ? tag.getString("dimension") : null;
        roundStart = startDimension == null ? null : new Vec3d(tag.getDouble("start_x"), tag.getDouble("start_y"), tag.getDouble("start_z"));
        startYaw = tag.getFloat("start_yaw");
        startPitch = tag.getFloat("start_pitch");
    }
}
