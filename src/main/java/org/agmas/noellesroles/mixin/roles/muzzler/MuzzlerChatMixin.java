package org.agmas.noellesroles.mixin.roles.muzzler;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.message.MessageType;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayNetworkHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.roles.muzzler.MuzzlerCommunicationHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayNetworkHandler.class)
public abstract class MuzzlerChatMixin {
    @WrapOperation(method = "handleDecoratedMessage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/PlayerManager;broadcast(Lnet/minecraft/network/message/SignedMessage;Lnet/minecraft/server/network/ServerPlayerEntity;Lnet/minecraft/network/message/MessageType$Parameters;)V"))
    private void noellesroles$routeSilencedChat(PlayerManager manager, SignedMessage message,
                                              ServerPlayerEntity sender, MessageType.Parameters parameters,
                                              Operation<Void> original) {
        // 仅替换普通聊天通过验签后的广播，保留原版反垃圾检测和命令入口。
        if (!MuzzlerCommunicationHandler.deliverObserverChat(manager, message, sender, parameters)) {
            original.call(manager, message, sender, parameters);
        }
    }
}
