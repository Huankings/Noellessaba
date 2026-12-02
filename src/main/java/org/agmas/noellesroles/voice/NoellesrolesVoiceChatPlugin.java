package org.agmas.noellesroles.voice;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.events.EntitySoundPacketEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.LocationalSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.SoundPacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.VoiceDistanceEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;
import de.maxhenkel.voicechat.api.packets.EntitySoundPacket;
import de.maxhenkel.voicechat.api.packets.StaticSoundPacket;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import org.agmas.noellesroles.roles.controller.ControlledPlayerComponent;
import org.agmas.noellesroles.roles.convener.ConvenerCommunicationHelper;
import org.agmas.noellesroles.roles.jason.JasonAbilityRules;
import org.agmas.noellesroles.roles.jason.JasonCommunicationManager;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenCommunicationHelper;
import org.agmas.noellesroles.roles.jason.JasonConstants;
import org.agmas.noellesroles.roles.kidnapper.KidnapperComponent;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityCommunicationHelper;
import org.agmas.noellesroles.roles.muzzler.SilencePlayerComponent;
import org.agmas.noellesroles.roles.muzzler.MuzzlerCommunicationHandler;
import org.agmas.noellesroles.roles.operator.OperatorCommunicationManager;
import org.agmas.noellesroles.roles.operator.OperatorPlayerComponent;
import org.agmas.noellesroles.roles.morphling.MorphlingReagentService;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistCommunicationManager;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistHostComponent;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistManager;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistPlayerComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

public class NoellesrolesVoiceChatPlugin implements VoicechatPlugin {
    public static final UUID KILLER_GROUP_ID = UUID.nameUUIDFromBytes((NoellesRolesCore.MOD_ID + ":hacker_killer_group").getBytes(StandardCharsets.UTF_8));
    public static Group KILLER_GROUP;

    @Override
    public String getPluginId() {
        return NoellesRolesCore.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        VoicechatPlugin.super.initialize(api);
    }

    public static void addKillerGroup(UUID player) {
        if (TrainVoicePlugin.isVoiceChatMissing()) {
            return;
        }
        VoicechatConnection connection = TrainVoicePlugin.SERVER_API.getConnectionOf(player);
        if (connection == null) {
            return;
        }

        /*
         * 手机语音组是黑客职业的私有频道。
         * 只在第一次有人切入时创建隐藏持久组，后续玩家复用同一个 group。
         */
        if (KILLER_GROUP == null) {
            KILLER_GROUP = TrainVoicePlugin.SERVER_API.groupBuilder()
                    .setHidden(true)
                    .setId(KILLER_GROUP_ID)
                    .setName("Killer Group")
                    .setPersistent(true)
                    .setType(Group.Type.OPEN)
                    .build();
        }
        if (KILLER_GROUP != null) {
            connection.setGroup(KILLER_GROUP);
        }
    }

