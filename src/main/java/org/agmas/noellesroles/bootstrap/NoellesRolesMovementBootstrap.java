package org.agmas.noellesroles.bootstrap;

import org.agmas.noellesroles.roles.professor.ProfessorPowerHandler;
import org.agmas.noellesroles.roles.wizard.WizardMovementHandler;

import org.agmas.noellesroles.roles.demon_hunter.DemonHunterMovementHandler;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterStaminaHandler;
import org.agmas.noellesroles.roles.convener.ConvenerMovementHandler;
import org.agmas.noellesroles.roles.cook.CookStaminaHandler;
import org.agmas.noellesroles.roles.hunter.HunterMovementHandler;
import org.agmas.noellesroles.roles.insane_damned_paranoid_killer.InsaneDamnedKillerMovementHandler;
import org.agmas.noellesroles.roles.jason.JasonMovementHandler;
import org.agmas.noellesroles.roles.rememberer.RemembererMovementHandler;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapMovementHandler;
import org.agmas.noellesroles.roles.starstruck.StarstruckMovementHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawMovementHandler;
import org.agmas.noellesroles.roles.myers.MyersMovementHandler;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenMovementHandler;

/**
 * NoellesRoles 的体力消耗与玩家移动速度 API 接入入口。
 *
 * <p>这里只负责调用各职业自己的 handler，具体判断仍保留在职业包内，
 * 避免后续新增移速职业时把逻辑继续堆进一个难维护的大类。</p>
 */
public final class NoellesRolesMovementBootstrap {
    private NoellesRolesMovementBootstrap() {
    }

    public static void init() {
        WizardMovementHandler.init();
        DemonHunterMovementHandler.init();
        DemonHunterStaminaHandler.init();
        org.agmas.noellesroles.roles.frisk.FriskStaminaHandler.init();
        CookStaminaHandler.init();
        org.agmas.noellesroles.roles.exploiter.ExploiterStaminaHandler.init();
        ProfessorPowerHandler.registerStamina();
        HunterMovementHandler.init();
        ConvenerMovementHandler.init();
        StarstruckMovementHandler.init();
        RemembererMovementHandler.init();
        SpringTrapMovementHandler.init();
        InsaneDamnedKillerMovementHandler.init();
        JasonMovementHandler.init();
        OutlawMovementHandler.init();
        MyersMovementHandler.init();
        KillerQueenMovementHandler.init();
    }
}
