package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.economy.EconomyApi;
import dev.doctor4t.wathe.api.task.TaskCompletionApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 被动金币沿用 Wathe 的分配节奏，任务金币在教授常量中独立配置。 */
public final class ProfessorEconomyHandler {
    private ProfessorEconomyHandler() {}

    public static void init() {
        EconomyApi.registerBalanceHudRole(NoellesRoleRegistry.PROFESSOR);
        EconomyApi.registerPassiveIncomeRole(NoellesRoleRegistry.PROFESSOR);
        TaskCompletionApi.registerTaskIncomeProvider(NoellesRolesCore.id("professor_task_income"),
                TaskCompletionApi.DEFAULT_PRIORITY, context ->
                        context.role() == NoellesRoleRegistry.PROFESSOR ? ProfessorConstants.TASK_INCOME : 0);
    }
}
