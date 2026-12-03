package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;

import java.util.ArrayList;
import java.util.List;

/** 刷新图标只执行购买动作，交付与扣款留在 Wathe 的标准购买流程。 */
public final class ProfessorShopHandler {
    private ProfessorShopHandler() {}

    public static List<ShopEntry> getShopEntries() {
        List<ShopEntry> entries = new ArrayList<>();
        for (ProfessorReagent reagent : ProfessorReagent.values()) {
            // 教授是平民，使用 Wathe 为非杀手商店提供的标准背包交付入口。
            entries.add(ShopEntry.giveToInventory(reagent.item().getDefaultStack(), reagent.price(), ShopEntry.Type.POISON));
        }
        entries.add(ShopEntry.action(ModItems.PROFESSOR_REMOTE_FEEDING_REFRESH.getDefaultStack(),
                ProfessorConstants.REFRESH_PRICE, ShopEntry.Type.TOOL, player ->
                        player instanceof ServerPlayerEntity serverPlayer
                                && ProfessorFeeding.canUseRemote(serverPlayer)
                                && !TimekeeperSnapshotApi.isRewinding(serverPlayer.getServerWorld())
                                && ProfessorCooldownComponent.KEY.get(serverPlayer).clear()));
        return entries;
    }
}
