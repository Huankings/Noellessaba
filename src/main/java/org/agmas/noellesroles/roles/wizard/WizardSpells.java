package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.api.stamina.PlayerStaminaApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.framing.DelusionPlayerComponent;
import org.agmas.noellesroles.item.WizardWandItem;
import org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload;
import org.agmas.noellesroles.packet.role.wizard.WizardModePayload;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

import static org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload.Kind;

/** 魔杖权限、费用以及瞬发技能。客户端使用同一权限入口绘制准心，所有效果由服务端结算。 */
public final class WizardSpells {
    private WizardSpells() {}

    public static boolean isWizard(PlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.WIZARD);
    }

    public static boolean isDebug(PlayerEntity player) {
        return player.isCreative() && GameFunctions.isPlayerSpectatingOrCreative(player);
    }

    public static boolean isLiving(PlayerEntity player) {
        return player != null && player.isAlive() && GameFunctions.isPlayerAliveAndSurvival(player)
                && !player.isSpectator() && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift()
                && !WizardPlayerComponent.KEY.get(player).isPreparingRevival();
    }

    public static boolean canUse(PlayerEntity player) {
        if (player == null || player.isSpectator()) return false;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
                && (isDebug(player) || (isLiving(player) && isWizard(player)
                && !KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid())));
    }

    /** 背包快捷切换使用存活职业权限；客户端显示和服务端的快捷切换请求共用此判定。 */
    public static boolean canSelectInventoryMode(PlayerEntity player) {
        // 排除创造模式后，canUse 只接受本局存活、未被招募的魔法少女。
        return player != null && !player.isCreative() && canUse(player);
    }

    public static boolean canCast(ServerPlayerEntity player, WizardMode mode, boolean notify) {
        if (!canUse(player) || !player.getMainHandStack().isOf(ModItems.WAND)
                || TimekeeperSnapshotApi.isRewinding(player.getServerWorld())) return false;
        if (isDebug(player)) return true;
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        int ticks = state.cooldown(mode);
        if (ticks > 0 || WizardWorldComponent.KEY.get(player.getServerWorld()).isFloating(player.getUuid(), mode)) {
            if (notify) message(player, "cooldown", seconds(ticks));
            return false;
        }
        if (PlayerShopComponent.KEY.get(player).getCurrencyAmount(WizardConstants.MANA) < mode.cost(state.isRevived())) {
            if (notify) message(player, "not_enough_mana");
            return false;
        }
        return true;
    }

    public static void switchMode(ServerPlayerEntity player, WizardModePayload input) {
        boolean allowed = input.cycle() ? canUse(player) : canSelectInventoryMode(player);
        if (!allowed || player.isUsingItem() || TimekeeperSnapshotApi.isRewinding(player.getServerWorld())) return;
        ItemStack wand = player.getMainHandStack();
        if (!wand.isOf(ModItems.WAND)) {
            if (input.cycle()) return;
            wand = findWand(player);
        }
        if (wand.isEmpty()) return;
        WizardMode mode = input.cycle() ? WizardWandItem.mode(wand).next() : WizardMode.get(input.mode());
        if (mode == null) return;
        wand.set(ModItems.WAND_MODE, mode.ordinal());
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
        message(player, "mode", mode.text());
    }

    public static ItemStack findWand(PlayerEntity player) {
        ItemStack held = player.getMainHandStack();
        if (held.isOf(ModItems.WAND)) return held;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(ModItems.WAND)) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static void cast(ServerPlayerEntity player, WizardMode mode, ItemStack stack) {
        if (!canCast(player, mode, true) || player.getMainHandStack() != stack) return;
        WizardWorldComponent effects = WizardWorldComponent.KEY.get(player.getServerWorld());
        WizardPlayerComponent state = WizardPlayerComponent.KEY.get(player);
        if (mode == WizardMode.FLOAT) {
            EntityHitResult hit = WeaponTargetingApi.getAttackableAlivePlayerTarget(player, WizardConstants.FLOAT_RANGE);
            if (hit == null || !(hit.getEntity() instanceof ServerPlayerEntity target) || !isLiving(target)
                    || !effects.beginFloat(player, target)) {
                // 蓄力完成才判落空。松手取消蓄力无需扣费或添加失败冷却。
                if (!isDebug(player) && !state.isRevived()) state.setCooldown(mode, WizardConstants.FLOAT_MISS_CD);
                player.stopUsingItem();
                message(player, "no_float_target");
                return;
            }
        }
        if (!isDebug(player)) {
            int cost = mode.cost(state.isRevived());
            if (cost > 0) PlayerShopComponent.KEY.get(player).addCurrencyAmount(WizardConstants.MANA, -cost);
            if (mode != WizardMode.FLOAT) state.setCooldown(mode, mode.cooldown(state.isRevived()));
        }
        switch (mode) {
            case ATTACK -> effects.fire(player, stack);
            case HEAL -> heal(player);
            case FLOAT -> { /* 成功的控制已经建立，继续按住才保留。 */ }
            case DISARM -> disarm(player);
            case EXORCISE -> {
                player.stopUsingItem();
                effects.beginExorcism(player);
            }
        }
    }

    private static void heal(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d center = player.getPos();
        PlayerStaminaApi.fillStamina(player);
        sendNearby(world, center, new WizardEffectPayload(Kind.HEAL, player.getId(), 0, 0,
                WizardConstants.HEAL_PARTICLE_TICKS, center, Vec3d.ZERO));
        for (ServerPlayerEntity target : world.getPlayers(other -> WizardSpells.isLiving(other)
                && other.squaredDistanceTo(center) <= WizardConstants.HEAL_RADIUS * WizardConstants.HEAL_RADIUS)) {
            if (target == player && !WizardPlayerComponent.KEY.get(player).isRevived()) continue;
            PlayerPoisonComponent poison = PlayerPoisonComponent.KEY.get(target);
            if (poison.poisonTicks > 0) poison.reset();
            DelusionPlayerComponent delusion = DelusionPlayerComponent.KEY.get(target);
            if (delusion.isActive()) delusion.reset();
            PlayerMoodComponent mood = PlayerMoodComponent.KEY.get(target);
            mood.setMood(mood.getMood() + WizardConstants.HEAL_MOOD);
            PlayerStaminaApi.fillStamina(target);
            message(target, "healed");
            WizardReplay.record(world, WizardReplay.Event.HEAL, player, target.getUuid());
        }
    }

    private static void disarm(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d origin = player.getEyePos();
        // 使用刚收到的玩家视角。LivingEntity 的插值读法会取用于渲染的头部角度，有时比操作落后一 tick。
        Vec3d direction = player.getRotationVector().normalize();
        double minCos = Math.cos(Math.toRadians(WizardConstants.DISARM_ANGLE / 2.0));
        sendNearby(world, origin, new WizardEffectPayload(Kind.DISARM, player.getId(), 0, 0, 0, origin, direction));
        for (ServerPlayerEntity target : world.getPlayers(other -> attackable(player, other))) {
            Box box = target.getBoundingBox();
            // 瞄准玩家碰撞箱任一部分都算命中。以视线在箱附近的最近点处理狭窄扇形的边缘。
            double along = MathHelper.clamp(box.getCenter().subtract(origin).dotProduct(direction), 0.0, WizardConstants.DISARM_RANGE);
            Vec3d line = origin.add(direction.multiply(along));
            Vec3d point = new Vec3d(MathHelper.clamp(line.x, box.minX, box.maxX),
                    MathHelper.clamp(line.y, box.minY, box.maxY), MathHelper.clamp(line.z, box.minZ, box.maxZ));
            Vec3d delta = point.subtract(origin);
            if (delta.lengthSquared() > WizardConstants.DISARM_RANGE * WizardConstants.DISARM_RANGE
                    || (delta.lengthSquared() > 0.0 && delta.normalize().dotProduct(direction) < minCos)
                    || wallBetween(player, origin, point)) continue;

            WizardReplay.record(world, WizardReplay.Event.DISARM_HIT, player, target.getUuid());
            ItemStack held = target.getMainHandStack();
            if (held.isEmpty()) continue;
            ItemStack dropped = held.copy();
            // 只有掉落实体成功创建才移除槽位，避免第三方取消生成时吞物品。
            ItemEntity item = target.dropItem(dropped, true, false);
            if (item == null) continue;
            item.getStack().set(ModItems.WAND_DISARM_LOCK, target.getUuid() + "/" + item.getUuid());
            target.stopUsingItem();
            target.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            target.getInventory().markDirty();
            target.currentScreenHandler.sendContentUpdates();
            WizardReplay.recordItem(world, WizardReplay.Event.DISARM_DROP, player, target.getUuid(), held);
        }
    }

    static boolean attackable(ServerPlayerEntity caster, ServerPlayerEntity target) {
        return target != caster && isLiving(target) && TargetVisibilityApi.canAttackPlayer(caster, target);
    }

    static boolean innocent(Faction faction) {
        return faction == Faction.CIVILIAN || faction == Faction.VIGILANTE;
    }

    static boolean wallBetween(PlayerEntity source, Vec3d start, Vec3d end) {
        return source.getWorld().raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, source)).getType() != HitResult.Type.MISS;
    }

    static void sendNearby(ServerWorld world, Vec3d origin, WizardEffectPayload payload) {
        double squared = WizardConstants.VFX_VIEW_DISTANCE * WizardConstants.VFX_VIEW_DISTANCE;
        for (ServerPlayerEntity viewer : world.getPlayers(player -> player.squaredDistanceTo(origin) <= squared)) {
            ServerPlayNetworking.send(viewer, payload);
        }
    }

    public static int seconds(int ticks) {
        return (ticks + WizardConstants.TICKS_PER_SECOND - 1) / WizardConstants.TICKS_PER_SECOND;
    }

    public static void message(PlayerEntity player, String key, Object... parameters) {
        player.sendMessage(Text.translatable("message.noellesroles.wizard." + key, parameters)
                .withColor(WizardConstants.ROLE_COLOR), true);
    }
}
