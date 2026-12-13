package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.util.ShopEntry;
import org.agmas.noellesroles.ModItems;
import java.util.List;

/** 图标只负责发起购买，成功启动后由 Wathe 统一扣款和写商店回放。 */
public final class FriskShopHandler {
    private FriskShopHandler() {}

    public static List<ShopEntry> getShopEntries() {
        return List.of(ShopEntry.action(ModItems.FORGIVE_TIME.getDefaultStack(), FriskConstants.FORGIVE_TIME_PRICE,
                ShopEntry.Type.WEAPON, FriskPsychoHandler::start));
    }
}
