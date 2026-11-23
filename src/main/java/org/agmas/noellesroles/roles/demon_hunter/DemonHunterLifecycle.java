package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.event.GameEvents;
import dev.doctor4t.wathe.api.event.ShouldDropOnDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.harpymodloader.events.ResetPlayerEvent;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** 职业分配、回合收尾与非法离手临时枪的兜底。 */
public final class DemonHunterLifecycle {
    private DemonHunterLifecycle() {
    }

    public static void onRoleAssigned(PlayerEntity player, Role role) {
        if (role != NoellesRoleRegistry.DEMON_HUNTER) return;

        player.giveItemStack(ModItems.HUNTING_GUN.getDefaultStack());
        // 使用玩家的物品冷却管理器，让开火校验和客户端冷却显示共用同一计时。
        player.getItemCooldownManager().set(ModItems.HUNTING_GUN, DemonHunterConstants.HUNTING_GUN_START_COOLDOWN_TICKS);
    }

    public static void init() {
        ShouldDropOnDeath.EVENT.register((stack, player) -> stack.isOf(ModItems.HUNTING_GUN));
        ResetPlayerEvent.EVENT.register(player -> {
            DemonHunterPlayerComponent.KEY.get(player).clear();
            DemonHunterPsychoHandler.finish(player, false);
        });
        GameEvents.BEFORE_GAME_STOP.register(world -> {
            for (var player : world.getPlayers()) {
                DemonHunterPlayerComponent.KEY.get(player).clear();
                DemonHunterPsychoHandler.finish(player, false);
            }
        });
        // 只追踪进入世界的猎魔临时枪，避免每个世界每 tick 遍历普通掉落物。
        Set<ItemEntity> droppedSessionGuns = new HashSet<>();
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ItemEntity item && DemonHunterPsychoHandler.isGrantedGun(item.getStack())) {
                droppedSessionGuns.add(item);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> droppedSessionGuns.remove(entity));
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (TimekeeperSnapshotApi.isRewinding(world)) return;
            for (var player : world.getPlayers()) {
                if (DemonHunterPsychoHandler.isMomentActive(player)) {
                    DemonHunterNightVision.reconcile(player);
                } else {
                    DemonHunterPsychoHandler.finish(player, true);
                }
            }
            // 移出追踪表后再销毁，避免实体卸载回调重入同一个集合。
            if (droppedSessionGuns.isEmpty()) return;
            var iterator = droppedSessionGuns.iterator();
            var expiredDrops = new ArrayList<ItemEntity>();
            while (iterator.hasNext()) {
                ItemEntity item = iterator.next();
                if (item.getWorld() != world) continue;
                iterator.remove();
                expiredDrops.add(item);
            }
            expiredDrops.forEach(ItemEntity::discard);
        });
    }
}
