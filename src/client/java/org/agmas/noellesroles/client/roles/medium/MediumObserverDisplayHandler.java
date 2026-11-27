package org.agmas.noellesroles.client.roles.medium;

import dev.doctor4t.wathe.api.client.appearance.ObserverRoleDisplayApi;
import dev.doctor4t.wathe.api.client.appearance.PlayerAppearanceApi;
import dev.doctor4t.wathe.api.client.gui.RoleNameHudApi;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.text.Text;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumBodyColorComponent;
import org.agmas.noellesroles.roles.medium.MediumConstants;

/** 灵媒观察者身份和关系提示，全部通过 Wathe 公开 provider 接入。 */
public final class MediumObserverDisplayHandler {
    private MediumObserverDisplayHandler() {}

    public static void register() {
        ObserverRoleDisplayApi.registerPlayerDisplay(NoellesRolesCore.id("medium/observer_identity"),
                MediumConstants.OBSERVER_DISPLAY_PRIORITY, context -> {
                    if (!MediumConstants.OVERRIDE_OBSERVER_ROLE_DISPLAY) return null;
                    var appearance = MediumClient.possession(context.target().getUuid());
                    if (appearance == null) return null;
                    // 职业名、职业色和阵营统一使用灵媒，Harpy 根据该 UUID 读取灵媒身体词条。
                    return new ObserverRoleDisplayApi.PlayerDisplay(NoellesRoleRegistry.MEDIUM, appearance.medium());
                });
        ObserverRoleDisplayApi.registerBodyColor(NoellesRolesCore.id("medium/original_body_color"),
                MediumConstants.OBSERVER_DISPLAY_PRIORITY, context -> {
                    if (!MediumConstants.PRESERVE_SOUL_BODY_ROLE_COLOR || context.body().isSynthetic()) return null;
                    // 读取接受召唤前冻结的显示色，解除附身或 owner 离线后仍由这具尸体保存。
                    return MediumBodyColorComponent.KEY.get(context.body()).getSavedColor();
                });
        RoleNameHudApi.registerAdditionalLine(NoellesRolesCore.id("role_name/medium/observer_possession"),
                MediumConstants.OBSERVER_STATUS_PRIORITY, context -> {
                    if (!GameFunctions.isPlayerSpectatingOrCreative(context.player())
                            || context.targetPlayer() == null) return null;
                    var appearance = MediumClient.possession(context.targetPlayer().getUuid());
                    if (appearance == null) return null;
                    String soulName = PlayerAppearanceApi.resolveOriginalPlayerName(appearance.soul());
                    if (soulName == null) return null;
                    // 复用 Wathe 的真实账号名及缓存兜底，目标显示名此时已被伪装成灵媒名字。
                    return RoleNameHudApi.AdditionalLine.below(
                            Text.translatable("hud.noellesroles.medium.observer_possessed_by", soulName),
                            MediumConstants.ROLE_COLOR, MediumConstants.OBSERVER_STATUS_SCALE);
                });
    }
}
