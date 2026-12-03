package org.agmas.noellesroles.client.instinct.roles.professor;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.bartender.BartenderPlayerComponent;
import org.agmas.noellesroles.roles.professor.ProfessorConstants;
import org.agmas.noellesroles.roles.professor.ProfessorEffectComponent;
import org.agmas.noellesroles.roles.professor.ProfessorFeeding;
import org.agmas.noellesroles.roles.professor.ProfessorReagent;

/** 教授对效果的透视、透视试剂持有者的全员描边和隐身屏蔽在各自优先级登记。 */
public final class ProfessorInstinctHandler {
    private ProfessorInstinctHandler() {}

    public static void register() {
        InstinctApi.registerHighlight(NoellesRolesCore.id("professor_invisibility_hide"), ProfessorConstants.INSTINCT_HIDE_PRIORITY,
                (viewer, target) -> blocksOutline(viewer, target)
                        ? InstinctApi.HighlightResult.hide() : InstinctApi.HighlightResult.pass());
        InstinctApi.registerHighlight(NoellesRolesCore.id("professor_reagent_color"), ProfessorConstants.INSTINCT_COLOR_PRIORITY,
                ProfessorInstinctHandler::highlight);
    }

    public static boolean blocksOutline(PlayerEntity viewer, Entity target) {
        if (!(target instanceof PlayerEntity player) || !canUseReagentOutline(viewer, player)
                || !ProfessorEffectComponent.KEY.get(player).has(ProfessorReagent.INVISIBILITY)) return false;
        var role = GameWorldComponent.KEY.get(viewer.getWorld()).getRole(viewer);
        return role == null || (role != NoellesRoleRegistry.PROFESSOR
                && role.getFaction() != Faction.CIVILIAN && role.getFaction() != Faction.VIGILANTE);
    }

    private static InstinctApi.HighlightResult highlight(PlayerEntity viewer, Entity target) {
        if (!(target instanceof PlayerEntity player) || !canUseReagentOutline(viewer, player)) {
            return InstinctApi.HighlightResult.pass();
        }
        // 喝下透视试剂后，各允许显示的目标统一使用透视试剂色。
        if (ProfessorEffectComponent.KEY.get(viewer).has(ProfessorReagent.INSTINCT)) {
            return InstinctApi.HighlightResult.color(ProfessorConstants.INSTINCT_COLOR);
        }
        if (!GameWorldComponent.KEY.get(viewer.getWorld()).isRole(viewer, NoellesRoleRegistry.PROFESSOR)) {
            return InstinctApi.HighlightResult.pass();
        }
        if (BartenderPlayerComponent.KEY.get(player).armor > 0) {
            return InstinctApi.HighlightResult.color(ProfessorConstants.DEFENSE_COLOR);
        }
        var reagent = ProfessorEffectComponent.KEY.get(player).latest();
        return reagent == null ? InstinctApi.HighlightResult.pass() : InstinctApi.HighlightResult.color(reagent.color());
    }

    private static boolean canUseReagentOutline(PlayerEntity viewer, PlayerEntity target) {
        return viewer != target && ProfessorFeeding.isLivingTarget(viewer) && ProfessorFeeding.isLivingTarget(target)
                && GameWorldComponent.KEY.get(viewer.getWorld()).isRunning();
    }
}
