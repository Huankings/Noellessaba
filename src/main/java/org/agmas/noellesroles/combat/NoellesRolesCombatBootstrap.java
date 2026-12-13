package org.agmas.noellesroles.combat;

import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunHandler;
import org.agmas.noellesroles.roles.assassin.AssassinGunHandler;
import org.agmas.noellesroles.roles.assassin.AssassinGrenadeHandler;
import org.agmas.noellesroles.roles.bounty_hunter.BountyHunterGunHandler;
import org.agmas.noellesroles.roles.coward.CowardGunCooldownHandler;
import org.agmas.noellesroles.roles.executioner.ExecutionerGunPenaltyHandler;
import org.agmas.noellesroles.roles.jester.JesterGunTargetHandler;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainGunPenaltyHandler;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainGunCooldownHandler;
import org.agmas.noellesroles.roles.magician.MagicianGunHandler;
import org.agmas.noellesroles.roles.magician.MagicianGrenadeHandler;
import org.agmas.noellesroles.roles.magician.MagicianKnifeHandler;
import org.agmas.noellesroles.roles.muzzler.MuzzlerKnifeSoundHandler;
import org.agmas.noellesroles.roles.morphling.MorphlingGunPenaltyHandler;
import org.agmas.noellesroles.roles.perceiver.PerceiverGunCooldownHandler;
import org.agmas.noellesroles.roles.robber.RobberGunHandler;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterGunHandler;
import org.agmas.noellesroles.roles.vecna.VecnaGunHandler;
import org.agmas.noellesroles.roles.vecna.VecnaMarkBatHandler;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenGunHandler;
import org.agmas.noellesroles.roles.party_animal.PartyAnimalCombatHandler;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityKnifeCooldownHandler;
import org.agmas.noellesroles.roles.jason.JasonKnifeCooldownHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawKnifeCooldownHandler;
import org.agmas.noellesroles.roles.thief.ThiefAllayCombatHandler;
import org.agmas.noellesroles.roles.thief.ThiefAllayGrenadeHandler;
import org.agmas.noellesroles.roles.thief.ThiefAllayKnifeHandler;
import org.agmas.noellesroles.roles.vecna.VecnaKnifeCooldownHandler;
import org.agmas.noellesroles.item.FakeGrenadeExplosionHandler;

/**
 * NoellesRoles 枪械与匕首冷却 API 接入总引导器。
 *
 * <p>这里只编排初始化顺序；每个职业/词条的枪击逻辑仍放在自己的包里，
 * 避免重新把所有枪械规则塞回一个难维护的大类。</p>
 */
public final class NoellesRolesCombatBootstrap {
    private static boolean initialized = false;

    private NoellesRolesCombatBootstrap() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        /*
         * 注册顺序基本按“全局观察/记录 -> 自定义枪完整接管 -> 枪械冷却/目标/反火 -> 匕首冷却”排列。
         * GunShotApi 和 KnifeCooldownApi 最终仍会按 priority 排序，因此这里主要承担可读性：
         * 后续新增职业时，应继续只在这里调用对应职业自己的 init()。
         */
        MagicianGunHandler.init();
        ThiefAllayCombatHandler.init();
        MagicianKnifeHandler.init();
        MuzzlerKnifeSoundHandler.init();
        ThiefAllayKnifeHandler.init();
        MagicianGrenadeHandler.init();
        ThiefAllayGrenadeHandler.init();
        FakeGrenadeExplosionHandler.init();
        AssassinGrenadeHandler.init();
        BountyHunterGunHandler.init();
        RobberGunHandler.init();
        AssassinGunHandler.init();
        CowardGunCooldownHandler.init();
        PerceiverGunCooldownHandler.init();
        JesterGunTargetHandler.init();
        ExecutionerGunPenaltyHandler.init();
        LicensedVillainGunPenaltyHandler.init();
        LicensedVillainGunCooldownHandler.init();
        ShadowJesterGunHandler.init();
        MorphlingGunPenaltyHandler.init();
        VecnaGunHandler.init();
        org.agmas.noellesroles.roles.frisk.FriskForgiveBatHandler.init();
        VecnaMarkBatHandler.init();
        DemonHunterGunHandler.init();
        KillerQueenGunHandler.init();
        PartyAnimalCombatHandler.init();
        DualPersonalityKnifeCooldownHandler.init();
        JasonKnifeCooldownHandler.init();
        VecnaKnifeCooldownHandler.init();
        OutlawKnifeCooldownHandler.init();
    }
}
