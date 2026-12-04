package org.agmas.noellesroles.client.appearance.roles.detective;

import org.agmas.noellesroles.registry.NoellesRoleRegistry;

import dev.doctor4t.wathe.api.client.gui.RoleNameHudApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.client.appearance.NoellesAppearanceSupport;
import org.agmas.noellesroles.roles.detective.DetectiveConstants;
import org.agmas.noellesroles.roles.detective.DetectiveTargeting;

/**
 * 侦探准心目标能力提示。
 */
public final class DetectiveTargetHudHandler {
    private DetectiveTargetHudHandler() {
    }

    public static void register() {
        RoleNameHudApi.registerAdditionalLine(
                NoellesAppearanceSupport.id("role_name/detective_target"),
                RoleNameHudApi.DEFAULT_PRIORITY,
                context -> {
                    ClientPlayerEntity player = context.player();
                    GameWorldComponent gameWorld = GameWorldComponent.KEY.get(player.getWorld());
                    if (!DetectiveTargeting.canInvestigate(player)) {
                        return null;
                    }

                    PlayerEntity target = context.targetPlayer();
                    if (target == null
                            || DetectiveTargeting.lookedAtPlayer(player) != target
                            || gameWorld.getAssignedRole(target.getUuid()) == null
                            || NoellesClientKeybindings.getAbilityBind() == null) {
                        return null;
                    }

                    AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(player);
                    PlayerShopComponent shop = PlayerShopComponent.KEY.get(player);
                    if (ability.cooldown > 0 || shop.balance < DetectiveConstants.ABILITY_PRICE) {
                        return null;
                    }

                    /*
                     * 这里沿用 Wathe RoleNameHudApi 已算好的准心目标，只负责显示提示。
                     * 侦探实际调查仍在服务端 DetectiveAbility 内重新做射线校验，客户端提示不会成为可信数据。
                     */
                    Text targetInfo = Text.translatable(
                            "hud.noellesroles.detective.target",
                            NoellesClientKeybindings.getAbilityBind().getBoundKeyLocalizedText()
                    ).withColor(NoellesRoleRegistry.DETECTIVE.color());
                    return RoleNameHudApi.AdditionalLine.below(
                            targetInfo,
                            NoellesRoleRegistry.DETECTIVE.color(),
                            DetectiveConstants.TARGET_HINT_SCALE
                    );
                }
        );
    }
}
