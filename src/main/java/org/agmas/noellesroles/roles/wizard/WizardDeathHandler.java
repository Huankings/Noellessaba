package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.death.DeathContext;
import dev.doctor4t.wathe.api.death.DeathDecision;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.index.WatheItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

public final class WizardDeathHandler {
    private WizardDeathHandler() {}

    public static void init() {
        DeathApi.registerEarlyInterceptor(NoellesRolesCore.id("wizard/revival_protection"),
                DeathApi.PRIORITY_REPEATED_DEATH_GUARD, context -> {
                    var victim = context.serverVictim();
                    if (victim == null) return DeathDecision.PASS;
                    WizardPlayerComponent state = WizardPlayerComponent.KEY.get(victim);
                    if (state.isPreparingRevival()) return DeathDecision.CANCEL;
                    return invulnerable(victim) && !GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(context.deathReason())
                            ? DeathDecision.CANCEL : DeathDecision.PASS;
                });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity player) || !invulnerable(player) || source.isOf(DamageTypes.OUT_OF_WORLD));

        // 此时代理死亡已经标记，普通护盾和免死也已经判断完，但 Wathe 还没生成尸体和掉落。
        DeathApi.registerAfterMarkedDead(NoellesRolesCore.id("wizard/prepare"), DeathApi.PRIORITY_REPLAY_CONTEXT - 1,
                WizardDeathHandler::prepare);
        DeathApi.registerBodySpawn(NoellesRolesCore.id("wizard/seal_corpse"), DeathApi.PRIORITY_POST_CONFIRMED_DEATH, context -> {
            ServerPlayerEntity victim = context.deathContext().serverVictim();
            if (victim == null || context.deathContext().isProxyDeath()) return;
            WizardPlayerComponent state = WizardPlayerComponent.KEY.get(victim);
            if (state.phase != WizardPlayerComponent.Phase.PREPARING) return;
            state.corpse = context.body().getUuid();
            WizardBodyComponent.setSealed(context.body(), true);
        });
        DeathApi.registerAfterAttempt(NoellesRolesCore.id("wizard/san_penalty"),
                DeathApi.PRIORITY_POST_CONFIRMED_DEATH + 1, context -> {
                    if (context.serverVictim() != null) {
                        WizardWorldComponent.KEY.get(context.serverVictim().getServerWorld()).applyFriendlyFirePenalty(context);
                    }
                });
        // Wathe 记录死亡、掉落、同步语音后再授予特殊旁观。其它确认击杀事件仍能读取原有死亡状态。
        DeathApi.registerAfterAttempt(NoellesRolesCore.id("wizard/finalize"),
                DeathApi.PRIORITY_FINAL_CLEANUP - 1, context -> {
                    ServerPlayerEntity victim = context.serverVictim();
                    if (victim == null || !context.markedDead() || context.isProxyDeath() || !context.completedDefaultFlow()) return;
                    WizardWorldComponent.KEY.get(victim.getServerWorld()).stopSpells(victim.getServerWorld(), victim.getUuid());
                    if (WizardPlayerComponent.KEY.get(victim).phase == WizardPlayerComponent.Phase.PREPARING) {
                        WizardMoment.enterWaiting(victim);
                    }
                });
    }

    private static boolean invulnerable(ServerPlayerEntity player) {
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        return state.isRevived() && state.phaseTicks > 0 && WizardSpells.isWizard(player);
    }

    private static void prepare(DeathContext context) {
        ServerPlayerEntity victim = context.serverVictim();
        if (victim == null || context.isProxyDeath() || !WizardSpells.isWizard(victim)
                || TimekeeperSnapshotApi.isRewinding(victim.getServerWorld())) return;
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(victim);
        if (state.isRevived()) WizardMoment.finish(victim, true);
        if (qualifies(victim, state, context)) {
            state.phase = WizardPlayerComponent.Phase.PREPARING;
            context.requireBody();
            context.retainItemOnDeath(ModItems.WAND);
            context.retainItemOnDeath(WatheItems.REVOLVER);
            return;
        }
        WizardMoment.dropFinalRevolver(victim);
    }

    private static boolean qualifies(ServerPlayerEntity victim, WizardPlayerComponent state, DeathContext context) {
        var world = victim.getServerWorld();
        var game = GameWorldComponent.KEY.get(world);
        if (state.phase != WizardPlayerComponent.Phase.READY || !context.victimAliveAtStart()
                || game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE
                || GameConstants.DeathReasons.FELL_OUT_OF_TRAIN.equals(context.deathReason())
                || !PlayerParticipationApi.countsForVictory(victim)
                || TimekeeperPlayerComponent.KEY.get(victim).isInTimeRift()
                || KillerQueenWorldComponent.KEY.get(world).isRecruited(victim.getUuid())) return false;

        int opponents = 0;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player == victim || !WizardSpells.isLiving(player) || !PlayerParticipationApi.countsForVictory(player)) continue;
            var role = game.getRole(player);
            if (role == null) continue;
            if (WizardSpells.innocent(role.getFaction())) return false;
            opponents++;
        }
        return opponents >= WizardConstants.MIN_OPPONENTS;
    }
}