    public void paranoidEvent(MicrophonePacketEvent event) {
        VoicechatServerApi api = event.getVoicechat();
        ServerPlayerEntity spectator = resolveServerPlayer(event.getSenderConnection());

        if (spectator == null) {
            return;
        }

        /*
         * 时停者时间狭缝 / 回溯播放隔离的是“说话”和“听话”两端。
         * 麦克风事件负责拦住发送者，后面的 shouldBlockVoiceBetween 再拦住接收者。
         */
        if (TimekeeperWorldComponent.KEY.get(spectator.getServerWorld()).shouldBlockCommunication(spectator)) {
            event.cancel();
            return;
        }

        // 新增：被控制者不能说话
        ControlledPlayerComponent controlledComp = ControlledPlayerComponent.KEY.get(spectator);
        if (controlledComp.isControlled) {
            event.cancel();
            return;
        }

        /*
         * 绑匪迷药控制期间，目标处于“黑屏且无法主动行动”的状态；
         * 语音也要在同一入口拦截，否则玩家仍能通过语音报点破坏迷药效果。
         */
        if (KidnapperComponent.KEY.get(spectator).controlTicks > 0
                && GameFunctions.isPlayerAliveAndSurvival(spectator)) {
            event.cancel();
            return;
        }

        /*
         * 静语者胶带会封住受害者的嘴。
         * 这里只拦截仍在对局中存活的玩家：死亡旁观后的语音可继续交给 Wathe/VoiceChat 自己的规则处理。
         */
        if (SilencePlayerComponent.KEY.get(spectator).isSilenced()
                && GameFunctions.isPlayerAliveAndSurvival(spectator)) {
            event.cancel();
            return;
        }

        if (MorphlingReagentService.isActivelyReagentDisguised(spectator)) {
            /*
             * 变形试剂伪装期间，伪装者自己的真实声音不能继续按本体播给活人。
             * 但非存活玩家是观察视角，应该仍能听到真实声音，所以先手动补发给局外观众，
             * 再取消原始 proximity voice，避免活人听到“外观像 B、声音却从 A 本体发出”的穿帮语音。
             */
            event.cancel();
            relayDisguisedPlayerRealVoiceToOutOfGame(api, event, spectator);
            return;
        }

        /*
         * 灵术师附身时，需要把自己的语音“改从宿主身上发出”。
         *
         * 这里直接取消原始麦克风包，再按宿主 UUID 手动广播新的实体语音包，
         * 这样：
         * 1. 语音显示出来的说话者会是宿主本人；
         * 2. 声音位置也会跟着宿主走；
         * 3. 同时还能套用灵术师自己的可听见规则过滤接收者。
         */
        SpiritualistPlayerComponent spiritualistComponent = SpiritualistPlayerComponent.KEY.get(spectator);
        ServerPlayerEntity possessionTarget = SpiritualistManager.getCurrentPossessionTarget(spectator);
        if (spiritualistComponent.isPossessing()
                && possessionTarget != null
                && GameFunctions.isPlayerAliveAndSurvival(possessionTarget)) {
            event.cancel();
            relayPossessionVoice(api, event, spectator, possessionTarget);
            return;
        }

        relayMorphlingReagentVoice(api, event, spectator);

        GameWorldComponent gameWorldComponent = (GameWorldComponent) GameWorldComponent.KEY.get(spectator.getWorld());
        if (spectator.interactionManager.getGameMode().equals(GameMode.SPECTATOR)) {
            spectator.getWorld().getPlayers().forEach((p) -> {
                if (gameWorldComponent.isRole(p, NoellesRoleRegistry.THE_INSANE_DAMNED_PARANOID_KILLER_OF_DOOM_DEATH_DESTRUCTION_AND_WAFFLES) && GameFunctions.isPlayerAliveAndSurvival(p)) {
                    if (spectator.distanceTo(p) <= api.getVoiceChatDistance()) {
                        VoicechatConnection con = api.getConnectionOf(p.getUuid());
                        api.sendLocationalSoundPacketTo(con, event.getPacket().locationalSoundPacketBuilder()
                                        .position(api.createPosition(p.getX(), p.getY(), p.getZ()))
                                        .distance((float)api.getVoiceChatDistance())
                                        .build());
                    }
                }
            });
        }

        /*
         * 双重人格普通轮换阶段的“脑内语音”不应该受距离衰减影响。
         * 原始空间语音是否被拦截仍走 handleSoundPacket/shouldBlockVoiceBetween；
         * 这里额外给另一人格补发一份静态语音包。
         */
        relayDualPersonalityVoice(api, event, spectator);

        // 接线员的语音效果不替换原始 proximity voice，
        // 而是在默认语音之外额外补发“超距可听”的副本。
        relayOperatorVoice(api, event, spectator);
    }

    private void handleSoundPacket(SoundPacketEvent<?> event) {
        ServerPlayerEntity sender = resolveServerPlayer(event.getSenderConnection());
        ServerPlayerEntity receiver = resolveServerPlayer(event.getReceiverConnection());
        if (sender == null || receiver == null) {
            return;
        }

        if (shouldBlockVoiceBetween(sender, receiver)) {
            event.cancel();
        }
    }

