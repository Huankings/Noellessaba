package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeProfile;
import dev.doctor4t.wathe.api.psycho.PsychoVisualSettings;
import dev.doctor4t.wathe.index.WatheSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.NoellesRolesSounds;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;

/** Wathe 管理疯魔护盾和时长，猎魔人负责将带有同一 profile 标记的左枪放进副手。 */
public final class DemonHunterPsychoHandler {
    public static final Identifier PROFILE_ID = NoellesRolesCore.id("demon_hunting_time");

    private DemonHunterPsychoHandler() {
    }

    public static void init() {
        PsychoModeApi.registerProfile(PsychoModeProfile.builder(PROFILE_ID)
                .nameTranslationKey("psycho_mode.noellesroles.demon_hunter")
                .shieldNameTranslationKey("psycho_mode.noellesroles.demon_hunter.shield")
                .shieldSourceId(NoellesEventIds.DEMON_MOMENT_SHIELD)
                .endEventId(Wathe.id("psycho_mode_end"))
                .cooldownItem(ModItems.DEMON_HUNTING_TIME)
                .durationTicks(DemonHunterConstants.MOMENT_DURATION)
                .armour(DemonHunterConstants.MOMENT_ARMOUR)
                .grantItem(ModItems.DEMON_HUNTING_RIGHT_GUN.getDefaultStack())
                // 允许切换回工具；临时枪有来源标记和单独的槽位/有效期检查。
                .lockHotbar(false)
                .meleeKill(false, dev.doctor4t.wathe.game.GameConstants.DeathReasons.BAT)
                .shieldSound(WatheSounds.ITEM_PSYCHO_ARMOUR)
                .backgroundSound(NoellesRolesSounds.AMBIENT_DEMON_HUNTER, true)
                .visualSettings(PsychoVisualSettings.skin(NoellesRolesCore.id("textures/entity/demon_hunter.png"),
                        NoellesRolesCore.id("textures/entity/demon_hunter_thin.png"), true))
                .build());
    }

    public static boolean start(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity server) || !DemonHunterRules.isPlaying(player)
                || !DemonHunterRules.isHunter(player) || DemonHunterRules.isRewinding(player)
                || DemonHunterPlayerComponent.isRooted(player) || PsychoModeApi.isActive(player)
                || player.getItemCooldownManager().isCoolingDown(ModItems.DEMON_HUNTING_TIME)
                || KillerQueenWorldComponent.KEY.get(player.getWorld()).isRecruited(player.getUuid())) return false;
        if (!player.getOffHandStack().isEmpty()) {
            player.sendMessage(Text.translatable("message.noellesroles.demon_moment.offhand"), true);
            return false;
        }
        var profile = PsychoModeApi.getProfile(PROFILE_ID);
        if (profile == null || !PsychoModeApi.start(player, profile)) {
            player.sendMessage(Text.translatable("message.noellesroles.demon_moment.hotbar"), true);
            return false;
        }
        ItemStack left = ModItems.DEMON_HUNTING_LEFT_GUN.getDefaultStack();
        PsychoModeApi.markGrantedItem(profile, left);
        player.setStackInHand(Hand.OFF_HAND, left);
        // Wathe 会选择自动授予的右枪槽位，未锁栏时显式同步该选择。
        server.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(player.getInventory().selectedSlot));
        player.getItemCooldownManager().remove(ModItems.DEMON_HUNTING_LEFT_GUN);
        player.getItemCooldownManager().remove(ModItems.DEMON_HUNTING_RIGHT_GUN);
        player.getItemCooldownManager().set(ModItems.DEMON_HUNTING_TIME, DemonHunterConstants.MOMENT_COOLDOWN);
        // 完整启动后才发放夜视，持续时间与刚启动的疯魔 profile 一致。
        DemonHunterNightVision.reconcile(player);
        player.playerScreenHandler.sendContentUpdates();
        DemonHunterReplay.record(NoellesEventIds.DEMON_MOMENT_START, server, null);
        return true;
    }

    /** 体力、心情和夜视统一按当前同步的 profile 及参赛状态生效。 */
    public static boolean isMomentActive(PlayerEntity player) {
        return PsychoModeApi.isActive(player, PROFILE_ID) && DemonHunterRules.isPlaying(player)
                && DemonHunterRules.isHunter(player);
    }

    public static void finish(PlayerEntity player, boolean replay) {
        if (PsychoModeApi.isActive(player, PROFILE_ID)) PsychoModeApi.stop(player, replay);
        DemonHunterNightVision.clear(player);
        // 自然结束走 Wathe；兜底清理副手、已转移回其它栏位的临时副本，保留同类型未标记物品。
        if (!PsychoModeApi.isActive(player, PROFILE_ID)) {
            for (int slot = 0; slot < player.getInventory().size(); slot++) {
                if (isGrantedGun(player.getInventory().getStack(slot))) {
                    player.getInventory().setStack(slot, ItemStack.EMPTY);
                }
            }
        }
    }

    public static boolean isGrantedGun(ItemStack stack) {
        return DemonHunterGunHandler.isDualGun(stack) && PsychoModeApi.isGrantedForProfile(stack, PROFILE_ID);
    }
}
