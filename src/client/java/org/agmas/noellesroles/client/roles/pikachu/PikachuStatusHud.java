package org.agmas.noellesroles.client.roles.pikachu;

import dev.doctor4t.wathe.api.blackout.BlackoutApi;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.agmas.noellesroles.client.hud.NoellesHudSupport;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.pikachu.PikachuAbility;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;
import org.agmas.noellesroles.roles.pikachu.PikachuPlayerComponent;
import org.agmas.noellesroles.roles.pikachu.PikachuSkill;

import java.util.List;

public final class PikachuStatusHud {
    private static final String PREFIX = "hud.noellesroles.pikachu.";

    private PikachuStatusHud() {}

    public static void register() {
        NoellesHudSupport.registerAliveRole("roles/pikachu/status", NoellesRoleRegistry.PIKACHU, context -> {
            var player = context.player();
            if (!PikachuAbility.canSelect(player)) return;
            PikachuPlayerComponent state = PikachuPlayerComponent.KEY.get(player);
            NoellesHudSupport.drawBottomRightLines(context,
                    List.of(currentSkill(state.selected()), hint(player, state)), PikachuConstants.ROLE_COLOR);
        });
    }

    public static Text currentSkill(PikachuSkill skill) {
        return Text.translatable(PREFIX + "selected", skill.text());
    }

    private static Text hint(ClientPlayerEntity player, PikachuPlayerComponent state) {
        // 招募提示总在第二行显示，优先于冷却、距离和余额；客户端以皇后组件的同步标记为准。
        if (PikachuAbility.isRecruited(player)) return Text.translatable(PREFIX + "recruited");
        PikachuSkill skill = state.selected();
        int ticks = state.cooldown(skill);
        if (ticks > 0) {
            return Text.translatable(PREFIX + "cooldown", Math.ceilDiv(ticks, GameConstants.getInTicks(0, 1)));
        }

        String blocked = switch (skill) {
            case ATTACK -> PikachuAbility.aim(player) == null ? "out_of_range" : null;
            case STUN -> !state.hasRangeTarget() ? "no_near_player" : null;
            case SEEK -> !state.hasRangeTarget() ? "no_far_player" : null;
            case CHARGE -> !BlackoutApi.isActive(player.getWorld()) ? "no_blackout" : null;
        };
        if (blocked != null) return Text.translatable(PREFIX + blocked);
        if (PlayerShopComponent.KEY.get(player).getCurrencyAmount(PikachuConstants.VOLT) < skill.cost()) {
            return Text.translatable(PREFIX + "need_volt", skill.cost(), PikachuConstants.VOLT_ICON, skill.text());
        }

        return Text.translatable(PREFIX + "ready", NoellesClientKeybindings.getAbilityBind().getBoundKeyLocalizedText(), skill.text());
    }
}
