package org.agmas.noellesroles.roles.prophet;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;

import java.util.List;

/**
 * 先知商店。
 *
 * <p>水晶球正常交付，查询条目只购买一段 HUD 显示窗口。</p>
 */
public final class ProphetShopHandler {

    private ProphetShopHandler() {
    }

    public static List<ShopEntry> getShopEntries() {
        return List.of(
                ShopEntry.giveToInventory(ModItems.CRYSTAL_BALL.getDefaultStack(),
                        ProphetConstants.CRYSTAL_BALL_PRICE, ShopEntry.Type.TOOL),
                query(ModItems.SEARCH_CIVILIANS_NUMBER, Faction.CIVILIAN, ProphetConstants.SEARCH_CIVILIANS_PRICE),
                query(ModItems.SEARCH_VIGILANTES_NUMBER, Faction.VIGILANTE, ProphetConstants.SEARCH_VIGILANTES_PRICE),
                query(ModItems.SEARCH_KILLERS_NUMBER, Faction.KILLER, ProphetConstants.SEARCH_KILLERS_PRICE),
                query(ModItems.SEARCH_NEUTRALS_NUMBER, Faction.NEUTRAL, ProphetConstants.SEARCH_NEUTRALS_PRICE)
        );
    }

    private static ShopEntry query(Item icon, Faction faction, int price) {
        // Wathe 统一验证售价、扣费、播放购买音效并记录实际图标对应的商店事件。
        return ShopEntry.action(icon.getDefaultStack(), price, ShopEntry.Type.TOOL, player ->
                player instanceof ServerPlayerEntity prophet
                        && ProphetSearchComponent.KEY.get(prophet).startSearch(prophet, faction));
    }
}