    private void handleVoiceDistance(VoiceDistanceEvent event) {
        ServerPlayerEntity sender = resolveServerPlayer(event.getSenderConnection());
        if (sender == null) {
            return;
        }

        float dampenProgress = JasonCommunicationManager.getVoiceDampenProgressInWorld(sender.getServerWorld());
        if (!shouldDampenSurvivalVoice(sender, dampenProgress)) {
            return;
        }

        /*
         * VoiceDistanceEvent 是 Simple Voice Chat 暴露的服务端距离入口。
         * 它按“发送者这一包语音”统一修改传播距离，所以这里只在说话者是普通存活玩家时生效。
         * 进入 / 退出无恶不在时，用阶段进度在原始距离和压制距离之间插值，避免突然缩短或突然恢复。
         */
        float originalDistance = event.getDistance();
        float fullyReducedDistance = Math.min(
                originalDistance * JasonConstants.ABILITY_VOICE_DISTANCE_MULTIPLIER,
                JasonConstants.ABILITY_VOICE_MAX_DISTANCE_BLOCKS
        );
        float transitionedDistance = lerp(originalDistance, fullyReducedDistance, dampenProgress);
        event.setDistance(Math.max(0.1F, transitionedDistance));
    }

    private void relayPossessionVoice(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity spiritualist,
            ServerPlayerEntity host
    ) {
        /*
         * 这里不能再用 event.getPacket().entitySoundPacketBuilder().entityUuid(hostUuid) 了。
         *
         * 我实际反编译了当前 simple-voice-chat 2.6.0 的实现，
         * 发现它的 EntitySoundPacket builder 在 build() 时完全忽略了 entityUuid 字段，
         * 最终仍然把“原麦克风发送者 UUID”写进了 PlayerSoundPacket。
         * 这就是为什么你测试时，声音仍然从灵术师本体位置发出。
         *
         * 但这些内部实现类当前不在项目编译类路径里，
         * 所以这里继续走 API builder，只是在 build 前用反射把真正参与构包的底层字段修正成宿主。
         */
        EntitySoundPacket.Builder<?> redirectedBuilder = event.getPacket()
                .entitySoundPacketBuilder()
                .entityUuid(host.getUuid())
                .whispering(event.getPacket().isWhispering())
                .distance((float) api.getVoiceChatDistance());
        retargetEntitySoundBuilder(
                redirectedBuilder,
                getPossessionVoiceChannelId(spiritualist, host),
                host.getUuid()
        );
        EntitySoundPacket redirectedPacket = redirectedBuilder.build();

        for (ServerPlayerEntity recipient : spiritualist.getServer().getPlayerManager().getPlayerList()) {
            /*
             * 这份“从宿主身上发出的重定向语音”不应该再回送给灵术师自己。
             *
             * 否则灵术师会像开着本地监听一样，持续听到自己刚说出去的那份实体语音。
             */
            if (recipient.getUuid().equals(spiritualist.getUuid())) {
                continue;
            }

            if (!canHearPossessingSpiritualist(recipient)) {
                continue;
            }
            if (shouldBlockRelayedPossessionVoice(spiritualist, host, recipient)) {
                continue;
            }

            VoicechatConnection connection = api.getConnectionOf(recipient.getUuid());
            if (connection == null) {
                continue;
            }

            api.sendEntitySoundPacketTo(connection, redirectedPacket);
        }
    }

    /**
     * 为“灵术师通过宿主发声”生成一条稳定但不和普通玩家麦克风冲突的语音通道 ID。
     */
    private UUID getPossessionVoiceChannelId(ServerPlayerEntity spiritualist, ServerPlayerEntity host) {
        return UUID.nameUUIDFromBytes(
                (NoellesRolesCore.MOD_ID + ":spiritualist_voice:" + spiritualist.getUuid() + ":" + host.getUuid())
                        .getBytes(StandardCharsets.UTF_8)
        );
    }

    private void relayMorphlingReagentVoice(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity originalSpeaker
    ) {
        List<ServerPlayerEntity> disguisedPlayers = MorphlingReagentService.findActivePlayersDisguisedAs(originalSpeaker);
        if (disguisedPlayers.isEmpty()) {
            return;
        }

        for (ServerPlayerEntity disguisedPlayer : disguisedPlayers) {
            relayVoiceAsMorphlingDisguise(api, event, originalSpeaker, disguisedPlayer);
        }
    }

