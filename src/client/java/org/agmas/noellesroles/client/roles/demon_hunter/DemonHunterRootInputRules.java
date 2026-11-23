package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.api.client.input.ClientInputApi;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterPlayerComponent;

/** 和服务端定身状态同步，阻止攻击、使用与自主移动的本地输入。 */
public final class DemonHunterRootInputRules {
    private DemonHunterRootInputRules() {
    }

    public static void register() {
        ClientInputApi.registerActionRule(NoellesRolesCore.id("input/demon_root/action"), DemonHunterConstants.ROOT_INPUT_PRIORITY,
                context -> context.client().player != null && DemonHunterPlayerComponent.isRooted(context.client().player)
                        && context.action() != ClientInputApi.ClientAction.ITEM_PICK
                        ? ClientInputApi.ActionResult.block() : ClientInputApi.ActionResult.pass());
        ClientInputApi.registerKeyBindingRule(NoellesRolesCore.id("input/demon_root/keys"), DemonHunterConstants.ROOT_INPUT_PRIORITY, context -> {
            var client = context.client();
            if (client.player == null || !DemonHunterPlayerComponent.isRooted(client.player)) return ClientInputApi.KeyResult.pass();
            var key = context.keyBinding();
            var options = client.options;
            if (key == options.attackKey || key == options.useKey || key == NoellesClientKeybindings.getAbilityBind()) {
                ClientInputApi.releaseKey(key);
                return ClientInputApi.KeyResult.block();
            }
            return key == options.forwardKey || key == options.backKey || key == options.leftKey || key == options.rightKey
                    || key == options.jumpKey || key == options.sprintKey
                    ? ClientInputApi.KeyResult.block() : ClientInputApi.KeyResult.pass();
        });
    }
}
