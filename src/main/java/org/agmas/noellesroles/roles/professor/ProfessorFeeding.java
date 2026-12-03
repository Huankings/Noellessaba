package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.shop.ShopApi;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.bartender.BartenderPlayerComponent;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbility;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 手持与远程投喂都由服务端决定是否消耗试剂、施加效果和写入回放。 */
public final class ProfessorFeeding {
    private ProfessorFeeding() {}

    public static void init() {
        // 优先于撕胶带注册：手持教授试剂对静语者使用时应报告投喂失败。
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> interact(player, hand));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> interact(player, hand));
        UseItemCallback.EVENT.register((player, world, hand) ->
                new TypedActionResult<>(interact(player, hand), player.getStackInHand(hand)));
    }

    static boolean isActiveRound(PlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).getGameStatus() == GameWorldComponent.GameStatus.ACTIVE;
    }

    public static boolean isLivingTarget(PlayerEntity player) {
        // 时间狭缝持有 Wathe 特殊存活授权，因此必须在 Wathe 的存活判定之外再排除。
        return player != null && player.isAlive() && GameFunctions.isPlayerAliveAndSurvival(player)
                && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();
    }

    public static boolean canUseHand(PlayerEntity player) {
        if (player.isSpectator() || TimekeeperPlayerComponent.KEY.get(player).isInTimeRift() || !isActiveRound(player)) return false;
        return isLivingTarget(player) || GameFunctions.isPlayerSpectatingOrCreative(player) && player.isCreative();
    }

    public static boolean canUseRemote(PlayerEntity player) {
        return !player.isSpectator() && isLivingTarget(player) && isActiveRound(player)
                && GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.PROFESSOR);
    }

    public static @Nullable PlayerEntity findTarget(PlayerEntity user) {
        // 两端共用带方块遮挡的射线，只有 Wathe 允许选中及交互的人才算有效近身目标。
        if (ProjectileUtil.getCollision(user, entity -> entity instanceof PlayerEntity target
                && target != user && isLivingTarget(target)
                && TargetVisibilityApi.canTargetPlayer(user, target)
                && TargetVisibilityApi.canInteractWithPlayer(user, target),
                ProfessorConstants.FEED_RANGE) instanceof EntityHitResult hit
                && hit.getEntity() instanceof PlayerEntity target) {
            return target;
        }
        return null;
    }

    private static ActionResult interact(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        ProfessorReagent reagent = ProfessorReagent.findHandReagent(stack);
        if (reagent == null || !canUseHand(player)) return ActionResult.PASS;
        boolean debug = GameFunctions.isPlayerSpectatingOrCreative(player);
        if (!debug && player.getItemCooldownManager().isCoolingDown(reagent.item())) return ActionResult.FAIL;
        PlayerEntity aimed = findTarget(player);
        PlayerEntity target = aimed == null ? player : aimed;

        if (player.getWorld().isClient()) return ActionResult.SUCCESS;
        if (player instanceof ServerPlayerEntity actor && target instanceof ServerPlayerEntity recipient
                && isLivingTarget(recipient) && !TimekeeperSnapshotApi.isRewinding(actor.getServerWorld())) {
            if (MuzzlerAbility.isSilenced(recipient)) {
                notifySilenced(actor, recipient, reagent, false);
            } else {
                boolean professor = GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.PROFESSOR);
                stack.decrementUnlessCreative(ProfessorConstants.SERVINGS, actor);
                if (professor) ProfessorReplay.log(ProfessorReplay.Kind.FEED, actor, recipient.getUuid(), reagent);
                apply(actor, recipient, reagent, professor);
            }
        }
        return ActionResult.CONSUME;
    }

    public static void remote(ServerPlayerEntity actor, UUID targetId, ProfessorReagent reagent) {
        if (!canUseRemote(actor) || TimekeeperSnapshotApi.isRewinding(actor.getServerWorld())) return;
        ProfessorCooldownComponent cooldown = ProfessorCooldownComponent.KEY.get(actor);
        if (cooldown.ticks() > 0) return;

        GameWorldComponent game = GameWorldComponent.KEY.get(actor.getWorld());
        if (game.getAssignedRole(targetId) == null) return;
        ServerPlayerEntity target = actor.getServer().getPlayerManager().getPlayer(targetId);
        if (target == null || target.getWorld() != actor.getWorld()) {
            fail(actor, cooldown, targetId, reagent, ProfessorReplay.Kind.UNAVAILABLE);
            return;
        }
        if (!isLivingTarget(target)) {
            fail(actor, cooldown, targetId, reagent, ProfessorReplay.Kind.DEAD);
            return;
        }
        // 静语优先于试剂短缺，避免客户端和服务端对同一次失败给出不同原因。
        if (MuzzlerAbility.isSilenced(target)) {
            notifySilenced(actor, target, reagent, true);
            fail(actor, cooldown, targetId, reagent, ProfessorReplay.Kind.SILENCED);
            return;
        }

        ItemStack stack = actor.getInventory().main.stream()
                .filter(candidate -> candidate.isOf(reagent.item())).findFirst()
                .orElseGet(() -> actor.getOffHandStack().isOf(reagent.item()) ? actor.getOffHandStack() : ItemStack.EMPTY);
        if (stack.isEmpty()) {
            fail(actor, cooldown, targetId, reagent, ProfessorReplay.Kind.MISSING);
            return;
        }

        // 先设置冷却并消耗背包物品，随后触发状态和广播；同 tick 的第二个请求无法重复结算。
        cooldown.setTicks(ProfessorConstants.REMOTE_SUCCESS_TICKS);
        stack.decrement(ProfessorConstants.SERVINGS);
        actor.getInventory().markDirty();
        actor.currentScreenHandler.sendContentUpdates();
        ProfessorReplay.log(ProfessorReplay.Kind.REMOTE, actor, targetId, reagent);
        ShopApi.playBuySound(actor);
        apply(actor, target, reagent, true);
    }

    private static void apply(ServerPlayerEntity actor, ServerPlayerEntity target, ProfessorReagent reagent, boolean professor) {
        target.getServerWorld().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_GENERIC_DRINK, SoundCategory.PLAYERS,
                ProfessorConstants.DRINK_VOLUME, ProfessorConstants.DRINK_PITCH);
        switch (reagent) {
            case TRUTH -> ProfessorTruth.reveal(actor, target, professor);
            // 远程防御是托盘流程的唯一额外入口，复用同一个一层护盾而不叠层。
            case DEFENSE -> BartenderPlayerComponent.KEY.get(target).giveArmor();
            default -> ProfessorEffectComponent.KEY.get(target).apply(reagent, actor.getUuid(), professor);
        }
    }

    private static void fail(ServerPlayerEntity actor, ProfessorCooldownComponent cooldown, UUID target,
                             ProfessorReagent reagent, ProfessorReplay.Kind kind) {
        cooldown.setTicks(ProfessorConstants.REMOTE_FAILURE_TICKS);
        ProfessorReplay.log(kind, actor, target, reagent);
        if (kind != ProfessorReplay.Kind.SILENCED) {
            notify(actor, "remote_" + kind.suffix(), reagent.item().getName());
        }
    }

    private static void notifySilenced(ServerPlayerEntity actor, ServerPlayerEntity target, ProfessorReagent reagent, boolean remote) {
        notify(actor, remote ? "remote_silenced" : "hand_silenced", target.getDisplayName(), reagent.item().getName());
    }

    private static void notify(ServerPlayerEntity player, String key, Object... args) {
        player.sendMessage(Text.translatable("message.noellesroles.professor." + key, args)
                .withColor(ProfessorConstants.ROLE_COLOR), true);
    }
}
