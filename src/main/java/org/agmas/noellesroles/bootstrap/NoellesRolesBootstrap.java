package org.agmas.noellesroles.bootstrap;

import org.agmas.noellesroles.roles.exploiter.ExploiterVictoryRule;

import org.agmas.noellesroles.roles.detective.DetectiveBodyExamineHandler;

import org.agmas.noellesroles.roles.professor.ProfessorResetHandler;
import org.agmas.noellesroles.roles.professor.ProfessorInvisibility;
import org.agmas.noellesroles.roles.professor.ProfessorFeeding;
import org.agmas.noellesroles.roles.professor.ProfessorDoorHandler;
import org.agmas.noellesroles.roles.wizard.WizardMoment;

import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.NoellesRolesEntities;
import org.agmas.noellesroles.NoellesRolesParticles;
import org.agmas.noellesroles.NoellesRolesSounds;
import org.agmas.noellesroles.appearance.NoellesBodyAppearanceHandlers;
import org.agmas.noellesroles.bed.NoellesRolesBedEffects;
import org.agmas.noellesroles.collision.NoellesPlayerCollisionHandlers;
import org.agmas.noellesroles.command.NoellesRolesCommand;
import org.agmas.noellesroles.config.NoellesRolesConfig;
import org.agmas.noellesroles.modifiers.NoellesModifierAssignmentHandler;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityModifierAssignmentRules;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityCommunicationManager;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityManager;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityVictoryRule;
import org.agmas.noellesroles.modifiers.lovers.LoversModifierAssignmentRules;
import org.agmas.noellesroles.modifiers.lovers.LoversVictoryRule;
import org.agmas.noellesroles.registry.NoellesFramingShopEntries;
import org.agmas.noellesroles.registry.NoellesNeutralRoleCategories;
import org.agmas.noellesroles.reset.NoellesRolesResetBootstrap;
import org.agmas.noellesroles.roles.amnesiac.AmnesiacRoleSelectionHandler;
import org.agmas.noellesroles.roles.arsonist.ArsonistReplayTracker;
import org.agmas.noellesroles.roles.arsonist.ArsonistVictoryRule;
import org.agmas.noellesroles.roles.arsonist.OilDousingHandler;
import org.agmas.noellesroles.roles.convener.ConvenerCommunicationManager;
import org.agmas.noellesroles.roles.convener.ConvenerSummonHandler;
import org.agmas.noellesroles.roles.convener.ConvenerTaskShieldHandler;
import org.agmas.noellesroles.roles.convener.ConvenerVictoryRule;
import org.agmas.noellesroles.roles.cook.CookFeedingHandler;
import org.agmas.noellesroles.roles.bartender.BartenderFeedingHandler;
import org.agmas.noellesroles.roles.waiter.WaiterTrayTakeRules;
import org.agmas.noellesroles.roles.bartender.BartenderTrayTakeRules;
import org.agmas.noellesroles.roles.cook.CookTrayTakeRules;
import org.agmas.noellesroles.roles.dreamer.DreamerDelusionHandler;
import org.agmas.noellesroles.roles.hacker.HackerSafeTimeComponent;
import org.agmas.noellesroles.roles.hacker.HackerRoleAssignmentRules;
import org.agmas.noellesroles.roles.initiate.InitiateRoleAssignmentRules;
import org.agmas.noellesroles.roles.commoner.CommonerRoleAssignmentRules;
import org.agmas.noellesroles.roles.initiate.InitiateRoleLimitHandler;
import org.agmas.noellesroles.roles.initiate.InitiateTransformationHandler;
import org.agmas.noellesroles.roles.jason.JasonCommunicationManager;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainVictoryRule;
import org.agmas.noellesroles.roles.magician.MagicianPlaybackManager;
import org.agmas.noellesroles.roles.morphling.MorphlingCommunicationManager;
import org.agmas.noellesroles.roles.muzzler.MuzzlerInteractionHandler;
import org.agmas.noellesroles.roles.necromancer.NecromancerRevivalHandler;
import org.agmas.noellesroles.roles.necromancer.NecromancerRoleLimitHandler;
import org.agmas.noellesroles.roles.operator.OperatorCommunicationManager;
import org.agmas.noellesroles.roles.perceiver.PerceiverTaskCompletionHandler;
import org.agmas.noellesroles.roles.physician.PhysicianStatusAlertHandler;
import org.agmas.noellesroles.roles.rememberer.RemembererInteractionHandler;
import org.agmas.noellesroles.roles.rememberer.RemembererSniperManager;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterRoleAssignmentRules;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterVictoryRule;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistCommunicationManager;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistManager;
import org.agmas.noellesroles.roles.starstruck.StarstruckAbility;
import org.agmas.noellesroles.roles.thief.ThiefInteractionHandler;
import org.agmas.noellesroles.roles.thief.ThiefItemTracker;
import org.agmas.noellesroles.roles.thief.ThiefVictoryRule;
import org.agmas.noellesroles.roles.thief.ThiefTaskCompletionHandler;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperCommunicationManager;
import org.agmas.noellesroles.roles.waiter.WaiterInteractionHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawManager;
import org.agmas.noellesroles.roles.outlaw.OutlawBlackoutHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawGunHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawVictoryRule;
import org.agmas.noellesroles.shop.NoellesRolesShopBootstrap;
import org.agmas.noellesroles.tray.NoellesRolesTrayEffects;
import org.agmas.noellesroles.visibility.NoellesTargetVisibilityHandlers;
import org.agmas.noellesroles.pickup.NoellesItemPickupHandlers;
import org.agmas.noellesroles.poison.NoellesPoisonSyncHandler;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenCommunicationManager;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenVictoryRule;

