package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.registry.NoellesEventIds;

/** 服务端处理侦探的主动玩家查验。 */
public final class DetectiveAbility {
    private DetectiveAbility() {}

    public static void handle(ServerPlayerEntity player) {
        if (!DetectiveTargeting.canInvestigate(player)) {
            return;
        }
        AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(player);
        PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
        if (ability.cooldown > 0 || shop.balance < DetectiveConstants.ABILITY_PRICE) {
            return;
        }
        GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());
        // 能力包只表示按键意图。服务端重新射线，确认命中实际参赛玩家才扣费。
        if (!(DetectiveTargeting.lookedAtPlayer(player) instanceof ServerPlayerEntity target)
                || gameWorld.getAssignedRole(target.getUuid()) == null) {
            return;
        }

        shop.addToBalance(-DetectiveConstants.ABILITY_PRICE);
        ability.setCooldown(DetectiveConstants.ABILITY_COOLDOWN_TICKS);
        // 冻结这次查验的结论。目标事后才击杀时，已经得到的清白结果不会变色。
        boolean bloody = DetectiveWorldComponent.KEY.get(player.getWorld()).hasKilled(target.getUuid());
        DetectivePlayerComponent.KEY.get(player).showTrace(target.getUuid(), bloody);
        Faction color = bloody ? Faction.KILLER : Faction.CIVILIAN;
        String resultKey = bloody ? "tip.noellesroles.detective.bloody" : "tip.noellesroles.detective.clear";
        player.sendMessage(Text.translatable(resultKey, target.getName()).withColor(color.displayColor()), true);
        player.playSoundToPlayer(bloody ? SoundEvents.ENTITY_VILLAGER_NO : SoundEvents.ENTITY_VILLAGER_YES,
                SoundCategory.PLAYERS, DetectiveConstants.FEEDBACK_VOLUME, DetectiveConstants.FEEDBACK_PITCH);

        NbtCompound extra = new NbtCompound();
        extra.putBoolean("bloody", bloody);
        extra.putInt("price", DetectiveConstants.ABILITY_PRICE);
        GameRecordManager.recordSkillUse(player, NoellesEventIds.DETECTIVE_CHECK_EVENT, target, extra);
    }
}
