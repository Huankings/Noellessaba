package org.agmas.noellesroles.roleassign;

import org.agmas.noellesroles.roles.exploiter.ExploiterRoleAssignedHandler;

import org.agmas.noellesroles.roles.wizard.WizardMoment;

import org.agmas.noellesroles.roles.demon_hunter.DemonHunterLifecycle;
import org.agmas.harpymodloader.events.ModdedRoleAssigned;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.config.NoellesRolesConfig;
import org.agmas.noellesroles.roles.angel.AngelRoleAssignedHandler;
import org.agmas.noellesroles.roles.arsonist.ArsonistRoleAssignedHandler;
import org.agmas.noellesroles.roles.assassin.AssassinRoleAssignedHandler;
import org.agmas.noellesroles.roles.awesomebinglus.AwesomeBinglusRoleAssignedHandler;
import org.agmas.noellesroles.roles.avaricious.AvariciousRoleAssignedHandler;
import org.agmas.noellesroles.roles.bettervigilante.BetterVigilanteRoleAssignedHandler;
import org.agmas.noellesroles.roles.bomber.BomberRoleAssignedHandler;
import org.agmas.noellesroles.roles.bounty_hunter.BountyHunterRoleAssignedHandler;
import org.agmas.noellesroles.roles.brainwasher.BrainwasherRoleAssignedHandler;
import org.agmas.noellesroles.roles.cleaner.CleanerRoleAssignedHandler;
import org.agmas.noellesroles.roles.conductor.ConductorRoleAssignedHandler;
import org.agmas.noellesroles.roles.controller.ControllerRoleAssignedHandler;
import org.agmas.noellesroles.roles.convener.ConvenerRoleAssignedHandler;
import org.agmas.noellesroles.roles.coward.CowardRoleAssignedHandler;
import org.agmas.noellesroles.roles.corpsemaker.CorpsemakerRoleAssignedHandler;
import org.agmas.noellesroles.roles.dreamer.DreamerRoleAssignedHandler;
import org.agmas.noellesroles.roles.drugmaker.DrugmakerRoleAssignedHandler;
import org.agmas.noellesroles.roles.executioner.ExecutionerRoleAssignedHandler;
import org.agmas.noellesroles.roles.goddess.GoddessRoleAssignedHandler;
import org.agmas.noellesroles.roles.hacker.HackerRoleAssignedHandler;
import org.agmas.noellesroles.roles.hunter.HunterRoleAssignedHandler;
import org.agmas.noellesroles.roles.insane_damned_paranoid_killer.InsaneDamnedKillerRoleAssignedHandler;
import org.agmas.noellesroles.roles.jason.JasonRoleAssignedHandler;
import org.agmas.noellesroles.roles.jester.JesterRoleAssignedHandler;
import org.agmas.noellesroles.roles.kidnapper.KidnapperRoleAssignedHandler;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainRoleAssignedHandler;
import org.agmas.noellesroles.roles.lich.LichRoleAssignedHandler;
import org.agmas.noellesroles.roles.magician.MagicianRoleAssignedHandler;
import org.agmas.noellesroles.roles.mimic.MimicRoleAssignedHandler;
import org.agmas.noellesroles.roles.morphling.MorphlingRoleAssignedHandler;
import org.agmas.noellesroles.roles.necromancer.NecromancerRoleAssignedHandler;
import org.agmas.noellesroles.roles.operator.OperatorRoleAssignedHandler;
import org.agmas.noellesroles.roles.perceiver.PerceiverRoleAssignedHandler;
import org.agmas.noellesroles.roles.physician.PhysicianRoleAssignedHandler;
import org.agmas.noellesroles.roles.prophet.ProphetRoleAssignedHandler;
import org.agmas.noellesroles.roles.rememberer.RemembererRoleAssignedHandler;
import org.agmas.noellesroles.roles.robber.RobberRoleAssignedHandler;
import org.agmas.noellesroles.roles.robot.RobotRoleAssignedHandler;
import org.agmas.noellesroles.roles.muzzler.MuzzlerRoleAssignedHandler;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterRoleAssignedHandler;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapRoleAssignedHandler;
import org.agmas.noellesroles.roles.stalker.StalkerRoleAssignedHandler;
import org.agmas.noellesroles.roles.starstruck.StarstruckRoleAssignedHandler;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistRoleAssignedHandler;
import org.agmas.noellesroles.roles.thief.ThiefRoleAssignedHandler;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperRoleAssignedHandler;
import org.agmas.noellesroles.roles.vulture.VultureRoleAssignedHandler;
import org.agmas.noellesroles.roles.winder.WinderRoleAssignedHandler;
import org.agmas.noellesroles.roles.vecna.VecnaRoleAssignedHandler;
import org.agmas.noellesroles.roles.commoner.CommonerRoleAssignedHandler;
import org.agmas.noellesroles.roles.outlaw.OutlawRoleAssignedHandler;
import org.agmas.noellesroles.roles.myers.MyersRoleAssignedHandler;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenRoleAssignedHandler;
import org.agmas.noellesroles.poison.NoellesPoisonSyncHandler;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * noellesroles 的职业分配事件总引导器。
 *
 * <p>这次迁移的核心目标是“把职业分配逻辑拆回各职业自己管理”，
 * 但同时又不能改变原先那一大段 {@code ModdedRoleAssigned.EVENT.register} 的执行语义。</p>
 *
 * <p>因此这里采用和死亡事件同样的保守方案：</p>
 * <p>1. 对外只注册一次 {@link ModdedRoleAssigned} 监听；</p>
 * <p>2. 监听器内部再按旧代码的完全相同顺序，把流程分发到各职业处理器；</p>
 * <p>3. 这样既能把代码从主类拆开，又不会因为“多个监听器注册顺序变化”导致冷却、发物品、组件重置的先后被改坏。</p>
 *
 * <p>这里特意保留顺序，原因是 {@link ModdedRoleAssigned} 与死亡事件不同：
 * 它不会短路，而是会把所有监听器全部执行一遍。
 * 所以像“先给全职业写入通用冷却，再让某些职业覆盖成 0 / 30”的逻辑，
 * 一旦拆成多个分散监听器，就会变得非常依赖注册时机。
 * 统一引导能最大限度保证零语义漂移。</p>
 */
