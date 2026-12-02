package org.agmas.noellesroles.client.roles.jason;

import dev.doctor4t.wathe.api.client.input.BlindnessSprintApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.jason.JasonAbilityBlindnessComponent;

/** 复用 Wathe 起跑公开入口，只豁免杰森无恶不在实际拥有的失明。 */
public final class JasonBlindnessSprintHandler {
    /** 杰森与其它自有失明同层，PASS 时允许下一位来源判断。 */
    private static final int PRIORITY = 0;

    private JasonBlindnessSprintHandler() {}

    public static void register() {
        BlindnessSprintApi.registerRule(NoellesRolesCore.id("jason/ability_blindness"), PRIORITY,
                (player, effect) -> JasonAbilityBlindnessComponent.KEY.get(player).isOwnedAndActive()
                        ? BlindnessSprintApi.Decision.ALLOW : BlindnessSprintApi.Decision.PASS);
    }
}
