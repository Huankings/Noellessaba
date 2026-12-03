package org.agmas.noellesroles.roles.jason;

import dev.doctor4t.wathe.api.door.DoorCollisionApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 保持杰森对 Wathe 门、原版类型门、活板门和栅栏门的穿行能力。 */
public final class JasonAbilityDoorHandler {
    private JasonAbilityDoorHandler() {}

    public static void init() {
        DoorCollisionApi.registerRule(NoellesRolesCore.id("jason_door_passing"), DoorCollisionApi.DEFAULT_PRIORITY,
                context -> JasonAbilityRules.isAbilityActiveLike(context.player())
                        ? DoorCollisionApi.Decision.ALLOW : DoorCollisionApi.Decision.DEFAULT);
    }
}
