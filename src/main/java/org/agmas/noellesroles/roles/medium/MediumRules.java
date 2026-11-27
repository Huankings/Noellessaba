package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.api.death.DeathApi;
import dev.doctor4t.wathe.api.death.DeathDecision;
import dev.doctor4t.wathe.api.task.MoodTaskApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.noellesroles.modifiers.lovers.LoversPairComponent;
import org.agmas.noellesroles.registry.NoellesModifierRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterComponent;
import java.util.UUID;

/** 在每个公开 API 内判断临时身体权限，真实职业表永远保持原身份。 */
final class MediumRules {
    private MediumRules() {}

    static void init() {
        PlayerParticipationApi.register(new PlayerParticipationApi.Rule() {
            @Override public Role effectiveRole(World world, UUID id, Role assigned) {
                MediumSession session = find(world, id);
                return session != null && session.phase.attached() && session.soul.equals(id) ? WatheRoles.CIVILIAN : assigned;
            }
            @Override public boolean countsForVictory(PlayerEntity player) {
                MediumSession session = find(player);
                return session == null || !session.phase.attached() || !session.soul.equals(player.getUuid());
            }
            @Override public boolean canUseShop(PlayerEntity player) {
                MediumSession session = find(player);
                return session == null || !session.phase.attached() || (!watching(player) && !session.soul.equals(player.getUuid()));
            }
            @Override public boolean ticksMood(PlayerEntity player) { return !watching(player); }
            @Override public boolean canChangeCamera(ServerPlayerEntity player, net.minecraft.entity.Entity target) {
                if (!watching(player)) return true;
                MediumSession session = find(player);
                UUID controller = session.phase == MediumPhase.TRANSITION ? session.medium : session.soul;
                return target != null && controller.equals(target.getUuid());
            }
            @Override public ServerPlayerEntity taskBeneficiary(ServerPlayerEntity player) {
                MediumSession session = find(player);
                if (session == null || session.phase != MediumPhase.POSSESSED || !session.soul.equals(player.getUuid())) return player;
                ServerPlayerEntity owner = MediumManager.player(player.getServerWorld(), session.medium);
                return owner == null ? player : owner;
            }
        });
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(MediumRules::handleChatMessage);
        ServerMessageEvents.ALLOW_COMMAND_MESSAGE.register((message, source, params) ->
                source.getPlayer() == null || !MediumManager.blocksCommunication(source.getPlayer().getUuid()));
        TargetVisibilityApi.registerPlayerRule(NoellesRolesCore.id("medium_watcher"), MediumConstants.CLIENT_RULE_PRIORITY,
                context -> watching(context.target()) || (watching(context.viewer()) && context.action() != TargetVisibilityApi.Action.RENDER)
                        ? TargetVisibilityApi.Decision.DENY : TargetVisibilityApi.Decision.PASS);
        MoodTaskApi.registerAssignmentRule(NoellesRolesCore.id("medium_mirror_assignment"), MediumConstants.CLIENT_RULE_PRIORITY,
                context -> watching(context.player()) ? MoodTaskApi.AssignmentDecision.DENY : MoodTaskApi.AssignmentDecision.PASS);
        MoodTaskApi.registerCompletionRule(NoellesRolesCore.id("medium_mirror_completion"), MediumConstants.CLIENT_RULE_PRIORITY,
                context -> watching(context.player()) ? MoodTaskApi.CompletionDecision.DENY : MoodTaskApi.CompletionDecision.PASS);

        DeathApi.registerEarlyInterceptor(NoellesRolesCore.id("medium_transition_death"), DeathApi.PRIORITY_SPECIAL_SURVIVAL_PROTECTION,
                context -> {
                    MediumSession session = context.serverVictim() == null ? null : find(context.serverVictim());
                    // 过渡中的灵魂只是观察者。灵媒本人仍可以被合法的毒或连锁机制击杀。
                    return session != null && session.phase == MediumPhase.TRANSITION && session.soul.equals(context.victim().getUuid())
                            ? DeathDecision.CANCEL : DeathDecision.PASS;
                });
        DeathApi.registerBeforeAttempt(NoellesRolesCore.id("medium_body_pose_before_death"),
                DeathApi.PRIORITY_DEATH_PROCESS_STATE, context -> {
                    ServerPlayerEntity victim = context.serverVictim();
                    MediumSession session = victim == null ? null : find(victim);
                    if (session == null || !session.phase.attached()) return;
                    UUID controller = session.phase == MediumPhase.TRANSITION ? session.medium : session.soul;
                    if (controller.equals(victim.getUuid())) {
                        // 此时尚未被 Wathe 切为旁观，能完整记录致死瞬间的潜行、头部及身体姿态。
                        session.lastBodyPose = MediumBodyPose.capture(victim);
                    }
                });
        DeathApi.registerAfterMarkedDead(NoellesRolesCore.id("medium_confirmed_death"),
                DeathApi.PRIORITY_DEATH_PROCESS_STATE + MediumConstants.HOOK_PRIORITY_OFFSET, context -> {
                    ServerPlayerEntity victim = context.serverVictim();
                    MediumSession session = victim == null ? null : find(victim);
                    if (session == null) return;
                    ServerWorld world = victim.getServerWorld();
                    MediumManager.Round round = MediumManager.round(world);
                    if (session.medium.equals(victim.getUuid())) {
                        MediumManager.finish(world, round, session, MediumManager.End.MEDIUM_DEATH, victim,
                                MediumManager.player(world, session.soul));
                    } else if (session.phase == MediumPhase.POSSESSED) {
                        // 保留 Wathe 死亡回放和语音步骤，跳过尸体、物品掉落、加时和击杀奖励。
                        context.markProxyDeath();
                        MediumManager.finish(world, round, session, MediumManager.End.SOUL_DEATH,
                                MediumManager.player(world, session.medium), victim);
                    }
                });
    }

