package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 猎魔时刻期间免除正常体力消耗，沿用 Wathe 的体力上限和恢复规则。 */
public final class DemonHunterStaminaHandler {
    private DemonHunterStaminaHandler() {
    }

    public static void init() {
        PlayerStaminaApi.registerConsumptionRule(
                NoellesRolesCore.id("stamina/demon_hunting_time"),
                PlayerStaminaApi.DEFAULT_PRIORITY,
                context -> DemonHunterPsychoHandler.isMomentActive(context.player())
                        ? PlayerStaminaApi.StaminaConsumptionResult.SKIP
                        : PlayerStaminaApi.StaminaConsumptionResult.PASS);
    }
}
