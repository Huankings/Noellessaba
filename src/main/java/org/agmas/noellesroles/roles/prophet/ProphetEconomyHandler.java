package org.agmas.noellesroles.roles.prophet;

import dev.doctor4t.wathe.api.economy.EconomyApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 先知沿用 Wathe 的被动金钱结算，资格限制在活动中的活先知。 */
public final class ProphetEconomyHandler {
    private ProphetEconomyHandler() {}

    public static void init() {
        EconomyApi.registerPassiveIncomeRule(NoellesRolesCore.id("prophet/passive_income"),
                EconomyApi.DEFAULT_PRIORITY, context -> {
                    if (context.role() != NoellesRoleRegistry.PROPHET) {
                        return EconomyApi.PassiveIncomeDecision.PASS;
                    }
                    return ProphetSearchComponent.isActiveProphet(context.player())
                            ? EconomyApi.PassiveIncomeDecision.ALLOW : EconomyApi.PassiveIncomeDecision.DENY;
                });
    }
}
