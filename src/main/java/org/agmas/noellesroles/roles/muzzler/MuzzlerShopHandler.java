package org.agmas.noellesroles.roles.muzzler;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import dev.doctor4t.wathe.api.shop.ShopContext;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.item.Item;
import org.agmas.noellesroles.ModItems;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Function;

/**
 * 静语者商店修改器。
 *
 * <p>在 Wathe 左轮位置放入无声左轮和胶带，并移除两件下毒商品。</p>
 */
public final class MuzzlerShopHandler {
    private MuzzlerShopHandler() {
    }

    public static void modifyShop(@NotNull ShopContext context, @NotNull List<ShopEntry> entries) {
        if (context.role() != NoellesRoleRegistry.MUZZLER) {
            return;
        }

        removeItem(entries, WatheItems.POISON_VIAL);
        removeItem(entries, WatheItems.SCORPION);

        int revolverSlot = replaceItem(entries, WatheItems.REVOLVER, MuzzlerShopHandler::createSilencedRevolverEntry);
    //    insertItemAfter(entries, revolverSlot, createTapeEntry());//暂时注释掉胶带的购买
    }

    private static ShopEntry createSilencedRevolverEntry(ShopEntry revolver) {
        // 用待替换商品的价格计费，Wathe 左轮调价时无声左轮也随之调整。
        return new ShopEntry(
                ModItems.SILENCED_REVOLVER.getDefaultStack(),
                revolver.price() + MuzzlerConstants.SILENCED_REVOLVER_SURCHARGE,
                ShopEntry.Type.WEAPON
        );
    }

    private static ShopEntry createTapeEntry() {
        return new ShopEntry(ModItems.TAPE.getDefaultStack(), MuzzlerConstants.TAPE_PRICE, ShopEntry.Type.WEAPON);
    }

    private static void removeItem(@NotNull List<ShopEntry> entries, @NotNull Item item) {
        entries.removeIf(entry -> entry.stack().isOf(item));
    }

    private static int replaceItem(@NotNull List<ShopEntry> entries, @NotNull Item item,
                                   @NotNull Function<ShopEntry, ShopEntry> replacement) {
        int index = indexOfItem(entries, item);
        if (index >= 0) {
            entries.set(index, replacement.apply(entries.get(index)));
        }
        return index;
    }

    private static void insertItemAfter(@NotNull List<ShopEntry> entries, int index, @NotNull ShopEntry entry) {
        // 仅在找到原左轮槽位时插入胶带，保持两件商品相邻。
        if (index >= 0) {
            entries.add(index + 1, entry);
        }
    }

    private static int indexOfItem(@NotNull List<ShopEntry> entries, @NotNull Item item) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).stack().isOf(item)) {
                return i;
            }
        }
        return -1;
    }
}
