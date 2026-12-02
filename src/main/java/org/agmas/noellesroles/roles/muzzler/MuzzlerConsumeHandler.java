package org.agmas.noellesroles.roles.muzzler;

import net.minecraft.item.ItemStack;
import net.minecraft.item.PotionItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.UseAction;
import org.agmas.noellesroles.roles.waiter.WaiterServiceItems;
import org.jetbrains.annotations.Nullable;

/** 饮食和职业投喂共用静语资格判断，通知各自的实际交互者。 */
public final class MuzzlerConsumeHandler {
    private MuzzlerConsumeHandler() {
    }

    public static boolean blockHandConsumption(ServerPlayerEntity player, ItemStack stack) {
        UseAction action = stack.getUseAction();
        if (action == UseAction.EAT) return blockEating(player);
        if (action != UseAction.DRINK || !MuzzlerAbility.isSilenced(player)) return false;
        // 装饮品和药水都使用 DRINK 动作。投掷药水不会进入这条饮用分支。
        MuzzlerAbility.notify(player, stack.getItem() instanceof PotionItem ? "cannot_drink_potion" : "cannot_drink");
        return true;
    }

    public static boolean blockEating(ServerPlayerEntity player) {
        if (!MuzzlerAbility.isSilenced(player)) return false;
        MuzzlerAbility.notify(player, "cannot_eat");
        return true;
    }

    static void cancelActiveConsumption(ServerPlayerEntity player) {
        if (player.isUsingItem() && blockHandConsumption(player, player.getActiveItem())) {
            // 中断已在进行的饮食，避免调用会触发其它物品松手逻辑的 stopUsingItem。
            player.clearActiveItem();
        }
    }

    public static boolean blockDelivery(ServerPlayerEntity deliverer, ServerPlayerEntity target, ItemStack stack,
                                        WaiterServiceItems.ServiceType serviceType, int roleColor) {
        if (!MuzzlerAbility.isSilenced(target)) return false;
        @Nullable String action = switch (serviceType) {
            case FOOD -> "cannot_eat";
            case COCKTAIL -> "cannot_drink";
            case POTION -> "cannot_drink_potion";
            default -> null;
        };
        if (action == null) return false;
        // 显示在投喂者自己的 Actionbar，颜色取投喂职业，文案使用当前手持物品的名称。
        deliverer.sendMessage(Text.translatable("message.noellesroles.muzzler.delivery." + action,
                target.getDisplayName(), stack.getName()).styled(style -> style.withColor(roleColor)), true);
        return true;
    }
}
