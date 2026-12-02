package org.agmas.noellesroles.roles.assassin;

import dev.doctor4t.wathe.api.combat.GunShotApi;
import dev.doctor4t.wathe.api.combat.GunShotContext;
import dev.doctor4t.wathe.api.combat.GunShotResult;
import dev.doctor4t.wathe.api.combat.RevolverPenaltyContext;
import dev.doctor4t.wathe.api.mood.PlayerMoodReductionApi.MoodReductionCause;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.util.GunDropPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/**
 * 无声左轮的服务端开火接管。
 *
 * <p>无声效果只是不调用 Wathe 的默认 click/shoot 声音；
 * 命中回放、枪口同步、击杀和冷却仍走 GunShotContext 的公共入口。</p>
 */
public final class AssassinGunHandler {
    /** 无声左轮沿用原有服务端命中验证范围。 */
    private static final double SILENCED_REVOLVER_HIT_RANGE = 65.0D;
    /** 掉枪后的拾取延迟，保持与普通左轮相同。 */
    public static final int SILENCED_REVOLVER_PICKUP_DELAY = 10;
    private static boolean initialized = false;

    private AssassinGunHandler() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        GunShotApi.registerShotHandler(
                NoellesRolesCore.id("silenced_revolver"),
                GunShotApi.DEFAULT_PRIORITY,
                AssassinGunHandler::handleShot
        );
    }

    private static GunShotResult handleShot(GunShotContext context) {
        // 只接管刺客无声左轮；普通左轮仍回到 Wathe 默认逻辑。
        if (!context.stack().isOf(ModItems.SILENCED_REVOLVER)) {
            return GunShotResult.PASS;
        }
        if (context.isCoolingDown()) {
            return GunShotResult.HANDLED;
        }

        PlayerEntity target = context.alivePlayerTarget(SILENCED_REVOLVER_HIT_RANGE, false);
        if (target != null) {
            /*
             * 无声左轮虽然不播放枪声，但仍应记录命中和走统一死亡入口。
             * 这样死亡保护、疯魔盾、赏金、时间狭缝和尸体回调都会照常触发。
             */
            context.recordGunHit(target);
            applySilencedRevolverHitPenalty(context.shooter(), target, context.stack());
            if (context.killTarget(target) && !context.isCreative()) {
                dropSilencedRevolverAfterInnocentKill(context.shooter(), target);
            }
        }

        context.sendMuzzle();
        if (!context.isCreative()) {
            context.applyCooldown(GameConstants.ITEM_COOLDOWNS.getOrDefault(ModItems.SILENCED_REVOLVER, 0));
        }
        return GunShotResult.HANDLED;
    }

    /**
     * 存活的无辜射手命中其它无辜玩家时立刻结算 SAN。
     * 护盾和免死仍可拦住击杀；假心情类型完全交给 Wathe 原有心情组件处理。
     */
    public static void applySilencedRevolverHitPenalty(ServerPlayerEntity shooter, PlayerEntity target, ItemStack stack) {
        GameWorldComponent game = GameWorldComponent.KEY.get(shooter.getWorld());
        if (shooter == target || !GameFunctions.isPlayerAliveAndSurvival(shooter)
                || !GameFunctions.isPlayerAliveAndSurvival(target) || !game.isInnocent(shooter)
                || !GunShotApi.shouldApplyInnocentRevolverPenalty(
                        new RevolverPenaltyContext(shooter, target, stack, game, game.isInnocent(target)))) return;

        PlayerMoodComponent.KEY.get(shooter).setMoodWithCause(
                GameConstants.GUN_FRIENDLY_FIRE_PENALTY_MOOD, MoodReductionCause.GUN_FRIENDLY_FIRE_PENALTY);
    }

    public static void dropSilencedRevolverAfterInnocentKill(ServerPlayerEntity player, PlayerEntity target) {
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(target.getWorld());
        if (!gameWorld.isInnocent(target)) {
            return;
        }

        /*
         * 确认击杀无辜者后仍掉自己的无声左轮，物品继续走 Wathe 枪械标签的统一拾取判定。
         */
        player.getInventory().remove(stack -> stack.isOf(ModItems.SILENCED_REVOLVER), 1, player.getInventory());
        player.playerScreenHandler.sendContentUpdates();
        ItemEntity droppedGun = player.dropItem(ModItems.SILENCED_REVOLVER.getDefaultStack(), false, false);
        if (droppedGun != null) {
            droppedGun.setPickupDelay(SILENCED_REVOLVER_PICKUP_DELAY);
            droppedGun.setThrower(player);
        }
        ServerPlayNetworking.send(player, new GunDropPayload());
    }
}
