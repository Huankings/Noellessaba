package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.api.combat.KnifeAttackApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.index.WatheItems;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 两端只读取 Wathe 同步的职业，保留本体的匕首动作、伤害、冷却和回放。 */
public final class MuzzlerKnifeSoundHandler {
    private MuzzlerKnifeSoundHandler() {
    }

    public static void init() {
        KnifeAttackApi.registerSoundRule(NoellesRolesCore.id("muzzler/knife_sound"), KnifeAttackApi.DEFAULT_PRIORITY,
                context -> {
                    GameWorldComponent game = GameWorldComponent.KEY.get(context.attacker().getWorld());
                    if (context.stack().isOf(WatheItems.KNIFE)
                            && game.isRole(context.attacker(), NoellesRoleRegistry.MUZZLER)
                            && (context.phase() == KnifeAttackApi.SoundPhase.PREPARE
                            || context.target() instanceof PlayerEntity)) {
                        return KnifeAttackApi.SoundResult.MUTE;
                    }
                    return KnifeAttackApi.SoundResult.PASS;
                });
    }
}
