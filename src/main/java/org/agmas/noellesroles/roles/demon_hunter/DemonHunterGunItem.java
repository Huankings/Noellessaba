package org.agmas.noellesroles.roles.demon_hunter;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** 走原版优先交互链，只有本手实际进入空气使用阶段才尝试开火。 */
public final class DemonHunterGunItem extends Item {
    // 客户端初始化时接入真实发包，公共物品类不引用客户端网络类。
    private static ClientShotHandler clientShotHandler = (player, hand, stack) -> {};

    public DemonHunterGunItem(Settings settings) {
        super(settings);
    }

    public static void setClientShotHandler(ClientShotHandler handler) {
        clientShotHandler = handler;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!DemonHunterGunHandler.canFire(player, hand, stack)) return TypedActionResult.pass(stack);
        // 保留原版右键交互顺序。服务端的原版物品使用包不结算开火，避免同一次点击开两枪。
        if (world.isClient) clientShotHandler.shoot(player, hand, stack);
        return TypedActionResult.consume(stack);
    }

    @FunctionalInterface
    public interface ClientShotHandler {
        void shoot(PlayerEntity player, Hand hand, ItemStack stack);
    }
}
