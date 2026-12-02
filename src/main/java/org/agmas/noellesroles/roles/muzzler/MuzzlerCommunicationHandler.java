package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.communication.DebugIdentityCommunication;
import net.minecraft.network.message.MessageType;
import net.minecraft.network.message.SentMessage;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;

/** 静语期间的通信规则。文字只限制发出，语音隔离双方的存活频道。 */
public final class MuzzlerCommunicationHandler {
    private MuzzlerCommunicationHandler() {
    }

    public static boolean shouldBlockVoiceBetween(ServerPlayerEntity sender, ServerPlayerEntity receiver) {
        // 旁观和创造视角仍按现有频道规则处理。只有存活玩家之间需要双向隔音。
        return GameFunctions.isPlayerAliveAndSurvival(sender)
                && GameFunctions.isPlayerAliveAndSurvival(receiver)
                && (MuzzlerAbility.isSilenced(sender) || MuzzlerAbility.isSilenced(receiver));
    }

    public static boolean deliverObserverChat(PlayerManager manager, SignedMessage message,
                                              ServerPlayerEntity sender, MessageType.Parameters parameters) {
        if (!MuzzlerAbility.isSilenced(sender)) return false;
        MuzzlerAbility.notify(sender, "cannot_chat");

        // 保留签名、文本过滤及聊天类型。直接定向发送，防止职业聊天桥接把副本送给活人。
        if (!TimekeeperWorldComponent.KEY.get(sender.getServerWorld()).shouldBlockCommunication(sender)
                && !DebugIdentityCommunication.tryBroadcast(message, sender, MuzzlerCommunicationHandler::mayReadSilencedChat)) {
            SentMessage outgoing = SentMessage.of(message);
            for (ServerPlayerEntity recipient : manager.getPlayerList()) {
                if (mayReadSilencedChat(recipient)) {
                    recipient.sendChatMessage(outgoing, sender.shouldFilterMessagesSentTo(recipient), parameters);
                }
            }
        }
        return true;
    }

    private static boolean mayReadSilencedChat(ServerPlayerEntity recipient) {
        return GameFunctions.isPlayerSpectatingOrCreative(recipient)
                && !TimekeeperWorldComponent.KEY.get(recipient.getServerWorld()).shouldBlockCommunication(recipient);
    }
}