    private void relayDisguisedPlayerRealVoiceToOutOfGame(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity disguisedSpeaker
    ) {
        EntitySoundPacket redirectedPacket = event.getPacket()
                .entitySoundPacketBuilder()
                .entityUuid(disguisedSpeaker.getUuid())
                .whispering(event.getPacket().isWhispering())
                .distance((float) api.getVoiceChatDistance())
                .build();

        for (ServerPlayerEntity recipient : disguisedSpeaker.getServer().getPlayerManager().getPlayerList()) {
            if (!canReceiveDisguisedPlayerRealVoice(disguisedSpeaker, recipient)) {
                continue;
            }

            VoicechatConnection connection = api.getConnectionOf(recipient.getUuid());
            if (connection != null) {
                api.sendEntitySoundPacketTo(connection, redirectedPacket);
            }
        }
    }

    private boolean canReceiveDisguisedPlayerRealVoice(
            ServerPlayerEntity disguisedSpeaker,
            ServerPlayerEntity recipient
    ) {
        /*
         * 被试剂变形者自己的真实语音只给非存活玩家。
         * 这里还要复用 shouldBlockVoiceBetween，避免手动补发绕过时停者、召集者、
         * 双重人格、灵术师出窍等已有通信隔离规则。
         */
        return SpiritualistCommunicationManager.isOutOfGameAudience(recipient)
                && !shouldBlockVoiceBetween(disguisedSpeaker, recipient);
    }

    private void relayVoiceAsMorphlingDisguise(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity originalSpeaker,
            ServerPlayerEntity disguisedPlayer
    ) {
        EntitySoundPacket.Builder<?> redirectedBuilder = event.getPacket()
                .entitySoundPacketBuilder()
                .entityUuid(disguisedPlayer.getUuid())
                .whispering(event.getPacket().isWhispering())
                .distance((float) api.getVoiceChatDistance());
        retargetEntitySoundBuilder(
                redirectedBuilder,
                getMorphVoiceChannelId(originalSpeaker, disguisedPlayer),
                disguisedPlayer.getUuid()
        );
        EntitySoundPacket redirectedPacket = redirectedBuilder.build();

        for (ServerPlayerEntity recipient : originalSpeaker.getServer().getPlayerManager().getPlayerList()) {
            /*
             * 手动补发的语音包不会再经过 handleSoundPacket，所以这里显式套用同一套通信隔离。
             * 同时检查 originalSpeaker 和 disguisedPlayer：前者防止死亡/狭缝样本泄露信息，
             * 后者保证客户端听到的“声源实体”也遵守当前语音频道规则。
             */
            if (shouldBlockVoiceBetween(originalSpeaker, recipient)
                    || shouldBlockVoiceBetween(disguisedPlayer, recipient)) {
                continue;
            }

            VoicechatConnection connection = api.getConnectionOf(recipient.getUuid());
            if (connection != null) {
                api.sendEntitySoundPacketTo(connection, redirectedPacket);
            }
        }
    }

