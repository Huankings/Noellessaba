package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.util.ShopEntry;
import org.agmas.noellesroles.ModItems;

import java.util.List;

/** 猎魔人商店的两件专属商品。时刻在双枪完整发放成功后才扣款。 */
public final class DemonHunterShopHandler {
    private static final List<ShopEntry> ENTRIES = List.of(
            new ShopEntry(ModItems.DEMON_HUNTING_MARK.getDefaultStack(), DemonHunterConstants.MARK_PRICE, ShopEntry.Type.TOOL),
            ShopEntry.action(ModItems.DEMON_HUNTING_TIME.getDefaultStack(), DemonHunterConstants.MOMENT_PRICE,
                    ShopEntry.Type.WEAPON, DemonHunterPsychoHandler::start));

    private DemonHunterShopHandler() {
    }

    public static List<ShopEntry> getShopEntries() {
        return ENTRIES;
    }
}
