package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.PlayerLifeStateApi;
import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.task.MoodTaskApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.api.win.VictoryApi;
import dev.doctor4t.wathe.cca.GameTimeComponent;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import dev.doctor4t.wathe.cca.PlayerLifeStateComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperRewindListener;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import static org.agmas.noellesroles.roles.wizard.WizardPlayerComponent.Phase;

/** 假死、尸镜、胜负延迟、魔法少女复活和时停回溯恢复。 */
public final class WizardMoment {
    private WizardMoment() {}

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(WizardMoment::tickWorld);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
            if (state.isWaiting()) cancelWaiting(player, true);
            WizardWorldComponent effects = WizardWorldComponent.KEY.get(player.getServerWorld());
            effects.stopSpells(player.getServerWorld(), player.getUuid());
            if (state.isRevived()) effects.setMusic(player.getUuid(), false);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
            if (state.isWaiting()) cancelWaiting(player, true);
            if (state.isRevived() && WizardSpells.isWizard(player)
                    && GameWorldComponent.KEY.get(player.getWorld()).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE) {
                WizardWorldComponent.KEY.get(player.getServerWorld()).setMusic(player.getUuid(), true);
            }
        });
        GameEvents.ON_FINISH_INITIALIZE.register((world, game) -> {
            if (world instanceof ServerWorld server) {
                for (ServerPlayerEntity player : server.getPlayers()) {
                    if (WizardSpells.isWizard(player)) WizardPlayerComponent.KEY.get(player).captureStart(player);
                }
            }
        });

        PlayerParticipationApi.register(new PlayerParticipationApi.Rule() {
            @Override public boolean countsForVictory(PlayerEntity player) { return !waiting(player); }
            @Override public boolean canUseShop(PlayerEntity player) { return !waiting(player); }
            @Override public boolean ticksMood(PlayerEntity player) { return !waiting(player); }
            @Override public boolean canChangeCamera(ServerPlayerEntity player, Entity target) { return !waiting(player); }
        });
        MoodTaskApi.registerAssignmentRule(NoellesRolesCore.id("wizard/fake_death"), WizardConstants.RULE_PRIORITY,
                context -> waiting(context.player()) ? MoodTaskApi.AssignmentDecision.DENY : MoodTaskApi.AssignmentDecision.PASS);
        MoodTaskApi.registerCompletionRule(NoellesRolesCore.id("wizard/fake_death"), WizardConstants.RULE_PRIORITY,
                context -> waiting(context.player()) ? MoodTaskApi.CompletionDecision.DENY : MoodTaskApi.CompletionDecision.PASS);
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> !waiting(sender));

        // 尸体继续被渲染和选中，故原生验尸、旁观信息及职业准心都能读取正常死亡快照。
        TargetVisibilityApi.registerBodyRule(NoellesRolesCore.id("wizard/sealed_body"), WizardConstants.RULE_PRIORITY,
                context -> WizardBodyComponent.isSealed(context.body())
                        && (context.action() == TargetVisibilityApi.Action.INTERACT || context.action() == TargetVisibilityApi.Action.ATTACK)
                        ? TargetVisibilityApi.Decision.DENY : TargetVisibilityApi.Decision.PASS);
        TargetVisibilityApi.registerPlayerRule(NoellesRolesCore.id("wizard/fake_death_body"), WizardConstants.RULE_PRIORITY,
                context -> waiting(context.target()) ? TargetVisibilityApi.Decision.DENY : TargetVisibilityApi.Decision.PASS);

        // 独立胜利规则先判断。这里仅阻拦假死等待带来的普通阵营抢先结算。
        VictoryApi.registerRule(NoellesRolesCore.id("wizard/pending_revival"), VictoryApi.DEFAULT_PRIORITY - WizardConstants.RULE_PRIORITY,
                context -> delaysVanillaVictory(context.world(), context.vanillaWinStatus())
                        ? VictoryApi.VictoryResult.keepRunning() : VictoryApi.VictoryResult.pass());
        TimekeeperSnapshotApi.registerRewindListener(NoellesRolesCore.id("wizard_reconcile"), 0, new TimekeeperRewindListener() {
            @Override public void onRewindStarted(ServerWorld world, Set<UUID> protectedPlayers) {
                WizardWorldComponent.KEY.get(world).preserveProtected(world, protectedPlayers);
            }

            @Override public void onRewindFinished(ServerWorld world) {
                WizardWorldComponent effects = WizardWorldComponent.KEY.get(world);
                effects.restoreProtected(world);
                for (ServerPlayerEntity player : world.getPlayers()) {
                    if (waiting(player)) lockCamera(player);
                    else if (player.getCameraEntity() instanceof PlayerBodyEntity body && WizardBodyComponent.isSealed(body)) {
                        player.setCameraEntity(player);
                    }
                }
                effects.reconcileMusic(world);
                effects.resendVisuals(world);
            }

            @Override public void onRewindReset(ServerWorld world) {
                WizardWorldComponent.KEY.get(world).clearProtected();
            }
        });
    }

    public static boolean delaysVanillaVictory(ServerWorld world, GameFunctions.WinStatus status) {
        return (status == GameFunctions.WinStatus.KILLERS || status == GameFunctions.WinStatus.PASSENGERS)
                && GameTimeComponent.KEY.get(world).hasTime()
                && world.getPlayers(player -> waiting(player) && WizardSpells.isWizard(player)).stream().findAny().isPresent();
    }

    private static boolean waiting(PlayerEntity player) {
        return player != null && WizardPlayerComponent.KEY.get(player).isWaiting();
    }

    public static void onRoleAssigned(PlayerEntity player, Role role) {
        if (!(player instanceof ServerPlayerEntity serverPlayer)) return;
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (role != NoellesRoleRegistry.WIZARD) {
            if (state.isWaiting()) cancelWaiting(serverPlayer, false);
            if (state.isRevived()) finish(serverPlayer, false);
            return;
        }
        if (state.roundStart == null) {
            state.captureStart(serverPlayer);
            PlayerShopComponent.KEY.get(player).setCurrencyAmount(WizardConstants.MANA, WizardConstants.STARTING_MANA);
        }
        if (WizardSpells.findWand(player).isEmpty() && !KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid())) {
            player.giveItemStack(ModItems.WAND.getDefaultStack());
        }
    }

    static void enterWaiting(ServerPlayerEntity player) {
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (body(player) == null) {
            // 生成失败仍完成正常死亡。没有尸体时不留下无镜头的胜负阻拦。
            state.phase = Phase.SPENT;
            dropFinalRevolver(player);
            state.sync();
            return;
        }
        state.phase = Phase.WAITING;
        state.phaseTicks = WizardConstants.MUSIC_DELAY;
        // 时间狭缝入口已为此死亡让位。这里保留 Wathe 刚分配的死亡语音，直到复活才退出。
        PlayerLifeStateApi.changeGameModeAsGameplayAlive(player, GameMode.SPECTATOR);
        PlayerLifeStateApi.setForensicallyDead(player, true);
        player.stopUsingItem();
        lockCamera(player);
        state.sync();
        WizardReplay.record(player.getServerWorld(), WizardReplay.Event.FAKE_DEATH, player, null);
    }

    private static PlayerBodyEntity body(ServerPlayerEntity player) {
        var bodyId = WizardPlayerComponent.KEY.get(player).corpse;
        return bodyId != null && player.getServerWorld().getEntity(bodyId) instanceof PlayerBodyEntity body
                && !body.isRemoved() ? body : null;
    }

    /** 每次恢复都按实际尸体 GUID 找到镜头，回溯重建实体后也能重新绑定。 */
    private static void lockCamera(ServerPlayerEntity player) {
        PlayerBodyEntity corpse = body(player);
        if (corpse != null && player.getCameraEntity() != corpse) player.setCameraEntity(corpse);
    }

    private static void tickWorld(ServerWorld world) {
        if (TimekeeperSnapshotApi.isRewinding(world)
                || GameWorldComponent.KEY.get(world).getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        WizardWorldComponent.KEY.get(world).tick(world);
        for (ServerPlayerEntity player : world.getPlayers()) {
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
            state.checkBlindness();
            if (WizardSpells.isWizard(player) || WizardSpells.isDebug(player)) state.tickCooldowns();
            if (state.isWaiting()) {
                if (!WizardSpells.isWizard(player) || body(player) == null) {
                    cancelWaiting(player, true);
                    continue;
                }
                lockCamera(player);
                if (--state.phaseTicks <= 0) {
                    if (state.phase == Phase.WAITING) {
                        state.phase = Phase.MUSIC;
                        state.phaseTicks = WizardConstants.REVIVE_AFTER_MUSIC;
                        WizardWorldComponent.KEY.get(world).setMusic(player.getUuid(), true);
                        state.sync();
                    } else {
                        revive(player);
                    }
                }
                continue;
            }
            if (state.isRevived()) {
                if (!WizardSpells.isWizard(player)) finish(player, false);
                else if (state.phaseTicks > 0) state.phaseTicks--;
            }
            if (WizardSpells.isLiving(player) && WizardSpells.isWizard(player)
                    && !KillerQueenWorldComponent.KEY.get(world).isRecruited(player.getUuid())
                    && PlayerParticipationApi.canUseShop(player) && ++state.manaTicks >= WizardConstants.MANA_PERIOD) {
                state.manaTicks = 0;
                PlayerShopComponent.KEY.get(player).addCurrencyAmount(WizardConstants.MANA, WizardConstants.PASSIVE_MANA);
            }
        }
    }

    private static void revive(ServerPlayerEntity player) {
        ServerWorld current = player.getServerWorld();
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        PlayerBodyEntity corpse = body(player);
        if (corpse == null) {
            cancelWaiting(player, true);
            return;
        }
        // 记录的是开局真实落点，可以区分多人共用一个房间时的不同出生坐标。
        Identifier saved = state.startDimension == null ? null : Identifier.tryParse(state.startDimension);
        ServerWorld startWorld = saved == null ? null : player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, saved));
        Vec3d start = state.roundStart;
        float yaw = state.startYaw;
        float pitch = state.startPitch;
        if (startWorld == null || start == null) {
            startWorld = current;
            var fallback = MapVariablesWorldComponent.KEY.get(current).getSpawnPos();
            start = fallback.pos;
            yaw = fallback.yaw;
            pitch = fallback.pitch;
        }

        player.setCameraEntity(player);
        var rift = TimekeeperPlayerComponent.KEY.get(player);
        if (rift.isInTimeRift()) rift.clearTimeRiftForRevival();
        else TrainVoicePlugin.resetPlayer(player.getUuid());
        PlayerLifeStateApi.clearAliveOverride(player);
        PlayerLifeStateApi.setForensicallyDead(player, false);
        PlayerLifeStateComponent.KEY.get(player).setRoundDead(false);
        player.changeGameMode(GameMode.ADVENTURE);
        startWorld.getChunk(BlockPos.ofFloored(start));
        player.teleport(startWorld, start.x, start.y, start.z, Collections.emptySet(), yaw, pitch);
        player.setVelocity(Vec3d.ZERO);
        player.fallDistance = 0.0F;
        corpse.discard();
        state.corpse = null;
        if (state.needsReplacementWand && WizardSpells.findWand(player).isEmpty()) player.giveItemStack(ModItems.WAND.getDefaultStack());
        state.needsReplacementWand = false;
        // 复活成功时清空五种魔杖冷却，与复活阶段在本次状态更新末尾统一同步。
        state.resetCooldowns();
        state.phase = Phase.REVIVED;
        state.phaseTicks = WizardConstants.INVULNERABLE_TIME;
        // 假死复活成功后额外发放一根 Wathe 撬棍，背包已满时掉落在复活点。
        player.getInventory().offerOrDrop(WatheItems.CROWBAR.getDefaultStack());
        PlayerMoodComponent.KEY.get(player).setMood(1.0F);
        PlayerStaminaApi.fillStamina(player);
        player.setHealth(player.getMaxHealth());
        startWorld.sendEntityStatus(player, EntityStatuses.USE_TOTEM_OF_UNDYING);
        state.sync();
        WizardReplay.record(startWorld, WizardReplay.Event.REVIVED, player, null);
    }

    public static void recruited(ServerPlayerEntity player) {
        if (!WizardSpells.isWizard(player)) return;
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        state.needsReplacementWand = true;
        WizardWorldComponent.KEY.get(player.getWorld()).stopSpells(player.getServerWorld(), player.getUuid());
        // 招募限制下一次绝境的触发并收走魔杖，已经触发的时刻保留到死亡或职业退场。
        removeWands(player);
        if (!player.getInventory().contains(stack -> stack.isOf(WatheItems.REVOLVER))) {
            player.dropItem(WatheItems.REVOLVER.getDefaultStack(), true, false);
        }
        state.sync();
    }

    private static void removeWands(ServerPlayerEntity player) {
        player.stopUsingItem();
        for (int index = 0; index < player.getInventory().size(); index++) {
            if (player.getInventory().getStack(index).isOf(ModItems.WAND)) {
                player.getInventory().setStack(index, ItemStack.EMPTY);
            }
        }
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
    }

    static void dropFinalRevolver(ServerPlayerEntity player) {
        removeWands(player);
        // Wathe 原本会掉落随身的左轮。只在没有随身左轮时生成职业替代掉落。
        if (!player.getInventory().contains(stack -> stack.isOf(WatheItems.REVOLVER))) {
            player.dropItem(WatheItems.REVOLVER.getDefaultStack(), true, false);
        }
    }

    private static void cancelWaiting(ServerPlayerEntity player, boolean finalizeDeath) {
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (!state.isPreparingRevival()) return;
        PlayerBodyEntity corpse = body(player);
        if (corpse != null) WizardBodyComponent.setSealed(corpse, false);
        player.setCameraEntity(player);
        PlayerLifeStateApi.clearAliveOverride(player);
        PlayerLifeStateApi.setForensicallyDead(player, false);
        if (finalizeDeath) {
            dropFinalRevolver(player);
            // 假死期间保留的随身左轮，取消复活后也应按普通死亡从背包掉出。
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                ItemStack stack = player.getInventory().getStack(slot);
                if (!stack.isOf(WatheItems.REVOLVER)) continue;
                player.dropItem(stack.copy(), true, false);
                player.getInventory().setStack(slot, ItemStack.EMPTY);
            }
            player.getInventory().markDirty();
            player.currentScreenHandler.sendContentUpdates();
        }
        state.corpse = null;
        finish(player, false);
    }

    static void finish(ServerPlayerEntity player, boolean replay) {
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (replay && state.isRevived()) WizardReplay.record(player.getServerWorld(), WizardReplay.Event.MOMENT_END, player, null);
        state.phase = Phase.SPENT;
        state.phaseTicks = 0;
        WizardWorldComponent.KEY.get(player.getWorld()).setMusic(player.getUuid(), false);
        state.sync();
    }

    public static void resetPlayer(ServerPlayerEntity player) {
        cancelWaiting(player, false);
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (state.music()) WizardWorldComponent.KEY.get(player.getWorld()).setMusic(player.getUuid(), false);
        state.reset();
    }

    public static void resetWorld(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers()) resetPlayer(player);
        WizardWorldComponent effects = WizardWorldComponent.KEY.get(world);
        effects.reset();
    }
}
