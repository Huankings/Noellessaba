package org.agmas.noellesroles.client.bootstrap;

import org.agmas.noellesroles.client.roles.wizard.WizardVisuals;

import org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload;
import org.agmas.noellesroles.packet.role.pikachu.PikachuLightningS2C;
import org.agmas.noellesroles.client.roles.pikachu.PikachuLightningVisuals;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.agmas.noellesroles.client.roles.demon_hunter.DemonHunterMuzzleEffects;
import org.agmas.noellesroles.client.roles.jason.JasonAbilityClientSoundController;
import org.agmas.noellesroles.client.roles.spiritualist.SpiritualistClientController;
import org.agmas.noellesroles.packet.role.demon_hunter.DemonHunterMuzzleS2C;
import org.agmas.noellesroles.packet.role.jason.JasonAbilitySoundS2CPacket;
import org.agmas.noellesroles.packet.role.spiritualist.SpiritualistPossessionViewS2CPacket;

/** 客户端服务端包接收注册。具体状态处理仍留在对应职业包中。 */
public final class NoellesClientNetworkingBootstrap {
    private NoellesClientNetworkingBootstrap() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(WizardEffectPayload.ID, (payload, context) ->
                context.client().execute(() -> WizardVisuals.receive(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(PikachuLightningS2C.ID, (payload, context) ->
                context.client().execute(() -> PikachuLightningVisuals.receive(context.client(), payload)));
        org.agmas.noellesroles.client.roles.frisk.FriskClient.registerPackets();
        org.agmas.noellesroles.client.roles.medium.MediumClient.registerPackets();
        SpiritualistClientController.init();
        ClientPlayNetworking.registerGlobalReceiver(DemonHunterMuzzleS2C.ID, (payload, context) ->
                context.client().execute(() -> DemonHunterMuzzleEffects.receive(context.client(), payload)));
        ClientPlayNetworking.registerGlobalReceiver(SpiritualistPossessionViewS2CPacket.ID, (payload, context) ->
                context.client().execute(() -> SpiritualistClientController.handlePossessionViewPacket(payload)));
        ClientPlayNetworking.registerGlobalReceiver(JasonAbilitySoundS2CPacket.ID, (payload, context) ->
                context.client().execute(() -> JasonAbilityClientSoundController.handle(context.client(), payload.action())));
    }
}