public final class NoellesRolesRoleAssignedBootstrap {

    private static boolean initialized = false;

    private NoellesRolesRoleAssignedBootstrap() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        ModdedRoleAssigned.EVENT.register((player, role) -> {
            applyDefaultAbilityCooldown(player);

            /*
             * 下面的调用顺序刻意与旧代码保持一致。
             * 如果后续要新增新的职业分配逻辑，也应先确认它在旧链路里应当位于哪个位置，再插入这里。
             */
            ControllerRoleAssignedHandler.onRoleAssigned(player, role);
            CorpsemakerRoleAssignedHandler.onRoleAssigned(player, role);
            BrainwasherRoleAssignedHandler.onRoleAssigned(player, role);
            BomberRoleAssignedHandler.onRoleAssigned(player, role);
            BountyHunterRoleAssignedHandler.onRoleAssigned(player, role);
            RobberRoleAssignedHandler.onRoleAssigned(player, role);
            AssassinRoleAssignedHandler.onRoleAssigned(player, role);
            CleanerRoleAssignedHandler.onRoleAssigned(player, role);
            MorphlingRoleAssignedHandler.onRoleAssigned(player, role);
            HunterRoleAssignedHandler.onRoleAssigned(player, role);
            StalkerRoleAssignedHandler.onRoleAssigned(player, role);
            GoddessRoleAssignedHandler.onRoleAssigned(player, role);
            AngelRoleAssignedHandler.onRoleAssigned(player, role);
            CowardRoleAssignedHandler.onRoleAssigned(player, role);
            WinderRoleAssignedHandler.onRoleAssigned(player, role);
            OperatorRoleAssignedHandler.onRoleAssigned(player, role);
            PerceiverRoleAssignedHandler.onRoleAssigned(player, role);
            MagicianRoleAssignedHandler.onRoleAssigned(player, role);
            DrugmakerRoleAssignedHandler.onRoleAssigned(player, role);
            KidnapperRoleAssignedHandler.onRoleAssigned(player, role);
            RobotRoleAssignedHandler.onRoleAssigned(player, role);
            SpiritualistRoleAssignedHandler.onRoleAssigned(player, role);
            ProphetRoleAssignedHandler.onRoleAssigned(player, role);
            RemembererRoleAssignedHandler.onRoleAssigned(player, role);
            ExecutionerRoleAssignedHandler.onRoleAssigned(player, role);
            VultureRoleAssignedHandler.onRoleAssigned(player, role);
            DreamerRoleAssignedHandler.onRoleAssigned(player, role);
            HackerRoleAssignedHandler.onRoleAssigned(player, role);
            PhysicianRoleAssignedHandler.onRoleAssigned(player, role);
            BetterVigilanteRoleAssignedHandler.onRoleAssigned(player, role);
            MimicRoleAssignedHandler.onRoleAssigned(player, role);
            JesterRoleAssignedHandler.onRoleAssigned(player, role);
            ConductorRoleAssignedHandler.onRoleAssigned(player, role);
            AwesomeBinglusRoleAssignedHandler.onRoleAssigned(player, role);
            StarstruckRoleAssignedHandler.onRoleAssigned(player, role);
            MuzzlerRoleAssignedHandler.onRoleAssigned(player, role);
            AvariciousRoleAssignedHandler.onRoleAssigned(player, role);
            NecromancerRoleAssignedHandler.onRoleAssigned(player, role);
            ArsonistRoleAssignedHandler.onRoleAssigned(player, role);
            ConvenerRoleAssignedHandler.onRoleAssigned(player, role);
            ThiefRoleAssignedHandler.onRoleAssigned(player, role);
            LicensedVillainRoleAssignedHandler.onRoleAssigned(player, role);
            ExploiterRoleAssignedHandler.onRoleAssigned(player, role);
            ShadowJesterRoleAssignedHandler.onRoleAssigned(player, role);
            TimekeeperRoleAssignedHandler.onRoleAssigned(player, role);
            WizardMoment.onRoleAssigned(player, role);
            SpringTrapRoleAssignedHandler.onRoleAssigned(player, role);
            InsaneDamnedKillerRoleAssignedHandler.onRoleAssigned(player, role);
            JasonRoleAssignedHandler.onRoleAssigned(player, role);
            LichRoleAssignedHandler.onRoleAssigned(player, role);
            org.agmas.noellesroles.roles.frisk.FriskRoleAssignedHandler.onRoleAssigned(player, role);
            VecnaRoleAssignedHandler.onRoleAssigned(player, role);
            CommonerRoleAssignedHandler.onRoleAssigned(player, role);
            OutlawRoleAssignedHandler.onRoleAssigned(player, role);
            MyersRoleAssignedHandler.onRoleAssigned(player, role);
            DemonHunterLifecycle.onRoleAssigned(player, role);
            KillerQueenRoleAssignedHandler.onRoleAssigned(player, role);

            /*
             * 正常开局时目标通常还没有中毒；这个补发主要覆盖局中 /setRole、状态转职等场景。
             * PlayerComponentSyncApi 会再次走目标组件的观察者规则，非制毒师/医师/酒保不会收到包。
             */
            if (player instanceof ServerPlayerEntity serverPlayer) {
                NoellesPoisonSyncHandler.syncTrackedTargetsAfterRoleAssigned(serverPlayer);
            }
        });
    }

    /**
     * 应用 noellesroles 原先的“通用能力初始冷却”基线。
     *
     * <p>这里故意继续沿用旧实现的写法：直接改字段，不立刻 sync。
     * 这样能最大程度复刻原逻辑。
     * 某些职业后面会再调用 {@code setCooldown()} 或者手动 {@code sync()} 覆盖它，
     * 这些细节都由各自处理器继续保持。</p>
     */
    private static void applyDefaultAbilityCooldown(net.minecraft.entity.player.PlayerEntity player) {
        AbilityPlayerComponent abilityPlayerComponent = AbilityPlayerComponent.KEY.get(player);
        abilityPlayerComponent.cooldown = NoellesRolesConfig.HANDLER.instance().generalCooldownTicks;
    }
}
