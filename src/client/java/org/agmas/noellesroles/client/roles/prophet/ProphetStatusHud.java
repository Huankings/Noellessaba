package org.agmas.noellesroles.client.roles.prophet;

import dev.doctor4t.wathe.api.client.gui.RoleNameHudApi;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import net.minecraft.text.Text;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.client.hud.NoellesHudSupport;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.prophet.ProphetConstants;
import org.agmas.noellesroles.roles.prophet.ProphetPlayerComponent;
import org.agmas.noellesroles.roles.prophet.ProphetSearchComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * 先知右下角 HUD。
 */
public final class ProphetStatusHud {
    private ProphetStatusHud() {
    }

    public static void register() {
        NoellesHudSupport.registerAliveRole("roles/prophet/status", NoellesRoleRegistry.PROPHET, context -> {
            ProphetPlayerComponent prophet = ProphetPlayerComponent.KEY.get(context.player());
            AbilityPlayerComponent ability = AbilityPlayerComponent.KEY.get(context.player());
            PlayerShopComponent shop = PlayerShopComponent.KEY.get(context.player());

            Text unknown = Text.translatable("message.noellesroles.prophet.unknown_player");
            List<Text> lines = new ArrayList<>();
            // 上方先排最新查询，过期行由组件删除，HUD 由下往上重新布局。
            if (!TimekeeperWorldComponent.KEY.get(context.player().getWorld()).isRewinding()) {
                for (var search : ProphetSearchComponent.KEY.get(context.player()).visibleSearches()) {
                    var faction = RoleNameHudApi.defaultAffiliationLine(search.faction());
                    lines.add(Text.translatable("tip.prophet.faction_count", faction.text(), search.count())
                            .withColor(faction.color()));
                }
            }
            if (prophet.hasMarkedTarget()) {
                lines.add(Text.translatable(
                        "tip.prophet.target_marked",
                        NoellesHudSupport.resolvePlayerName(context.player(), prophet.getMarkedTarget(), unknown)
                ));
            } else {
                lines.add(Text.translatable("tip.prophet.random_reveal"));
            }

            if (ability.cooldown > 0) {
                lines.add(Text.translatable("tip.noellesroles.cooldown", ProphetConstants.cooldownSeconds(ability.cooldown)));
            } else if (shop.balance < ProphetConstants.REVEAL_COST) {
                lines.add(Text.translatable("tip.prophet.not_enough_money", ProphetConstants.REVEAL_COST));
            } else {
                lines.add(Text.translatable("tip.prophet.use", NoellesClientKeybindings.getAbilityBind().getBoundKeyLocalizedText()));
            }

            NoellesHudSupport.drawBottomRightLines(context, lines, NoellesRoleRegistry.PROPHET.color());
        });
    }
}
