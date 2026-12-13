package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.NoellesRolesEntities;
import org.agmas.noellesroles.roles.bounty_hunter.BountyHunterPlayerComponent;
import org.agmas.noellesroles.roles.controller.ControllerPlayerComponent;
import org.agmas.noellesroles.roles.convener.ConvenerDisguiseComponent;
import org.agmas.noellesroles.roles.convener.ConvenerMomentumComponent;
import org.agmas.noellesroles.roles.convener.ConvenerPlayerComponent;
import org.agmas.noellesroles.roles.jason.JasonAbilityManager;
import org.agmas.noellesroles.roles.kidnapper.KidnapperComponent;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainMomentManager;
import org.agmas.noellesroles.roles.magician.MagicianPlaybackManager;
import org.agmas.noellesroles.roles.magician.MagicianPlayerComponent;
import org.agmas.noellesroles.roles.morphling.MorphlingPlayerComponent;
import org.agmas.noellesroles.roles.myers.MyersPlayerComponent;
import org.agmas.noellesroles.roles.outlaw.OutlawManager;
import org.agmas.noellesroles.roles.phantom.PhantomPlayerComponent;
import org.agmas.noellesroles.roles.stalker.StalkerPlayerComponent;
import org.agmas.noellesroles.roles.thief.ThiefAllayEntity;
import org.agmas.noellesroles.roles.thief.ThiefPlayerComponent;
import java.util.Set;
import static org.agmas.noellesroles.registry.NoellesRoleRegistry.*;

/** 只撤销本人拥有的持续能力，普通物品、词条、其他玩家施加的效果及独立延迟伤害保持原状。 */
final class FriskConversionCleanup {
    private FriskConversionCleanup() {}

    static void release(ServerPlayerEntity player, Role old) {
        var world = player.getServerWorld();
        var id = player.getUuid();
        // Wathe 根据发放来源回收临时物品；绝不按 Item 类型清背包。
        if (PsychoModeApi.isActive(player)) PsychoModeApi.stop(player, true);
        if (old == MAGICIAN) {
            MagicianPlaybackManager.stopPlaybackSilently(player);
            MagicianPlayerComponent.KEY.get(player).reset();
        } else if (old == OUTLAW) {
            // 此入口只释放亡命倒计时、减速与时刻占用，不发起死亡。
            OutlawManager.markOutlawDeath(player);
        } else if (old == LICENSED_VILLAIN) {
            LicensedVillainMomentManager.finishMoment(player, true);
        } else if (old == KILLER_QUEEN) {
            var state = KillerQueenWorldComponent.KEY.get(world);
            state.finishPsychoSession(id);
            state.clearSuspendedPsycho(id);
            for (var marked : Set.copyOf(state.getMarkedTargets(id))) state.removeMarker(id, marked);
            for (var recruit : Set.copyOf(state.getRecruitedPlayers())) {
                var binding = state.getRecruitment(recruit);
                if (binding != null && id.equals(binding.queen())) state.clearRecruitment(recruit);
            }
        } else if (old == CONTROLLER) {
            var control = ControllerPlayerComponent.KEY.get(player);
            if (control.isPossessing()) control.releasePossession(false);
            control.reset();
        } else if (old == KIDNAPPER) {
            for (var other : world.getPlayers()) {
                var state = KidnapperComponent.KEY.get(other);
                if (id.equals(state.controllerUUID)) state.reset();
            }
        } else if (old == THIEF) {
            world.getEntitiesByType(NoellesRolesEntities.THIEF_ALLAY_ENTITY_TYPE, allay -> id.equals(allay.getOwnerUuid()))
                    .forEach(ThiefAllayEntity::discardSilently);
            ThiefPlayerComponent.KEY.get(player).reset();
        } else if (old == CONVENER) {
            ConvenerDisguiseComponent.KEY.get(player).clearDisguise();
            ConvenerMomentumComponent.KEY.get(player).reset();
            ConvenerPlayerComponent.KEY.get(player).reset();
        } else if (old == JASON) {
            JasonAbilityManager.resetPlayer(player);
        } else if (old == MYERS) {
            MyersPlayerComponent.KEY.get(player).reset();
        } else if (old == MORPHLING) {
            MorphlingPlayerComponent.KEY.get(player).stopMorph();
        } else if (old == PHANTOM) {
            PhantomPlayerComponent.KEY.get(player).releaseForRoleChange();
        } else if (old == STALKER) {
            StalkerPlayerComponent.KEY.get(player).reset();
        } else if (old == BOUNTY_HUNTER) {
            BountyHunterPlayerComponent.KEY.get(player).stopBountyMode(false);
        }
    }
}
