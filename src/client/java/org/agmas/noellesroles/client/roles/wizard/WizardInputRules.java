package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.input.ClientInputApi;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.packet.role.wizard.WizardModePayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

public final class WizardInputRules {
    private static boolean attackHandled;
    private static boolean inputLocked;

    private WizardInputRules() {}

    public static void register() {
        var id = NoellesRolesCore.id("wizard/wand_and_fake_death");
        ClientInputApi.registerKeyboardRule(id, WizardConstants.RULE_PRIORITY, context -> blockWhenWaiting(context.client()));
        ClientInputApi.registerMouseButtonRule(id, WizardConstants.RULE_PRIORITY, context -> blockWhenWaiting(context.client()));
        ClientInputApi.registerMouseScrollRule(id, WizardConstants.RULE_PRIORITY, context -> blockWhenWaiting(context.client()));
        ClientInputApi.registerKeyBindingRule(id, WizardConstants.RULE_PRIORITY, context ->
                waiting(context.client()) ? ClientInputApi.KeyResult.block() : ClientInputApi.KeyResult.pass());
        ClientInputApi.registerActionRule(id, WizardConstants.RULE_PRIORITY, context -> {
            MinecraftClient client = context.client();
            if (waiting(client)) return ClientInputApi.ActionResult.block();
            if (client.player == null || !WizardSpells.canUse(client.player) || !client.player.getMainHandStack().isOf(ModItems.WAND)) {
                return ClientInputApi.ActionResult.pass();
            }
            if (context.action() == ClientInputApi.ClientAction.BLOCK_BREAKING) return ClientInputApi.ActionResult.block();
            if (context.action() != ClientInputApi.ClientAction.ATTACK) return ClientInputApi.ActionResult.pass();
            // 取消原版左键攻击，且每次物理按下只发送一次下一模式意图。
            if (!attackHandled && !client.player.isUsingItem()) {
                attackHandled = true;
                ClientPlayNetworking.send(new WizardModePayload(true, 0));
            }
            return ClientInputApi.ActionResult.handled(false);
        });
        ClientInputApi.registerInputTickHandler(id, WizardConstants.RULE_PRIORITY, context -> maintain(context.client()));
    }

    private static boolean waiting(MinecraftClient client) {
        return client.player != null && WizardPlayerComponent.KEY.get(client.player).isWaiting();
    }

    private static ClientInputApi.Decision blockWhenWaiting(MinecraftClient client) {
        return waiting(client) ? ClientInputApi.Decision.BLOCK : ClientInputApi.Decision.PASS;
    }

    static void maintain(MinecraftClient client) {
        if (!client.options.attackKey.isPressed()) attackHandled = false;
        boolean locked = waiting(client);
        if (locked != inputLocked) {
            inputLocked = locked;
            KeyBinding.unpressAll();
            // 进入假死时关闭已有界面，避免其 Widget 再消费上一帧的点击。
            if (locked && client.currentScreen != null) client.setScreen(null);
        }
    }

    public static void reset() {
        attackHandled = false;
        inputLocked = false;
    }
}
