package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.hit.EntityHitResult;
import org.agmas.noellesroles.packet.role.demon_hunter.DemonHunterShotC2S;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunHandler;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunItem;

/** 像 Wathe 左轮一样，在本地点击时选定准心目标并立即表现后坐力。 */
public final class DemonHunterGunInput {
    private DemonHunterGunInput() {
    }

    public static void register() {
        DemonHunterGunItem.setClientShotHandler((player, hand, stack) -> {
            if (!ClientPlayNetworking.canSend(DemonHunterShotC2S.ID)) return;

            // 使用准心同源的 ATTACK 射线，保留 Wathe 的目标覆写与伪装规则。
            var target = WeaponTargetingApi.resolveAttackableGunTarget(player, stack, DemonHunterGunHandler.range(stack));
            int targetId = target instanceof EntityHitResult hit
                    ? hit.getEntity().getId() : DemonHunterConstants.MISSED_SHOT_TARGET;
            ClientPlayNetworking.send(new DemonHunterShotC2S(targetId, hand, stack.getItem()));
            player.setPitch(player.getPitch() - DemonHunterConstants.GUN_RECOIL_DEGREES);
        });
    }
}
