package org.agmas.noellesroles.client.roles.muzzler;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.agmas.noellesroles.client.hud.NoellesHudSupport;
import org.agmas.noellesroles.client.input.NoellesClientKeybindings;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbility;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbilityComponent;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConstants;

/** 客户端读本人同步的状态，使用公共能力键的当前绑定绘制右下角提示。 */
public final class MuzzlerStatusHud {
    private MuzzlerStatusHud() {
    }

    public static void register() {
        NoellesHudSupport.registerAliveRole("muzzler/status", NoellesRoleRegistry.MUZZLER, context -> {
            ClientPlayerEntity player = context.player();
            if (!MuzzlerAbility.canCast(player)) return;
            MuzzlerAbilityComponent state = MuzzlerAbilityComponent.KEY.get(player);
            Text line = status(player, state);
            NoellesHudSupport.drawBottomRightLine(context, line, MuzzlerConstants.ROLE_COLOR);
        });
    }

    private static Text status(ClientPlayerEntity player, MuzzlerAbilityComponent state) {
        if (state.cooldown() > 0) {
            return Text.translatable("hud.noellesroles.muzzler.cooldown", secondsLeft(state.cooldown()));
        }

        Text key = NoellesClientKeybindings.getAbilityBind().getBoundKeyLocalizedText();
        if (state.markedTarget() != null) {
            // 目标走出客户端追踪范围时仍用玩家列表中的名字，释放不依赖目标实体留在客户端。
            Text target = NoellesHudSupport.resolvePlayerName(player, state.markedTarget(),
                    Text.translatable("hud.noellesroles.muzzler.target"));
            return Text.translatable("hud.noellesroles.muzzler.release", key, target, secondsLeft(state.markTicks()));
        }
        PlayerEntity target = MuzzlerAbility.findMarkTarget(player);
        return target == null ? Text.translatable("hud.noellesroles.muzzler.no_target")
                : Text.translatable("hud.noellesroles.muzzler.mark", key, target.getDisplayName());
    }

    private static int secondsLeft(int ticks) {
        return Math.ceilDiv(ticks, MuzzlerConstants.TICKS_PER_SECOND);
    }
}
