package org.agmas.noellesroles.roles.pikachu;

import org.agmas.noellesroles.roles.exploiter.ExploiterEconomyHandler;

import dev.doctor4t.wathe.api.economy.EconomyApi;
import dev.doctor4t.wathe.api.task.TaskCompletionApi;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class PikachuEconomyHandler {
    private PikachuEconomyHandler() {}

    public static void init() {
        EconomyApi.registerCurrency(PikachuConstants.VOLT, PikachuConstants.VOLT_ICON, "currency.noellesroles.volt",
                context -> PikachuAbility.canSelect(context.player()));
        EconomyApi.registerPassiveIncomeRule(NoellesRolesCore.id("pikachu/no_passive_gold"),
                PikachuConstants.ECONOMY_PRIORITY, context -> context.role() == NoellesRoleRegistry.PIKACHU
                        ? EconomyApi.PassiveIncomeDecision.DENY : EconomyApi.PassiveIncomeDecision.PASS);
        TaskCompletionApi.registerTaskIncomeRule(NoellesRolesCore.id("pikachu/no_task_gold"),
                PikachuConstants.ECONOMY_PRIORITY, context -> context.role() == NoellesRoleRegistry.PIKACHU
                        ? TaskCompletionApi.TaskIncomeDecision.SUPPRESS_DEFAULT_INCOME : TaskCompletionApi.TaskIncomeDecision.PASS);

        // 心情改值和误伤清 SAN 都不触发任务回调，只有实际完成任务才会发放伏特。
        TaskCompletionApi.AFTER_TASK_COMPLETE.register(context -> {
            // 该奖励直接写入账户，需要和公共任务收入一起暂停，非经济类完成效果照常执行。
            if (ExploiterEconomyHandler.suppress(context.player())) return;
            var player = context.player();
            if (PikachuAbility.canSelect(player) && !TimekeeperSnapshotApi.isRewinding(player.getServerWorld())) {
                addVolt(player, PikachuConstants.TASK_INCOME);
            }
        });
    }

    /** Wathe 商店组件负责余额同步；使用更宽的计算类型防止调试指令或收入溢出。 */
    public static void addVolt(ServerPlayerEntity player, int amount) {
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        long next = (long) shop.getCurrencyAmount(PikachuConstants.VOLT) + amount;
        shop.setCurrencyAmount(PikachuConstants.VOLT, (int) Math.clamp(next, 0, Integer.MAX_VALUE));
    }
}