    private UUID getMorphVoiceChannelId(ServerPlayerEntity originalSpeaker, ServerPlayerEntity disguisedPlayer) {
        return UUID.nameUUIDFromBytes(
                (NoellesRolesCore.MOD_ID + ":morph_voice:" + originalSpeaker.getUuid() + ":" + disguisedPlayer.getUuid())
                        .getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * 反射修正 voicechat builder 内部真正被 build() 使用的 sender/channelId 字段。
     *
     * <p>当前 2.6.0 版里，公开的 entityUuid(...) 最终不会落进真正发送出去的 PlayerSoundPacket，
     * 所以这里只能在运行时补一刀，确保声源实体真的切到宿主。</p>
     */
    private void retargetEntitySoundBuilder(
            EntitySoundPacket.Builder<?> builder,
            UUID channelId,
            UUID senderUuid
    ) {
        try {
            setFieldRecursively(builder, "sender", senderUuid);
            setFieldRecursively(builder, "channelId", channelId);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to retarget redirected voice packet", exception);
        }
    }

    private void setFieldRecursively(Object instance, String fieldName, Object value) throws ReflectiveOperationException {
        Class<?> type = instance.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(fieldName);
                field.setAccessible(true);
                field.set(instance, value);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    private boolean shouldBlockVoiceBetween(ServerPlayerEntity sender, ServerPlayerEntity receiver) {
        if (MuzzlerCommunicationHandler.shouldBlockVoiceBetween(sender, receiver)) return true;
        boolean senderAttached = org.agmas.noellesroles.roles.medium.MediumManager.blocksCommunication(sender.getUuid());
        boolean receiverAttached = org.agmas.noellesroles.roles.medium.MediumManager.blocksCommunication(receiver.getUuid());
        // 附身双方与存活玩家双向隔音，但仍允许旁观/创造玩家听见他们的语音。
        if ((senderAttached && !GameFunctions.isPlayerSpectatingOrCreative(receiver))
                || (receiverAttached && !GameFunctions.isPlayerSpectatingOrCreative(sender))) return true;
        /*
         * 回溯/狭缝期间没有保护的玩家既不能发声，也不能听见外界语音。
         * 这里必须同时检查 sender 与 receiver：有些语音包可能不是从 MicrophonePacketEvent
         * 原样流过来的，例如灵术师、接线员会手动重发 static/entity sound。
         */
        if (TimekeeperWorldComponent.KEY.get(sender.getServerWorld()).shouldBlockCommunication(sender)
                || TimekeeperWorldComponent.KEY.get(receiver.getServerWorld()).shouldBlockCommunication(receiver)) {
            return true;
        }

        /*
         * 杰森无恶不在期间，幽魂杰森和其他存活玩家之间完全隔音。
         * 这条规则放在中心过滤里，默认 proximity voice、group/static/entity 包和职业手动重发包都会经过同一判断。
         */
        if (JasonCommunicationManager.shouldBlockVoiceBetween(sender, receiver)) {
            return true;
        }

        if (KillerQueenCommunicationHelper.shouldBlockBetween(sender, receiver)) {
            return true;
        }

        if (DualPersonalityCommunicationHelper.shouldBlockVoiceBetween(sender, receiver)) {
            return true;
        }

        /*
         * 召集者召集后的限时伪装会造成“活人彼此隔离”的混乱效果。
         * 这里走同一个语音过滤入口，不新增客户端/服务端 mixin，避免和灵术师、接线员的重定向语音互相打架。
         */
        if (ConvenerCommunicationHelper.shouldBlockVoiceBetween(sender, receiver)) {
            return true;
        }

        if (SpiritualistPlayerComponent.KEY.get(receiver).isProjecting()) {
            return true;
        }

        SpiritualistPlayerComponent senderSpiritualist = SpiritualistPlayerComponent.KEY.get(sender);
        if (senderSpiritualist.isProjecting()) {
            return !SpiritualistCommunicationManager.isOutOfGameAudience(receiver);
        }

        if (senderSpiritualist.isPossessing()) {
            // 灵术师附身中的语音已在麦克风事件里被手动重发，这里把原始那份全部拦掉。
            return true;
        }

        SpiritualistHostComponent senderHost = SpiritualistHostComponent.KEY.get(sender);
        if (senderHost.possessed && senderHost.spiritualistController != null) {
            return !SpiritualistCommunicationManager.isOutOfGameAudience(receiver)
                    && !receiver.getUuid().equals(senderHost.spiritualistController);
        }

        return false;
    }

    /**
     * 灵术师借宿主发声时使用的专用过滤。
     *
     * <p>通用过滤里的附身分支是为了拦截原始麦克风包，不能直接套到重定向包上：
     * 灵术师会被判定为正在附身，宿主会被判定为被附身，结果就是所有接收者都被跳过。
     * 这里只保留双方应遵守的全局隔音规则和接收者出窍规则。</p>
     */
    private boolean shouldBlockRelayedPossessionVoice(
            ServerPlayerEntity spiritualist,
            ServerPlayerEntity host,
            ServerPlayerEntity recipient
    ) {
        if (!GameFunctions.isPlayerAliveAndSurvival(spiritualist)
                || !GameFunctions.isPlayerAliveAndSurvival(host)) {
            return true;
        }
        if (TimekeeperWorldComponent.KEY.get(spiritualist.getServerWorld()).shouldBlockCommunication(spiritualist)
                || TimekeeperWorldComponent.KEY.get(host.getServerWorld()).shouldBlockCommunication(host)
                || TimekeeperWorldComponent.KEY.get(recipient.getServerWorld()).shouldBlockCommunication(recipient)) {
            return true;
        }
        if (JasonCommunicationManager.shouldBlockVoiceBetween(spiritualist, recipient)
                || JasonCommunicationManager.shouldBlockVoiceBetween(host, recipient)
                || DualPersonalityCommunicationHelper.shouldBlockVoiceBetween(spiritualist, recipient)
                || DualPersonalityCommunicationHelper.shouldBlockVoiceBetween(host, recipient)
                || ConvenerCommunicationHelper.shouldBlockVoiceBetween(spiritualist, recipient)) {
            return true;
        }
        if (ConvenerCommunicationHelper.shouldBlockVoiceBetween(host, recipient)) {
            return true;
        }
        return SpiritualistPlayerComponent.KEY.get(recipient).isProjecting();
    }

    private boolean shouldDampenSurvivalVoice(ServerPlayerEntity sender, float dampenProgress) {
        /*
         * 该弱化只针对“非杰森的存活玩家之间”的普通语音环境。
         * 杰森本人、旁观/创造调试视角不在这里处理；杰森与活人的双向隔音由 shouldBlockVoiceBetween 负责。
         */
        return dampenProgress > 0.0F
                && GameFunctions.isPlayerAliveAndSurvival(sender)
                && !JasonAbilityRules.isAliveJason(sender);
    }

    private float lerp(float from, float to, float progress) {
        float clampedProgress = Math.max(0.0F, Math.min(1.0F, progress));
        return from + (to - from) * clampedProgress;
    }

    private void relayDualPersonalityVoice(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity sender
    ) {
        ServerPlayerEntity recipient = DualPersonalityCommunicationHelper.getStaticVoiceRecipient(sender);
        if (recipient == null) {
            return;
        }
        if (shouldBlockVoiceBetween(sender, recipient)) {
            return;
        }

        VoicechatConnection connection = api.getConnectionOf(recipient.getUuid());
        if (connection == null) {
            return;
        }

        StaticSoundPacket redirectedPacket = event.getPacket().staticSoundPacketBuilder().build();
        api.sendStaticSoundPacketTo(connection, redirectedPacket);
    }

    private boolean canHearPossessingSpiritualist(ServerPlayerEntity recipient) {
        return !SpiritualistPlayerComponent.KEY.get(recipient).isProjecting();
    }

    private void relayOperatorVoice(
            VoicechatServerApi api,
            MicrophonePacketEvent event,
            ServerPlayerEntity sender
    ) {
        if (!OperatorCommunicationManager.isLiveConnectionEndpoint(sender)) {
            return;
        }

        /*
         * 接线员的效果要求是“无论多远，都像直接在耳边听到一样”。
         *
         * EntitySoundPacket / LocationalSoundPacket 都仍然带有空间位置，
         * 客户端会继续按声源距离做衰减甚至直接静音。
         * 这正是之前“明明转发了包，但远距离还是听不到”的根因。
         *
         * 这里改用 StaticSoundPacket：
         * 1. 它是 non-directional，不绑定世界位置；
         * 2. 接收者会像群聊语音那样直接听到；
         * 3. 正好符合你要求的“相当于直接在耳边播放”。
         */
        StaticSoundPacket redirectedPacket = event.getPacket().staticSoundPacketBuilder().build();

        relayOperatorConnectionVoice(api, sender, redirectedPacket);
        relayOperatorBroadcastVoice(api, sender, redirectedPacket);
    }

    private void relayOperatorConnectionVoice(
            VoicechatServerApi api,
            ServerPlayerEntity sender,
            StaticSoundPacket redirectedPacket
    ) {
        for (ServerPlayerEntity possibleOperator : sender.getServer().getPlayerManager().getPlayerList()) {
            OperatorPlayerComponent component = OperatorPlayerComponent.KEY.get(possibleOperator);
            OperatorCommunicationManager.UUIDPair pair = OperatorCommunicationManager.getConnectionPair(component);
            if (pair == null) {
                continue;
            }

            UUID recipientUuid = null;
            if (sender.getUuid().equals(pair.first())) {
                recipientUuid = pair.second();
            } else if (sender.getUuid().equals(pair.second())) {
                recipientUuid = pair.first();
            }

            if (recipientUuid == null) {
                continue;
            }

            ServerPlayerEntity recipient = sender.getServer().getPlayerManager().getPlayer(recipientUuid);
            if (!OperatorCommunicationManager.isLiveConnectionEndpoint(recipient)) {
                continue;
            }
            if (shouldBlockVoiceBetween(sender, recipient)) {
                continue;
            }

            VoicechatConnection connection = api.getConnectionOf(recipientUuid);
            if (connection != null) {
                api.sendStaticSoundPacketTo(connection, redirectedPacket);
            }
        }
    }

    private void relayOperatorBroadcastVoice(
            VoicechatServerApi api,
            ServerPlayerEntity sender,
            StaticSoundPacket redirectedPacket
    ) {
        for (ServerPlayerEntity possibleOperator : sender.getServer().getPlayerManager().getPlayerList()) {
            OperatorPlayerComponent component = OperatorPlayerComponent.KEY.get(possibleOperator);
            if (!component.hasActiveBroadcast() || component.getBroadcastTarget() == null) {
                continue;
            }
            if (!sender.getUuid().equals(component.getBroadcastTarget())) {
                continue;
            }

            for (ServerPlayerEntity recipient : sender.getServer().getPlayerManager().getPlayerList()) {
                if (recipient.getUuid().equals(sender.getUuid())) {
                    continue;
                }
                if (!OperatorCommunicationManager.isLiveConnectionEndpoint(recipient)) {
                    continue;
                }
                if (shouldBlockVoiceBetween(sender, recipient)) {
                    continue;
                }
                VoicechatConnection connection = api.getConnectionOf(recipient.getUuid());
                if (connection != null) {
                    api.sendStaticSoundPacketTo(connection, redirectedPacket);
                }
            }
        }
    }

    private ServerPlayerEntity resolveServerPlayer(VoicechatConnection connection) {
        if (connection == null || connection.getPlayer() == null || connection.getPlayer().getPlayer() == null) {
            return null;
        }

        Object rawPlayer = connection.getPlayer().getPlayer();
        return rawPlayer instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, this::paranoidEvent);
        registration.registerEvent(VoiceDistanceEvent.class, this::handleVoiceDistance);
        registration.registerEvent(LocationalSoundPacketEvent.class, this::handleSoundPacket);
        registration.registerEvent(EntitySoundPacketEvent.class, this::handleSoundPacket);
        registration.registerEvent(StaticSoundPacketEvent.class, this::handleSoundPacket);
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> TrainVoicePlugin.SERVER_API = event.getVoicechat());
        registerClientAudioEvents(registration);
        VoicechatPlugin.super.registerEvents(registration);
    }

    private void registerClientAudioEvents(EventRegistration registration) {
        /*
         * voicechat 插件入口是 common 类，但“接收音频压低音量”属于纯客户端逻辑。
         * 这里先判断运行环境，再用反射调用 client source 里的注册器，避免服务端加载到
         * net.minecraft.client.* 类时出现 NoClassDefFoundError。
         */
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT) {
            return;
        }

        try {
            Class<?> handlerClass = Class.forName("org.agmas.noellesroles.client.roles.jason.JasonVoiceChatClientAudioHandler");
            Method registerMethod = handlerClass.getDeclaredMethod("register", EventRegistration.class);
            registerMethod.invoke(null, registration);
        } catch (ReflectiveOperationException | LinkageError exception) {
            /*
             * 客户端音量压低属于增强表现，不影响基础可玩性。
             * 如果客户端类因为缺包或版本差异没能注册，这里不直接让整包启动失败。
             */
        }
    }
}