    private static boolean handleChatMessage(net.minecraft.network.message.SignedMessage message,
                                             ServerPlayerEntity sender,
                                             net.minecraft.network.message.MessageType.Parameters params) {
        boolean senderAttached = MediumManager.blocksCommunication(sender.getUuid());
        boolean hasAttachedRecipient = sender.getServer().getPlayerManager().getPlayerList().stream()
                .anyMatch(recipient -> MediumManager.blocksCommunication(recipient.getUuid()));
        if (!senderAttached && !hasAttachedRecipient) return true;

        // 允许事件只能整体放行或拦截；按存活边界手动转发，保留旁观者的观察权限。
        net.minecraft.network.message.SentMessage outgoing = net.minecraft.network.message.SentMessage.of(message);
        for (ServerPlayerEntity recipient : sender.getServer().getPlayerManager().getPlayerList()) {
            boolean recipientAttached = MediumManager.blocksCommunication(recipient.getUuid());
            boolean recipientOutOfGame = GameFunctions.isPlayerSpectatingOrCreative(recipient);
            if ((senderAttached && !recipientOutOfGame) || (recipientAttached && !recipientOutOfGame)) continue;
            outgoing.send(recipient, sender.shouldFilterMessagesSentTo(recipient), params);
        }
        return false;
    }

    static MediumSession find(World world, UUID id) {
        return world instanceof ServerWorld serverWorld ? MediumManager.session(serverWorld, id) : null;
    }

    static MediumSession find(PlayerEntity player) { return find(player.getWorld(), player.getUuid()); }

    static boolean watching(PlayerEntity player) {
        MediumSession session = find(player);
        if (session == null) return false;
        UUID id = player.getUuid();
        return (session.phase == MediumPhase.TRANSITION && session.soul.equals(id))
                || (session.phase == MediumPhase.POSSESSED && session.medium.equals(id));
    }

    static void detachOriginalAbilities(ServerWorld world, MediumSession session) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(world);
        LoversPairComponent lovers = LoversPairComponent.KEY.get(world);
        UUID partner = lovers.getPartnerOrFallback(session.soul, modifiers.getAllWithModifier(NoellesModifierRegistry.LOVERS));
        lovers.removePair(session.soul);
        modifiers.removeModifier(session.soul, NoellesModifierRegistry.LOVERS);
        if (partner != null) modifiers.removeModifier(partner, NoellesModifierRegistry.LOVERS);
        ShadowJesterComponent shadow = ShadowJesterComponent.KEY.get(world);
        if (shadow.contains(session.soul)) shadow.removePairKeepPendingDeaths();
        session.suspendedModifiers = modifiers.getModifiers(session.soul).stream().map(modifier -> modifier.identifier()).toList();
        // 拿掉生效表上的词条，防止现存扩展仅查 Harpy 组件就触发原职业被动。
        modifiers.clearModifiers(session.soul);
        modifiers.sync();
    }

    static void restoreOriginalModifiers(ServerWorld world, MediumSession session) {
        WorldModifierComponent modifiers = WorldModifierComponent.KEY.get(world);
        boolean changed = false;
        for (var modifier : HMLModifiers.MODIFIERS) {
            if (session.suspendedModifiers.contains(modifier.identifier())) changed |= modifiers.addModifier(session.soul, modifier);
        }
        if (changed) modifiers.sync();
    }

    static void clearMirrorPoison(ServerPlayerEntity player) {
        MediumBody.restore(player, PlayerPoisonComponent.KEY, new NbtCompound());
    }

    static boolean sameMoodTasks(NbtCompound current, NbtCompound previous) {
        if (previous == null) return false;
        NbtList left = current.getList("tasks", NbtList.COMPOUND_TYPE);
        NbtList right = previous.getList("tasks", NbtList.COMPOUND_TYPE);
        if (left.size() != right.size()) return false;
        // 同一任务的计时会每刻改变，列表结构变化才要求立刻补包。
        for (int i = 0; i < left.size(); i++) {
            if (!left.getCompound(i).getString("id").equals(right.getCompound(i).getString("id"))) return false;
        }
        return true;
    }
}
