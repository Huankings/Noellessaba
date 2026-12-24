package org.agmas.noellesroles.roles.wizard;

import org.agmas.noellesroles.roles.exploiter.ExploiterEconomyHandler;

import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.api.economy.EconomyApi;
import dev.doctor4t.wathe.api.task.TaskCompletionApi;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

/** 魔法专用账户。治疗、清 SAN 等心情变化不会产生任务收入。 */
public final class WizardEconomyHandler {
    private WizardEconomyHandler() {}

    public static void init() {
        EconomyApi.registerCurrency(WizardConstants.MANA, WizardConstants.MANA_ICON, "currency.noellesroles.mana",
                context -> context.role() == NoellesRoleRegistry.WIZARD);
        EconomyApi.registerPassiveIncomeRule(NoellesRolesCore.id("wizard/no_passive_gold"), WizardConstants.RULE_PRIORITY,
                context -> context.role() == NoellesRoleRegistry.WIZARD
                        ? EconomyApi.PassiveIncomeDecision.DENY : EconomyApi.PassiveIncomeDecision.PASS);
        TaskCompletionApi.registerTaskIncomeRule(NoellesRolesCore.id("wizard/no_task_gold"), WizardConstants.RULE_PRIORITY,
                context -> context.role() == NoellesRoleRegistry.WIZARD
                        ? TaskCompletionApi.TaskIncomeDecision.SUPPRESS_DEFAULT_INCOME : TaskCompletionApi.TaskIncomeDecision.PASS);
        TaskCompletionApi.AFTER_TASK_COMPLETE.register(context -> {
            // 该奖励直接写入账户，需要和公共任务收入一起暂停，非经济类完成效果照常执行。
            if (ExploiterEconomyHandler.suppress(context.player())) return;
            var player = context.player();
            if (context.role() == NoellesRoleRegistry.WIZARD && WizardSpells.canUse(player)
                    && PlayerParticipationApi.canUseShop(player) && !WizardSpells.isDebug(player)) {
                PlayerShopComponent.KEY.get(player).addCurrencyAmount(WizardConstants.MANA, WizardConstants.TASK_MANA);
            }
        });
    }
}
