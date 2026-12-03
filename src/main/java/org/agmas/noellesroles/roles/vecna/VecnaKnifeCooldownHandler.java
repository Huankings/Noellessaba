package org.agmas.noellesroles.roles.vecna;

import dev.doctor4t.wathe.api.combat.KnifeCooldownApi;
import dev.doctor4t.wathe.api.combat.KnifeCooldownContext;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 维克那用匕首击杀自己标记过的目标时免除本次冷却。 */
public final class VecnaKnifeCooldownHandler {
    private static final int PRIORITY = 200;
    private static boolean initialized;

    private VecnaKnifeCooldownHandler() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        KnifeCooldownApi.registerCooldownModifier(
                NoellesRolesCore.id("vecna/marked_knife_cooldown"),
                PRIORITY,
                VecnaKnifeCooldownHandler::modify
        );
    }

    private static int modify(KnifeCooldownContext context, int currentCooldown) {
        VecnaPlayerComponent mark = VecnaPlayerComponent.KEY.get(context.target());
        // 此时目标的标记已随死亡清理，只消费本次已确认的击杀凭据。挡刀或免死不会产生凭据。
        if (mark.consumeKnifeCooldownExemption(context.attacker())
                && context.game().isRole(context.attacker(), NoellesRoleRegistry.VECNA)) {
            return 0;
        }
        return currentCooldown;
    }
}
