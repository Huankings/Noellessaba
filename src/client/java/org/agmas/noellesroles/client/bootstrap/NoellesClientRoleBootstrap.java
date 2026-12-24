package org.agmas.noellesroles.client.bootstrap;

import org.agmas.noellesroles.client.roles.exploiter.ExploiterTimeHud;
import org.agmas.noellesroles.client.roles.exploiter.ExploiterMoodHud;
import org.agmas.noellesroles.client.roles.exploiter.ExploiterMusicController;

import org.agmas.noellesroles.client.roles.jason.JasonBlindnessSprintHandler;

import org.agmas.noellesroles.client.roles.wizard.WizardBlindnessSprintHandler;

import org.agmas.noellesroles.client.roles.wizard.WizardCrosshair;

import org.agmas.noellesroles.client.roles.wizard.WizardMoodHud;
import org.agmas.noellesroles.client.roles.pikachu.PikachuMoodHud;
import org.agmas.noellesroles.client.roles.pikachu.PikachuCrosshair;

import org.agmas.noellesroles.client.roles.demon_hunter.DemonHunterMoodHud;
import org.agmas.noellesroles.client.modifiers.dual_personality.DualPersonalityKeybinds;
import org.agmas.noellesroles.client.modifiers.dual_personality.DualPersonalityTimeHud;
import org.agmas.noellesroles.client.roles.convener.ConvenerMoodHud;
import org.agmas.noellesroles.client.roles.cook.CookMoodHud;
import org.agmas.noellesroles.client.roles.coward.CowardGunTargetHandler;
import org.agmas.noellesroles.client.roles.dreamer.DreamerMoodHud;
import org.agmas.noellesroles.client.roles.executioner.ExecutionerMoodHud;
import org.agmas.noellesroles.client.roles.hacker.HackerMoodHud;
import org.agmas.noellesroles.client.roles.jason.JasonAbilityFogHandler;
import org.agmas.noellesroles.client.roles.jason.JasonMoodHud;
import org.agmas.noellesroles.client.roles.jester.JesterMoodHud;
import org.agmas.noellesroles.client.roles.licensed_villain.LicensedVillainMoodHud;
import org.agmas.noellesroles.client.roles.lich.LichMoodHud;
import org.agmas.noellesroles.client.roles.outlaw.OutlawTimeHud;
import org.agmas.noellesroles.client.roles.rememberer.RemembererMoodHud;
import org.agmas.noellesroles.client.roles.robot.RobotMoodHud;
import org.agmas.noellesroles.client.roles.shadow_jester.ShadowJesterMoodHud;
import org.agmas.noellesroles.client.roles.spring_trap.SpringTrapMoodHud;
import org.agmas.noellesroles.client.roles.starstruck.StarstruckMoodHud;
import org.agmas.noellesroles.client.roles.vecna.VecnaMoodHud;
import org.agmas.noellesroles.client.roles.killer_queen.KillerQueenMoodHud;

/**
 * 维护旧客户端入口中仍属于职业/词条的注册调用。
 *
 * <p>这些类自身已经按职业拆分，本聚合器只保留调用顺序，避免职责重新回到
 * Fabric 客户端入口。</p>
 */
public final class NoellesClientRoleBootstrap {
    private NoellesClientRoleBootstrap() {
    }

    public static void register() {
        org.agmas.noellesroles.client.roles.medium.MediumClient.registerRules();
        org.agmas.noellesroles.client.roles.medium.MediumObserverDisplayHandler.register();
        CowardGunTargetHandler.init();
        DualPersonalityTimeHud.register();
        OutlawTimeHud.register();
        ExploiterTimeHud.register();
        ExploiterMoodHud.register();
        ExploiterMusicController.register();
        DualPersonalityKeybinds.init();
        ExecutionerMoodHud.register();
        JesterMoodHud.register();
        RemembererMoodHud.register();
        DreamerMoodHud.register();
        HackerMoodHud.register();
        org.agmas.noellesroles.client.roles.frisk.FriskMoodHud.register();
        CookMoodHud.register();
        StarstruckMoodHud.register();
        RobotMoodHud.register();
        ConvenerMoodHud.register();
        LicensedVillainMoodHud.register();
        JasonMoodHud.register();
        LichMoodHud.register();
        VecnaMoodHud.register();
        JasonAbilityFogHandler.register();
        SpringTrapMoodHud.register();
        ShadowJesterMoodHud.register();
        DemonHunterMoodHud.register();
        WizardMoodHud.register();
        WizardCrosshair.register();
        PikachuMoodHud.register();
        PikachuCrosshair.register();
        WizardBlindnessSprintHandler.register();
        JasonBlindnessSprintHandler.register();
        KillerQueenMoodHud.register();
    }
}
