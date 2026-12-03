package org.agmas.noellesroles.client.roles.professor;

import dev.doctor4t.wathe.api.client.gui.CrosshairHudApi;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.professor.ProfessorFeeding;
import org.agmas.noellesroles.roles.professor.ProfessorReagent;

/** 里外两端都用同一个投喂射线；准心反馈表示目标成立，静语失败仍由服务端提示。 */
public final class ProfessorCrosshair {
    private ProfessorCrosshair() {}

    public static void register() {
        CrosshairHudApi.registerProvider(NoellesRolesCore.id("crosshair/professor_feed"), CrosshairHudApi.DEFAULT_PRIORITY,
                context -> {
                    var player = context.player();
                    if (!ProfessorFeeding.canUseHand(player)
                            || (ProfessorReagent.findHandReagent(context.mainHandStack()) == null
                                && (ProfessorReagent.findHandReagent(player.getOffHandStack()) == null
                                    || !context.mainHandStack().isEmpty()))) return CrosshairHudApi.Result.PASS;
                    CrosshairHudApi.renderStandardCrosshair(context, ProfessorFeeding.findTarget(player) != null);
                    return CrosshairHudApi.Result.HANDLED;
                });
    }
}