/**
 * NoellesRoles 的总启动编排器。
 *
 * <p>入口类只需要调用这里，剩下的初始化顺序都留在这个类里维护。</p>
 */
public final class NoellesRolesBootstrap {
    private static boolean initialized = false;

    private NoellesRolesBootstrap() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        NoellesNeutralRoleCategories.init();
        NoellesRolesConfig.HANDLER.load();
        NoellesRolesCommand.init();
        NoellesRolesSounds.initialize();
        OutlawBlackoutHandler.init();
        OutlawGunHandler.init();
        OutlawManager.init();
        ModItems.init();
        NoellesFramingShopEntries.init();
        NoellesRolesEntities.init();
        NoellesRolesParticles.init();
        NoellesRolesTrayEffects.register();
        WaiterTrayTakeRules.init();
        BartenderTrayTakeRules.init();
        CookTrayTakeRules.init();
        NoellesRolesBedEffects.register();
        NoellesBodyAppearanceHandlers.register();
        NoellesTargetVisibilityHandlers.init();
        NoellesItemPickupHandlers.init();
        NoellesPoisonSyncHandler.init();
        NoellesPlayerCollisionHandlers.init();
        NoellesRolesMovementBootstrap.init();
        ProfessorInvisibility.init();
        ProfessorDoorHandler.init();
        org.agmas.noellesroles.roles.jason.JasonAbilityDoorHandler.init();
        ProfessorResetHandler.init();
        NoellesRolesReplayBootstrap.register();
        NoellesRolesPsychoBootstrap.init();
        // 自然掉心情由两端共用规则，因此在通用入口注册。
        NoellesRolesMoodReductionBootstrap.init();
        // 心情类型与结算阵营属于独立职责，预留空分类入口；不在总入口堆入具体职业/词条判定。
        NoellesRolesMoodTypeBootstrap.init();
        NoellesRolesRoundEndBootstrap.init();
        NoellesRolesMoodTaskBootstrap.init();
        NoellesRolesBlackoutBootstrap.init();
        org.agmas.noellesroles.roles.medium.MediumManager.init();
        TimekeeperCommunicationManager.init();
        WizardMoment.init();
        SpiritualistManager.init();
        SpiritualistCommunicationManager.init();
        OperatorCommunicationManager.init();
        RemembererInteractionHandler.init();
        RemembererSniperManager.init();
        DreamerDelusionHandler.init();
        PhysicianStatusAlertHandler.init();
        HackerSafeTimeComponent.init();
        HackerRoleAssignmentRules.init();
        WaiterInteractionHandler.init();
        CookFeedingHandler.init();
        BartenderFeedingHandler.init();
        StarstruckAbility.registerTaskCompletionApi();
        PerceiverTaskCompletionHandler.init();
        ProfessorFeeding.init();
        MuzzlerInteractionHandler.init();
        NecromancerRevivalHandler.init();
        NecromancerRoleLimitHandler.init();
        InitiateRoleLimitHandler.init();
        InitiateRoleAssignmentRules.init();
        CommonerRoleAssignmentRules.init();
        InitiateTransformationHandler.init();
        ShadowJesterRoleAssignmentRules.init();
        ThiefInteractionHandler.init();
        ThiefItemTracker.init();
        ThiefTaskCompletionHandler.init();
        MagicianPlaybackManager.init();
        AmnesiacRoleSelectionHandler.init();
        DetectiveBodyExamineHandler.init();
        OilDousingHandler.init();
        ArsonistReplayTracker.init();
        ArsonistVictoryRule.init();
        NoellesModifierAssignmentHandler.init();
        LoversModifierAssignmentRules.init();
        DualPersonalityModifierAssignmentRules.init();
        LoversVictoryRule.init();
        DualPersonalityVictoryRule.init();
        DualPersonalityManager.init();
        DualPersonalityCommunicationManager.init();
        ConvenerCommunicationManager.init();
        MorphlingCommunicationManager.init();
        JasonCommunicationManager.init();
        KillerQueenCommunicationManager.init();
        ConvenerSummonHandler.init();
        ConvenerTaskShieldHandler.init();
        ConvenerVictoryRule.init();
        OutlawVictoryRule.init();
        ThiefVictoryRule.init();
        LicensedVillainVictoryRule.init();
        ExploiterVictoryRule.init();
        ShadowJesterVictoryRule.init();
        KillerQueenVictoryRule.init();
        NoellesRoleLimitsBootstrap.initStaticLimits();
        NoellesRolesPayloadTypes.register();
        NoellesRolesShopBootstrap.init();
        NoellesRolesEconomyBootstrap.init();
        NoellesRolesResetBootstrap.init();
        NoellesRolesEventBootstrap.init();
        NoellesRolesPacketReceivers.register();
    }
}
