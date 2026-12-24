package org.agmas.noellesroles.roles.bartender;

import org.agmas.noellesroles.roles.exploiter.ExploiterEconomyHandler;

import dev.doctor4t.wathe.api.task.MoodTaskApi;
import dev.doctor4t.wathe.api.tray.TrayEffectRegistry;
import dev.doctor4t.wathe.api.tray.TrayEffectReplayInfo;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheDataComponentTypes;
import dev.doctor4t.wathe.index.WatheItems;
import dev.doctor4t.wathe.record.GameRecordManager;
import dev.doctor4t.wathe.record.GameRecordTypes;
import dev.doctor4t.wathe.util.TrayEffectUtils;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConsumeHandler;
import org.agmas.noellesroles.roles.waiter.WaiterDeliveryEffects;
import org.agmas.noellesroles.roles.waiter.WaiterServiceItems;
import org.jetbrains.annotations.Nullable;

/** 酒保手持鸡尾酒时的即时投喂交互。 */
public final class BartenderFeedingHandler {
    private static final WaiterServiceItems.ServiceType COCKTAIL = WaiterServiceItems.ServiceType.COCKTAIL;

    private BartenderFeedingHandler() {
    }

    public static void init() {
        // 与厨师相同，实体、方块和手持物右键都走同一目标判定，覆盖准心后方有托盘或方块的情况。
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) ->
                entity instanceof PlayerEntity target ? interact(player, hand, target) : ActionResult.PASS);
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> interact(player, hand, null));
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            return new TypedActionResult<>(interact(player, hand, null), stack);
        });
    }

    private static ActionResult interact(PlayerEntity bartender, Hand hand, @Nullable PlayerEntity clickedPlayer) {
        ItemStack stack = bartender.getStackInHand(hand);
        GameWorldComponent game = GameWorldComponent.KEY.get(bartender.getWorld());
        if (!game.isRunning() || bartender.isSpectator() || !GameFunctions.isPlayerAliveAndSurvival(bartender)
                || !game.isRole(bartender, NoellesRoleRegistry.BARTENDER)
                || stack.getCount() < BartenderConstants.FEED_SERVINGS
                || WaiterServiceItems.getServiceType(stack) != COCKTAIL) {
            return ActionResult.PASS;
        }

        // 两端都确认准心和距离。客户端认领投喂点击，避免一次右键又尝试方块交互或开始自饮。
        // 射线由方块挡住时不会命中后方玩家，直接右键包也必须和服务端看到的目标一致。
        if (!(ProjectileUtil.getCollision(bartender, entity -> entity instanceof PlayerEntity target
                && target != bartender && GameFunctions.isPlayerAliveAndSurvival(target)
                && TargetVisibilityApi.canInteractWithPlayer(bartender, target),
                BartenderConstants.FEED_RANGE_BLOCKS) instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof PlayerEntity target)
                || (clickedPlayer != null && clickedPlayer != target)) {
            return ActionResult.PASS;
        }
        if (bartender.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (bartender instanceof ServerPlayerEntity serverBartender && target instanceof ServerPlayerEntity serverTarget
                && !TimekeeperSnapshotApi.isRewinding(serverBartender.getServerWorld())) {
            feed(serverBartender, serverTarget, stack);
        }
        return ActionResult.CONSUME;
    }

    private static void feed(ServerPlayerEntity bartender, ServerPlayerEntity target, ItemStack stack) {
        // 静语检查必须在任何扣物品、投喂效果和任务收益之前。被拦截的点击仍由投喂处理。
        if (MuzzlerConsumeHandler.blockDelivery(bartender, target, stack, COCKTAIL, BartenderConstants.ROLE_COLOR)) {
            return;
        }

        // 先冻结这一杯及其效果施加者。任务回调可以修改背包和玩家状态，后续只读快照。
        ItemStack drink = stack.copyWithCount(BartenderConstants.FEED_SERVINGS);
        stack.decrementUnlessCreative(BartenderConstants.FEED_SERVINGS, bartender);
        boolean completedTask = MoodTaskApi.completeTask(target, COCKTAIL.task(), true).success();
        WaiterDeliveryEffects.applyDeliveredStackEffects(target, drink, COCKTAIL);
        BartenderPlayerComponent.KEY.get(target).startGlow();
        // 调酒师的代办收入绕过了默认任务收入，需要在此处单独过滤。
        if (completedTask && !ExploiterEconomyHandler.suppress(bartender)) {
            PlayerShopComponent.KEY.get(bartender).addToBalance(BartenderConstants.FEED_TASK_BONUS_COINS);
        }

        // 普通完成任务的提示与金币由 Wathe 发送。这里仅显示成功投喂和是否满足需求。
        bartender.sendMessage(Text.translatable("message.noellesroles.bartender.feed", drink.getName(), target.getDisplayName())
                .withColor(BartenderConstants.ROLE_COLOR), true);
        String targetMessage = completedTask ? "message.noellesroles.bartender.fed_task" : "message.noellesroles.bartender.fed";
        target.sendMessage(Text.translatable(targetMessage, bartender.getDisplayName(), drink.getName())
                .withColor(BartenderConstants.ROLE_COLOR), true);
        recordFeed(bartender, target, drink, completedTask);
    }

    private static void recordFeed(ServerPlayerEntity bartender, ServerPlayerEntity target, ItemStack drink, boolean completedTask) {
        // 使用 Wathe 的 actor/target 与物品字段，身份快照由回放系统统一写入。
        GameRecordManager.EventBuilder event = GameRecordManager.event(GameRecordTypes.GLOBAL_EVENT)
                .actor(bartender)
                .target(target)
                .put("event", NoellesEventIds.BARTENDER_FEED_EVENT.toString())
                .put("item", Registries.ITEM.getId(drink.getItem()).toString())
                .put("item_name", Text.Serialization.toJsonString(drink.getName(), bartender.getRegistryManager()))
                .putBool("completed_task", completedTask);

        // 托盘试剂名由注册它的模组提供，原生毒药仍用 Wathe 的毒药物品翻译。
        var effectId = TrayEffectUtils.getTrayEffectId(drink);
        var effect = effectId == null ? null : TrayEffectRegistry.getByEffectId(effectId);
        TrayEffectReplayInfo display = effect == null ? null : effect.replayDisplay();
        if (display == null && drink.contains(WatheDataComponentTypes.POISONER)) {
            display = new TrayEffectReplayInfo(WatheItems.POISON_VIAL.getTranslationKey(), "Poison");
        }
        if (display != null) {
            event.put("effect_translation_key", display.translationKey()).put("effect_fallback", display.fallback());
        }
        event.record();
    }
}
