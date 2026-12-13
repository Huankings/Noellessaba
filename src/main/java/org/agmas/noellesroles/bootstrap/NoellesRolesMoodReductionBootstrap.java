package org.agmas.noellesroles.bootstrap;

import org.agmas.noellesroles.roles.angel.AngelMoodProtectionHandler;
import org.agmas.noellesroles.roles.cook.CookMoodProtectionHandler;
import org.agmas.noellesroles.roles.coward.CowardMoodProtectionHandler;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterMoodProtectionHandler;

/** 汇总职业和词条的 Wathe 心情扣减规则，各所有者负责自己的生效条件。 */
public final class NoellesRolesMoodReductionBootstrap {
    private NoellesRolesMoodReductionBootstrap() {
    }

    public static void init() {
        AngelMoodProtectionHandler.init();
        org.agmas.noellesroles.roles.frisk.FriskMoodProtectionHandler.init();
        CookMoodProtectionHandler.init();
        CowardMoodProtectionHandler.init();
        DemonHunterMoodProtectionHandler.init();
    }
}
