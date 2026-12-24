package org.agmas.noellesroles.roles.timekeeper;

import org.agmas.noellesroles.roles.exploiter.ExploiterWorldComponent;

import org.agmas.noellesroles.roles.professor.ProfessorCooldownComponent;
import org.agmas.noellesroles.roles.professor.ProfessorEffectComponent;
import org.agmas.noellesroles.roles.wizard.WizardWorldComponent;

import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;
import org.agmas.noellesroles.roles.pikachu.PikachuPlayerComponent;

import org.agmas.noellesroles.roles.demon_hunter.DemonHunterPlayerComponent;
import dev.doctor4t.wathe.api.PlayerLifeStateApi;
import dev.doctor4t.wathe.cca.GameRoundEndComponent;
import dev.doctor4t.wathe.cca.GameTimeComponent;
import dev.doctor4t.wathe.cca.PlayerGrenadeComponent;
import dev.doctor4t.wathe.cca.PlayerInstinctComponent;
import dev.doctor4t.wathe.cca.PlayerLifeStateComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerNoteComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.cca.PlayerShopComponent;
import dev.doctor4t.wathe.cca.PlayerStaminaComponent;
import dev.doctor4t.wathe.cca.TrainWorldComponent;
import dev.doctor4t.wathe.cca.WorldBlackoutComponent;
import dev.doctor4t.wathe.compat.TrainVoicePlugin;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.game.GameFunctions;
import dev.doctor4t.wathe.index.WatheEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import org.agmas.noellesroles.AbilityPlayerComponent;
import org.agmas.noellesroles.NoellesRolesEntities;
import org.agmas.noellesroles.api.timekeeper.TimekeeperRewindListener;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotParticipant;
import org.agmas.noellesroles.death.DeathProcessComponent;
import org.agmas.noellesroles.framing.DelusionPlayerComponent;
import org.agmas.noellesroles.mixin.roles.convener.ItemCooldownEntryAccessor;
import org.agmas.noellesroles.mixin.roles.convener.ItemCooldownManagerAccessor;
import org.agmas.noellesroles.modifiers.allergic.AllergicPlayerComponent;
import org.agmas.noellesroles.modifiers.chameleon.ChameleonPlayerComponent;
import org.agmas.noellesroles.modifiers.dual_personality.DualPersonalityComponent;
import org.agmas.noellesroles.modifiers.lovers.LoversPairComponent;
import org.agmas.noellesroles.roles.noisemaker.NoisemakerGlowTargetComponent;
import org.agmas.noellesroles.roles.noisemaker.NoisemakerPlayerComponent;
import org.agmas.noellesroles.roles.angel.AngelPlayerComponent;
import org.agmas.noellesroles.roles.arsonist.DousedPlayerComponent;
import org.agmas.noellesroles.roles.assassin.HiddenBodiesWorldComponent;
import org.agmas.noellesroles.roles.avaricious.AvariciousPayoutComponent;
import org.agmas.noellesroles.roles.bartender.BartenderPlayerComponent;
import org.agmas.noellesroles.roles.bomber.BomberPlayerComponent;
import org.agmas.noellesroles.roles.bounty_hunter.BountyHunterPlayerComponent;
import org.agmas.noellesroles.roles.controller.ControlledPlayerComponent;
import org.agmas.noellesroles.roles.controller.ControllerPlayerComponent;
import org.agmas.noellesroles.roles.convener.ConvenerDisguiseComponent;
import org.agmas.noellesroles.roles.convener.ConvenerMomentumComponent;
import org.agmas.noellesroles.roles.convener.ConvenerPlayerComponent;
import org.agmas.noellesroles.roles.cook.CookPlayerComponent;
import org.agmas.noellesroles.roles.coroner.CoronerPlayerComponent;
import org.agmas.noellesroles.roles.coward.CowardPlayerComponent;
import org.agmas.noellesroles.roles.coward.SedativePlayerComponent;
import org.agmas.noellesroles.roles.dreamer.DreamerComponent;
import org.agmas.noellesroles.roles.dreamer.DreamerKillerComponent;
import org.agmas.noellesroles.roles.engineer.EngineerPlayerComponent;
import org.agmas.noellesroles.roles.engineer.StunnedPlayerComponent;
import org.agmas.noellesroles.roles.executioner.ExecutionerPlayerComponent;
import org.agmas.noellesroles.roles.hacker.HackerComponent;
import org.agmas.noellesroles.roles.hacker.HackerPhoneComponent;
import org.agmas.noellesroles.roles.hacker.HackerSafeTimeComponent;
import org.agmas.noellesroles.roles.hunter.HunterPlayerComponent;
import org.agmas.noellesroles.roles.insane_damned_paranoid_killer.InsaneDamnedKillerPlayerComponent;
import org.agmas.noellesroles.roles.jason.JasonAbilityPlayerComponent;
import org.agmas.noellesroles.roles.jason.JasonAbilityBlindnessComponent;
import org.agmas.noellesroles.roles.jason.JasonFireWorldComponent;
import org.agmas.noellesroles.roles.jason.JasonWoundedPlayerComponent;
import org.agmas.noellesroles.roles.kidnapper.KidnapperComponent;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenPlayerComponent;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenWorldComponent;
import org.agmas.noellesroles.roles.magician.MagicianPlayerComponent;
import org.agmas.noellesroles.roles.morphling.MorphlingPlayerComponent;
import org.agmas.noellesroles.roles.morphling.MorphMarkPlayerComponent;
import org.agmas.noellesroles.roles.morphling.MorphBodyDisguiseWorldComponent;
import org.agmas.noellesroles.roles.muzzler.SilencePlayerComponent;
import org.agmas.noellesroles.roles.muzzler.MuzzlerAbilityComponent;
import org.agmas.noellesroles.roles.necromancer.NecromancerWorldComponent;
import org.agmas.noellesroles.roles.operator.OperatorPlayerComponent;
import org.agmas.noellesroles.roles.perceiver.PerceiverPlayerComponent;
import org.agmas.noellesroles.roles.phantom.PhantomPlayerComponent;
import org.agmas.noellesroles.roles.physician.PhysicianPlayerComponent;
import org.agmas.noellesroles.roles.prophet.ProphetPlayerComponent;
import org.agmas.noellesroles.roles.prophet.ProphetSearchComponent;
import org.agmas.noellesroles.roles.detective.DetectivePlayerComponent;
import org.agmas.noellesroles.roles.detective.DetectiveWorldComponent;
import org.agmas.noellesroles.roles.recaller.RecallerPlayerComponent;
import org.agmas.noellesroles.roles.rememberer.RemembererPlayerComponent;
import org.agmas.noellesroles.roles.robot.RobotPlayerComponent;
import org.agmas.noellesroles.roles.shadow_jester.ShadowJesterComponent;
import org.agmas.noellesroles.roles.outlaw.OutlawPlayerComponent;
import org.agmas.noellesroles.roles.myers.MyersPlayerComponent;
import org.agmas.noellesroles.roles.outlaw.OutlawWorldComponent;
import org.agmas.noellesroles.roles.licensed_villain.LicensedVillainMomentWorldComponent;
import org.agmas.noellesroles.roles.party_animal.HeliumBuzzPlayerComponent;
import org.agmas.noellesroles.roles.party_animal.PartyAnimalPlayerComponent;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistHostComponent;
import org.agmas.noellesroles.roles.spiritualist.SpiritualistPlayerComponent;
import org.agmas.noellesroles.roles.stalker.StalkerPlayerComponent;
import org.agmas.noellesroles.roles.starstruck.StarstruckPlayerComponent;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapAuraWorldComponent;
import org.agmas.noellesroles.roles.voodoo.VoodooPlayerComponent;
import org.agmas.noellesroles.roles.vulture.VulturePlayerComponent;
import org.agmas.noellesroles.roles.waiter.WaiterPlayerComponent;
import org.agmas.noellesroles.roles.winder.WindMarkPlayerComponent;
import org.agmas.noellesroles.roles.winder.WinderPlayerComponent;
import org.agmas.noellesroles.roles.thief.ThiefAllayEntity;
import org.agmas.noellesroles.roles.thief.ThiefPlayerComponent;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.Component;
import org.ladysnake.cca.api.v3.component.ComponentKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Comparator;
import java.util.Collections;
import java.util.Objects;

/**
 * 时停者快照工具。
 *
 * <p>这里保存的是“可控运行态”，不是整张地图。
 * 每张快照包含：玩家基础状态、背包、物品冷却、Wathe/Noelles 常用组件、尸体、掉落物、门和火。
 * 这能覆盖当前需求里最容易影响局势的状态，同时避免每 4 tick 克隆全地图方块带来的性能风险。</p>
 */
public final class TimekeeperSnapshots {
    /* 中间帧只把会改变客户端外观/名字的状态发出去，其余状态延迟到最终帧。 */
    private static final Set<String> INTERMEDIATE_PLAYER_SYNC_IDS = Set.of(
            "noellesroles:morphling",
            "noellesroles:morph_mark_player",
            "noellesroles:convener_disguise",
            "noellesroles:insane_damned_paranoid_killer",
            /*
             * 变声等级决定观察者的被动透视颜色，以及原始说话人本机麦克风的语音倍率。
             * 回溯播放中需要显示历史帧对应的等级，因此该组件需要中间帧同步；
             * 派对狂自己的选择/标记组件仍只在最终帧统一刷新。
             */
            "noellesroles:helium_buzz",
            "noellesroles:thief_player"
    );
    private static final Set<String> INTERMEDIATE_WORLD_SYNC_IDS = Set.of(
            "noellesroles:morph_body_disguise_world"
    );

    /**
     * 外部扩展的注册表不直接暴露给其它模组，避免外部代码修改内部集合破坏快照顺序。
     * 扩展必须通过 TimekeeperSnapshotApi 注册，并且只能在首张历史快照生成前登记。
     */
    private static final Object EXTERNAL_REGISTRY_LOCK = new Object();
    private static final List<ComponentEntry> EXTERNAL_PLAYER_COMPONENTS = new ArrayList<>();
    private static final List<ComponentEntry> EXTERNAL_WORLD_COMPONENTS = new ArrayList<>();
    private static final List<TimekeeperSnapshotParticipant> EXTERNAL_PARTICIPANTS = new ArrayList<>();
    private static final List<RewindListenerEntry> EXTERNAL_REWIND_LISTENERS = new ArrayList<>();
    private static boolean externalRegistrationLocked = false;

    private static final List<ComponentEntry> PLAYER_COMPONENTS = List.of(
            component("wathe:mood", PlayerMoodComponent.KEY),
            /*
             * 体力与扩展上限修正属于局内运行态，回溯时都要恢复。
             * 厨师疯魔的免消耗规则直接读取同批恢复的 wathe:psycho profile，不另存上限模拟状态。
             */
            component("wathe:stamina", PlayerStaminaComponent.KEY),
            component("wathe:shop", PlayerShopComponent.KEY),
            component("wathe:poison", PlayerPoisonComponent.KEY),
            component("wathe:psycho", PlayerPsychoComponent.KEY),
            component("wathe:life_state", PlayerLifeStateComponent.KEY),
            component("wathe:grenade_throw_mode", PlayerGrenadeComponent.KEY),
            component("wathe:instinct", PlayerInstinctComponent.KEY),
            component("wathe:note", PlayerNoteComponent.KEY),
            // 宽恕效果的目标、计时和坠车安全位置与通用能力冷却一起回滚。
            component("noellesroles:frisk", org.agmas.noellesroles.roles.frisk.FriskPlayerComponent.KEY),
            component("noellesroles:ability", AbilityPlayerComponent.KEY),
            /* 悦灵召唤冷却、号数和 HUD 状态必须与悦灵实体处于同一历史帧。 */
            component("noellesroles:thief_player", ThiefPlayerComponent.KEY),
            /* 派对狂的类型选择、标记目标和倒计时都属于局内时间线。 */
            component("noellesroles:party_animal", PartyAnimalPlayerComponent.KEY),
            /* 普通变声等级决定语音、被动透视和击杀增益，必须随历史帧回滚；调试等级由快照专用读写保留为永久配置。 */
            component("noellesroles:helium_buzz", HeliumBuzzPlayerComponent.KEY),
            component("noellesroles:death_process", DeathProcessComponent.KEY),
            component("noellesroles:delusion", DelusionPlayerComponent.KEY),
            component("noellesroles:doused", DousedPlayerComponent.KEY),
            component("noellesroles:bartender", BartenderPlayerComponent.KEY),
            // 隐身实体表现也随帧回溯，教授透视颜色在历史播放中同步更新。
            new ComponentEntry("noellesroles:professor_effects", ProfessorEffectComponent.KEY, true),
            component("noellesroles:professor_cooldown", ProfessorCooldownComponent.KEY),
            component("noellesroles:morphling", MorphlingPlayerComponent.KEY),
            component("noellesroles:morph_mark_player", MorphMarkPlayerComponent.KEY),
            component("noellesroles:voodoo", VoodooPlayerComponent.KEY),
            component("noellesroles:convener", ConvenerPlayerComponent.KEY),
            component("noellesroles:convener_disguise", ConvenerDisguiseComponent.KEY),
            component("noellesroles:convener_momentum", ConvenerMomentumComponent.KEY),
            component("noellesroles:phantom", PhantomPlayerComponent.KEY),
            component("noellesroles:executioner", ExecutionerPlayerComponent.KEY),
            component("noellesroles:recaller", RecallerPlayerComponent.KEY),
            component("noellesroles:prophet", ProphetPlayerComponent.KEY),
            // 恢复私人查询窗口、尸体标记及描边剩余时长，角色 HUD 仍根据当前历史帧判定显示资格。
            component("noellesroles:prophet_search", ProphetSearchComponent.KEY),
            component("noellesroles:detective", DetectivePlayerComponent.KEY),
            component("noellesroles:vulture", VulturePlayerComponent.KEY),
            component("noellesroles:chameleon", ChameleonPlayerComponent.KEY),
            component("noellesroles:noisemaker", NoisemakerPlayerComponent.KEY),
            component("noellesroles:noisemaker_glow_target", NoisemakerGlowTargetComponent.KEY),
            component("noellesroles:coroner", CoronerPlayerComponent.KEY),
            component("noellesroles:controller", ControllerPlayerComponent.KEY),
            component("noellesroles:controlled", ControlledPlayerComponent.KEY),
            component("noellesroles:demon_hunter", DemonHunterPlayerComponent.KEY),
            component("noellesroles:stunned", StunnedPlayerComponent.KEY),
            component("noellesroles:killer_queen_player", KillerQueenPlayerComponent.KEY),
            component("noellesroles:stalker", StalkerPlayerComponent.KEY),
            component("noellesroles:bomber", BomberPlayerComponent.KEY),
            component("noellesroles:bounty_hunter", BountyHunterPlayerComponent.KEY),
            component("noellesroles:engineer", EngineerPlayerComponent.KEY),
            component("noellesroles:winder", WinderPlayerComponent.KEY),
            component("noellesroles:wind_mark", WindMarkPlayerComponent.KEY),
            component("noellesroles:operator", OperatorPlayerComponent.KEY),
            /* 感知者的选中目标、剩余时间、凝视进度和当前反向透视集合均属于局内时间线。 */
            component("noellesroles:perceiver", PerceiverPlayerComponent.KEY),
            component("noellesroles:angel", AngelPlayerComponent.KEY),
            component("noellesroles:coward", CowardPlayerComponent.KEY),
            component("noellesroles:sedative", SedativePlayerComponent.KEY),
            component("noellesroles:rememberer", RemembererPlayerComponent.KEY),
            component("noellesroles:dreamer", DreamerComponent.KEY),
            component("noellesroles:dreamer_killer", DreamerKillerComponent.KEY),
            component("noellesroles:hacker", HackerComponent.KEY),
            component("noellesroles:hacker_phone", HackerPhoneComponent.KEY),
            component("noellesroles:waiter", WaiterPlayerComponent.KEY),
            component("noellesroles:cook", CookPlayerComponent.KEY),
            component("noellesroles:physician", PhysicianPlayerComponent.KEY),
            component("noellesroles:spiritualist", SpiritualistPlayerComponent.KEY),
            component("noellesroles:spiritualist_host", SpiritualistHostComponent.KEY),
            component("noellesroles:starstruck", StarstruckPlayerComponent.KEY),
            component("noellesroles:silence", SilencePlayerComponent.KEY),
            // 标记、静语和剩余冷却随玩家历史恢复，本人 HUD 只在最终帧统一刷新。
            component("noellesroles:muzzler_ability", MuzzlerAbilityComponent.KEY),
            component("noellesroles:hunter", HunterPlayerComponent.KEY),
            component("noellesroles:kidnapper", KidnapperComponent.KEY),
            component("noellesroles:robot", RobotPlayerComponent.KEY),
            component("noellesroles:allergic", AllergicPlayerComponent.KEY),
            component("noellesroles:magician", MagicianPlayerComponent.KEY),
            /*
             * 亡语杀手尸体伪装是玩家局内运行态：
             * 30 秒前如果还没躺尸，回溯后就应该站起来；30 秒前如果已经躺尸，回溯后也应恢复该伪装。
             */
            component("noellesroles:insane_damned_paranoid_killer", InsaneDamnedKillerPlayerComponent.KEY),
            /*
             * 杰森的倒地次数、失血/救治进度、汽油标记都属于局内运行态。
             * 回溯到命中前时必须清掉倒地/汽油；回溯到倒地中时也必须恢复暂停倒计时的状态。
             */
            component("noellesroles:jason_wounded", JasonWoundedPlayerComponent.KEY),
            /*
             * 无恶不在的冷却、进入/退出阶段、持续 tick 和惊吓状态都会改变局内信息与追逐节奏。
             * 时停者回溯到技能发动前时应清掉幽魂和惊吓；回溯到技能持续中时也应恢复当时的阶段进度。
             */
            component("noellesroles:jason_ability", JasonAbilityPlayerComponent.KEY),
            component("noellesroles:jason_ability_blindness", JasonAbilityBlindnessComponent.KEY),
            /*
             * 时停者自己的怀表冷却、光阴被动收入计时和时间狭缝剩余时间也属于“运行态”。
             * 因此它们要随快照倒回目标时间点；只有发动本次回溯产生的扣光阴、写冷却、
             * 普通怀表破碎等后置代价，会由 TimekeeperWorldComponent 的 actorPostUseState
             * 在每帧恢复后重新压回，避免时停者通过自己的回溯把发动成本抹掉。
             */
            component("noellesroles:timekeeper", TimekeeperPlayerComponent.KEY)
            ,component("noellesroles:vecna", org.agmas.noellesroles.roles.vecna.VecnaPlayerComponent.KEY),
            /* 平民复活倒计时、亡命时间、护盾和逐级缓慢都必须随时间线回滚。 */
            component("noellesroles:outlaw_player", OutlawPlayerComponent.KEY)
            ,component("noellesroles:myers", MyersPlayerComponent.KEY),
            component("noellesroles:wizard", WizardPlayerComponent.KEY),
            // 伏特余额已经由 Wathe 商店组件覆盖，另外恢复技能冷却、收入进度和目标身上的效果计时。
            component("noellesroles:pikachu", PikachuPlayerComponent.KEY)
    );

    private static final List<ComponentEntry> WORLD_COMPONENTS = List.of(
            // 全局击杀史和尸体一同回溯，避免撤销的击杀仍导致染血判定。
            component("noellesroles:detective_world", DetectiveWorldComponent.KEY),
            component("wathe:time", GameTimeComponent.KEY),
            component("wathe:train", TrainWorldComponent.KEY),
            component("wathe:blackout", WorldBlackoutComponent.KEY),
            component("wathe:roundend", GameRoundEndComponent.KEY),
            component("noellesroles:hidden_bodies", HiddenBodiesWorldComponent.KEY),
            component("noellesroles:hacker_safe_time", HackerSafeTimeComponent.KEY),
            component("noellesroles:avaricious_payout", AvariciousPayoutComponent.KEY),
            component("noellesroles:necromancer", NecromancerWorldComponent.KEY),
            component("noellesroles:killer_queen", KillerQueenWorldComponent.KEY),
            component("noellesroles:wizard_world", WizardWorldComponent.KEY),
            component("noellesroles:lovers_pairs", LoversPairComponent.KEY),
            component("noellesroles:dual_personality", DualPersonalityComponent.KEY),
            /*
             * 试剂尸体来源记录要和尸体实体一起回溯。
             * 否则尸体本身虽然能由 TimekeeperSnapshots 恢复，客户端却不知道哪具尸体应该在本能视角显原貌。
             */
            component("noellesroles:morph_body_disguise_world", MorphBodyDisguiseWorldComponent.KEY),
            /*
             * 增速飞斧光环是会持续展开、发粒子并刷药水的局内运行态。
             * 把它纳入世界组件快照后，时停者回溯到 30 秒前时，光环位置、年龄和剩余持续时间都会随时间线倒回。
             */
            component("noellesroles:spring_trap_auras", SpringTrapAuraWorldComponent.KEY)
            ,
            /*
             * 投掷油桶落点、自动点火倒计时和火焰区域的年龄/位置都由该世界组件保存。
             * 纳入快照后能保证回溯不会留下未来时间线的火焰或汽油标记来源。
             */
            component("noellesroles:jason_fire", JasonFireWorldComponent.KEY),
            /*
             * 影子小丑的配对、双方阶段、任务计数、缔结申请和谢幕音乐主题都属于局内时间线。
             * 如果不纳入快照，时停者回溯后可能出现“玩家回到第三阶段前，组件仍停在第四阶段”的错位。
             */
            component("noellesroles:shadow_jester", ShadowJesterComponent.KEY),
            /* 活跃亡命徒集合和专属停电/全场音乐状态同样属于世界运行态。 */
            component("noellesroles:outlaw_world", OutlawWorldComponent.KEY),
            /* 剥削时刻回溯服务端成绩和时钟，客户端排名在最终帧按有效席位重建。 */
            component("noellesroles:exploiter_moment", ExploiterWorldComponent.KEY),
            /* 执照恶棍时刻的首次触发、活跃/暂停状态必须与音乐和临时物品一起回到历史帧。 */
            component("noellesroles:licensed_villain_moment", LicensedVillainMomentWorldComponent.KEY)
    );

    private TimekeeperSnapshots() {
    }

    public static @NotNull GlobalSnapshot capture(@NotNull ServerWorld world) {
        lockExternalRegistration();
        return new GlobalSnapshot(world);
    }

    /**
     * 供公开 API 使用的玩家组件注册入口。
     *
     * <p>组件注册必须发生在游戏开始采样历史之前。快照历史一旦开始，继续追加
     * 组件会导致旧历史帧缺少新字段，因此这里会明确拒绝过晚注册，而不是产生
     * 看似成功但无法完整回溯的状态。</p>
     */
    public static void registerExternalPlayerComponent(
            @NotNull Identifier id,
            @NotNull ComponentKey<? extends Component> key,
            boolean syncOnIntermediateFrame
    ) {
        registerExternalComponent(EXTERNAL_PLAYER_COMPONENTS, id, key, syncOnIntermediateFrame);
    }

    /** 供公开 API 使用的世界组件注册入口。 */
    public static void registerExternalWorldComponent(
            @NotNull Identifier id,
            @NotNull ComponentKey<? extends Component> key,
            boolean syncOnIntermediateFrame
    ) {
        registerExternalComponent(EXTERNAL_WORLD_COMPONENTS, id, key, syncOnIntermediateFrame);
    }

    /** 供公开 API 使用的非 CCA 状态参与者注册入口。 */
    public static void registerExternalParticipant(@NotNull TimekeeperSnapshotParticipant participant) {
        Objects.requireNonNull(participant, "participant");
        Identifier id = Objects.requireNonNull(participant.id(), "participant.id()");
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            ensureRegistrationOpen(id);
            ensureUniqueExternalId(id);
            EXTERNAL_PARTICIPANTS.add(participant);
        }
    }

    /** 供公开 API 使用的回溯生命周期监听器注册入口。 */
    public static void registerExternalRewindListener(
            @NotNull Identifier id,
            int priority,
            @NotNull TimekeeperRewindListener listener
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(listener, "listener");
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            ensureRegistrationOpen(id);
            ensureUniqueExternalId(id);
            EXTERNAL_REWIND_LISTENERS.add(new RewindListenerEntry(id.toString(), priority, listener));
            EXTERNAL_REWIND_LISTENERS.sort(Comparator.comparingInt(RewindListenerEntry::priority).reversed());
        }
    }

    /** 回溯开始后通知外部扩展暂停自己的非快照逻辑。 */
    public static void dispatchRewindStarted(@NotNull ServerWorld world, @NotNull Set<UUID> protectedPlayers) {
        for (RewindListenerEntry entry : rewindListenersSnapshot()) {
            try {
                entry.listener().onRewindStarted(world, Collections.unmodifiableSet(new HashSet<>(protectedPlayers)));
            } catch (RuntimeException exception) {
                NoellesRolesCore.LOGGER.error("时停回溯扩展监听器 {} 处理开始事件失败", entry.id(), exception);
            }
        }
    }

    /** 最终历史帧落地后通知外部扩展重建缓存和实体引用。 */
    public static void dispatchRewindFinished(@NotNull ServerWorld world) {
        for (RewindListenerEntry entry : rewindListenersSnapshot()) {
            try {
                entry.listener().onRewindFinished(world);
            } catch (RuntimeException exception) {
                NoellesRolesCore.LOGGER.error("时停回溯扩展监听器 {} 处理完成事件失败", entry.id(), exception);
            }
        }
    }

    /** 回合结束或世界清理时通知外部扩展丢弃本轮缓存。 */
    public static void dispatchRewindReset(@NotNull ServerWorld world) {
        for (RewindListenerEntry entry : rewindListenersSnapshot()) {
            try {
                entry.listener().onRewindReset(world);
            } catch (RuntimeException exception) {
                NoellesRolesCore.LOGGER.error("时停回溯扩展监听器 {} 处理重置事件失败", entry.id(), exception);
            }
        }
    }

    private static void registerExternalComponent(
            @NotNull List<ComponentEntry> target,
            @NotNull Identifier id,
            @NotNull ComponentKey<? extends Component> key,
            boolean syncOnIntermediateFrame
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(key, "key");
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            ensureRegistrationOpen(id);
            ensureUniqueExternalId(id);
            target.add(new ComponentEntry(id.toString(), key, syncOnIntermediateFrame));
        }
    }

    private static void lockExternalRegistration() {
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            externalRegistrationLocked = true;
        }
    }

    private static void ensureRegistrationOpen(@NotNull Identifier id) {
        if (externalRegistrationLocked) {
            throw new IllegalStateException(
                    "不能在时停历史快照开始采样后注册扩展回溯状态: " + id
            );
        }
    }

    private static void ensureUniqueExternalId(@NotNull Identifier id) {
        String stringId = id.toString();
        boolean builtIn = PLAYER_COMPONENTS.stream().anyMatch(entry -> entry.id().equals(stringId))
                || WORLD_COMPONENTS.stream().anyMatch(entry -> entry.id().equals(stringId));
        boolean external = EXTERNAL_PLAYER_COMPONENTS.stream().anyMatch(entry -> entry.id().equals(stringId))
                || EXTERNAL_WORLD_COMPONENTS.stream().anyMatch(entry -> entry.id().equals(stringId))
                || EXTERNAL_PARTICIPANTS.stream().anyMatch(entry -> entry.id().toString().equals(stringId))
                || EXTERNAL_REWIND_LISTENERS.stream().anyMatch(entry -> entry.id().equals(stringId));
        if (builtIn || external) {
            throw new IllegalArgumentException("时停回溯扩展 id 已注册: " + id);
        }
    }

    private static @NotNull List<ComponentEntry> allPlayerComponents() {
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            List<ComponentEntry> entries = new ArrayList<>(PLAYER_COMPONENTS);
            entries.addAll(EXTERNAL_PLAYER_COMPONENTS);
            return entries;
        }
    }

    private static @NotNull List<ComponentEntry> allWorldComponents() {
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            List<ComponentEntry> entries = new ArrayList<>(WORLD_COMPONENTS);
            entries.addAll(EXTERNAL_WORLD_COMPONENTS);
            return entries;
        }
    }

    private static @NotNull List<TimekeeperSnapshotParticipant> participantsSnapshot() {
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            return List.copyOf(EXTERNAL_PARTICIPANTS);
        }
    }

    private static @NotNull List<RewindListenerEntry> rewindListenersSnapshot() {
        synchronized (EXTERNAL_REGISTRY_LOCK) {
            return List.copyOf(EXTERNAL_REWIND_LISTENERS);
        }
    }

    private static @NotNull ComponentEntry component(@NotNull String id, @NotNull ComponentKey<? extends Component> key) {
        return new ComponentEntry(id, key, INTERMEDIATE_PLAYER_SYNC_IDS.contains(id)
                || INTERMEDIATE_WORLD_SYNC_IDS.contains(id));
    }

    public static final class GlobalSnapshot {
        final org.agmas.noellesroles.roles.frisk.FriskRewind.Frame forgiveness;
        private final long worldTime;
        private final Map<String, NbtCompound> worldComponents = new LinkedHashMap<>();
        private final Map<String, NbtCompound> participantWorldData = new LinkedHashMap<>();
        private final Map<UUID, PlayerSnapshot> players = new HashMap<>();
        private final Map<UUID, Map<String, NbtCompound>> participantPlayerData = new HashMap<>();
        private final Map<UUID, NbtCompound> bodyEntityData = new HashMap<>();
        private final Map<UUID, NbtCompound> itemEntityData = new HashMap<>();
        private final Map<UUID, NbtCompound> thiefAllayEntityData = new HashMap<>();
        private final TimekeeperWorldStateSnapshot worldStateSnapshot;

        private GlobalSnapshot(@NotNull ServerWorld world) {
            RegistryWrapper.WrapperLookup registryLookup = world.getRegistryManager();
            this.worldTime = world.getTime();
            this.forgiveness = new org.agmas.noellesroles.roles.frisk.FriskRewind.Frame(world);

            for (ComponentEntry entry : allWorldComponents()) {
                this.worldComponents.put(entry.id(), captureComponent(entry.key(), world, registryLookup));
            }
            captureParticipantWorldData(world, registryLookup);
            this.worldStateSnapshot = TimekeeperWorldStateSnapshot.capture(world);

            for (ServerPlayerEntity player : world.getPlayers()) {
                this.players.put(player.getUuid(), new PlayerSnapshot(player));
                captureParticipantPlayerData(player, registryLookup);
            }

            for (PlayerBodyEntity body : world.getEntitiesByType(WatheEntities.PLAYER_BODY, body -> !body.isRemoved())) {
                NbtCompound bodyNbt = new NbtCompound();
                if (body.saveNbt(bodyNbt)) {
                    this.bodyEntityData.put(body.getUuid(), bodyNbt);
                }
            }

            for (ItemEntity item : world.getEntitiesByType(EntityType.ITEM, item -> !item.isRemoved())) {
                NbtCompound itemNbt = new NbtCompound();
                if (item.saveNbt(itemNbt)) {
                    this.itemEntityData.put(item.getUuid(), itemNbt);
                }
            }

            for (ThiefAllayEntity allay : world.getEntitiesByType(
                    NoellesRolesEntities.THIEF_ALLAY_ENTITY_TYPE,
                    entity -> !entity.isRemoved()
            )) {
                /*
                 * 悦灵是可保存实体，但这里直接调用 writeNbt，明确捕获目标、状态、手持物、位置和无进展计时。
                 * 回溯时不会重新执行召唤或偷窃逻辑，因此也不会产生重复回放。
                 */
                this.thiefAllayEntityData.put(allay.getUuid(), allay.writeNbt(new NbtCompound()));
            }
        }

        private GlobalSnapshot(@NotNull GlobalSnapshot other) {
            this.worldTime = other.worldTime;
            this.forgiveness = other.forgiveness; // 帧数据只读，可在快照副本间共享。
            this.worldStateSnapshot = new TimekeeperWorldStateSnapshot(other.worldStateSnapshot);
            copyNbtMap(other.worldComponents, this.worldComponents);
            copyNbtMap(other.participantWorldData, this.participantWorldData);
            copyPlayerMap(other.players, this.players);
            copyNestedNbtMap(other.participantPlayerData, this.participantPlayerData);
            copyNbtMap(other.bodyEntityData, this.bodyEntityData);
            copyNbtMap(other.itemEntityData, this.itemEntityData);
            copyNbtMap(other.thiefAllayEntityData, this.thiefAllayEntityData);
        }

        public @NotNull GlobalSnapshot copy() {
            return new GlobalSnapshot(this);
        }

        public boolean hasPlayableAliveSnapshot(@NotNull UUID playerUuid) {
            PlayerSnapshot playerSnapshot = this.players.get(playerUuid);
            return playerSnapshot != null && playerSnapshot.isPlayableAlive();
        }

        /** 扩展用已捕获的元数据判断一组玩家的快照能否原子恢复。 */
        public @Nullable NbtCompound mediumSessionState() {
            return this.participantWorldData.get(org.agmas.noellesroles.roles.medium.MediumRewind.ID.toString());
        }

        public void apply(@NotNull ServerWorld world, @NotNull Set<UUID> protectedPlayers, boolean syncClientState) {
            RegistryWrapper.WrapperLookup registryLookup = world.getRegistryManager();

            /*
             * 世界组件先恢复，玩家再恢复。
             * 这样玩家的任务、金币、语音和物品状态回写时，读到的是目标时间点的局内时间与世界运行态。
             * 不恢复 GameWorldComponent 本身，是为了避免 readFromNbt 里的角色变更回放副作用。
             */
            for (ComponentEntry entry : allWorldComponents()) {
                NbtCompound data = this.worldComponents.get(entry.id());
                if (data != null) {
                    restoreComponent(entry.key(), world, data, registryLookup,
                            syncClientState || entry.syncOnIntermediateFrame());
                }
            }

            restoreParticipantWorldData(world, registryLookup, syncClientState);

            this.worldStateSnapshot.restore(world);
            restoreBodyEntities(world);
            restoreItemEntities(world);
            restoreThiefAllayEntities(world);

            for (ServerPlayerEntity player : world.getPlayers()) {
                if (protectedPlayers.contains(player.getUuid())) {
                    continue;
                }

                PlayerSnapshot playerSnapshot = this.players.get(player.getUuid());
                if (playerSnapshot == null) {
                    continue;
                }
                playerSnapshot.apply(player, syncClientState);
                restoreParticipantPlayerData(player, registryLookup, syncClientState);
            }
            if (syncClientState) forgiveness.restore(world, protectedPlayers);
        }

        private void captureParticipantWorldData(
                @NotNull ServerWorld world,
                @NotNull RegistryWrapper.WrapperLookup registryLookup
        ) {
            for (TimekeeperSnapshotParticipant participant : participantsSnapshot()) {
                try {
                    NbtCompound data = participant.captureWorldState(world, registryLookup);
                    if (data != null) {
                        this.participantWorldData.put(participant.id().toString(), data.copy());
                    }
                } catch (RuntimeException exception) {
                    NoellesRolesCore.LOGGER.error(
                            "捕获时停回溯扩展世界状态 {} 失败，本帧将跳过该状态",
                            participant.id(),
                            exception
                    );
                }
            }
        }

        private void captureParticipantPlayerData(
                @NotNull ServerPlayerEntity player,
                @NotNull RegistryWrapper.WrapperLookup registryLookup
        ) {
            Map<String, NbtCompound> playerData = new LinkedHashMap<>();
            for (TimekeeperSnapshotParticipant participant : participantsSnapshot()) {
                try {
                    NbtCompound data = participant.capturePlayerState(player, registryLookup);
                    if (data != null) {
                        playerData.put(participant.id().toString(), data.copy());
                    }
                } catch (RuntimeException exception) {
                    NoellesRolesCore.LOGGER.error(
                            "捕获时停回溯扩展玩家状态 {} ({}) 失败，本帧将跳过该状态",
                            participant.id(),
                            player.getUuid(),
                            exception
                    );
                }
            }
            if (!playerData.isEmpty()) {
                this.participantPlayerData.put(player.getUuid(), playerData);
            }
        }

        private void restoreParticipantWorldData(
                @NotNull ServerWorld world,
                @NotNull RegistryWrapper.WrapperLookup registryLookup,
                boolean syncClientState
        ) {
            for (TimekeeperSnapshotParticipant participant : participantsSnapshot()) {
                NbtCompound data = this.participantWorldData.get(participant.id().toString());
                try {
                    participant.restoreWorldState(
                            world,
                            data == null ? null : data.copy(),
                            registryLookup,
                            syncClientState
                    );
                } catch (RuntimeException exception) {
                    NoellesRolesCore.LOGGER.error(
                            "恢复时停回溯扩展世界状态 {} 失败",
                            participant.id(),
                            exception
                    );
                }
            }
        }

        private void restoreParticipantPlayerData(
                @NotNull ServerPlayerEntity player,
                @NotNull RegistryWrapper.WrapperLookup registryLookup,
                boolean syncClientState
        ) {
            Map<String, NbtCompound> playerData = this.participantPlayerData.get(player.getUuid());
            for (TimekeeperSnapshotParticipant participant : participantsSnapshot()) {
                NbtCompound data = playerData == null ? null : playerData.get(participant.id().toString());
                try {
                    participant.restorePlayerState(
                            player,
                            data == null ? null : data.copy(),
                            registryLookup,
                            syncClientState
                    );
                } catch (RuntimeException exception) {
                    NoellesRolesCore.LOGGER.error(
                            "恢复时停回溯扩展玩家状态 {} ({}) 失败",
                            participant.id(),
                            player.getUuid(),
                            exception
                    );
                }
            }
        }

        private void restoreBodyEntities(@NotNull ServerWorld world) {
            Set<UUID> restored = new HashSet<>();

            for (PlayerBodyEntity body : world.getEntitiesByType(WatheEntities.PLAYER_BODY, body -> true)) {
                NbtCompound targetNbt = this.bodyEntityData.get(body.getUuid());
                if (targetNbt == null) {
                    body.discard();
                    continue;
                }
                body.readNbt(targetNbt.copy());
                restored.add(body.getUuid());
            }

            for (Map.Entry<UUID, NbtCompound> entry : this.bodyEntityData.entrySet()) {
                if (restored.contains(entry.getKey())) {
                    continue;
                }
                PlayerBodyEntity body = WatheEntities.PLAYER_BODY.create(world);
                if (body == null) {
                    continue;
                }
                body.readNbt(entry.getValue().copy());
                if (!body.isRemoved()) {
                    world.spawnEntity(body);
                }
            }
        }

        private void restoreItemEntities(@NotNull ServerWorld world) {
            Set<UUID> restored = new HashSet<>();

            for (ItemEntity item : world.getEntitiesByType(EntityType.ITEM, item -> true)) {
                NbtCompound targetNbt = this.itemEntityData.get(item.getUuid());
                if (targetNbt == null) {
                    item.discard();
                    continue;
                }
                item.readNbt(targetNbt.copy());
                restored.add(item.getUuid());
            }

            for (Map.Entry<UUID, NbtCompound> entry : this.itemEntityData.entrySet()) {
                if (restored.contains(entry.getKey())) {
                    continue;
                }
                ItemEntity item = new ItemEntity(world, 0.0D, 0.0D, 0.0D, ItemStack.EMPTY);
                item.readNbt(entry.getValue().copy());
                if (!item.isRemoved()) {
                    world.spawnEntity(item);
                }
            }
        }

        private void restoreThiefAllayEntities(@NotNull ServerWorld world) {
            Set<UUID> restored = new HashSet<>();
            for (ThiefAllayEntity allay : world.getEntitiesByType(
                    NoellesRolesEntities.THIEF_ALLAY_ENTITY_TYPE,
                    entity -> true
            )) {
                NbtCompound targetNbt = this.thiefAllayEntityData.get(allay.getUuid());
                if (targetNbt == null) {
                    /* 这是目标历史帧之后才召唤的未来实体，静默删除以免制造死亡回放和掉落物。 */
                    allay.discardSilently();
                    continue;
                }
                allay.readNbt(targetNbt.copy());
                restored.add(allay.getUuid());
            }

            for (Map.Entry<UUID, NbtCompound> entry : this.thiefAllayEntityData.entrySet()) {
                if (restored.contains(entry.getKey())) {
                    continue;
                }
                ThiefAllayEntity allay = NoellesRolesEntities.THIEF_ALLAY_ENTITY_TYPE.create(world);
                if (allay == null) {
                    continue;
                }
                allay.readNbt(entry.getValue().copy());
                if (!allay.isRemoved()) {
                    world.spawnEntity(allay);
                }
            }
        }
    }

    public static final class PlayerSnapshot {
        private static final String ALIVE_IN_NON_SURVIVAL_MODE_KEY = "AliveInNonSurvivalMode";

        private final UUID uuid;
        private final boolean aliveAndSurvival;
        private final GameMode gameMode;
        private final boolean aliveOverride;
        private final boolean roundDead;
        private final boolean invisible;
        private final boolean noGravity;
        private final boolean noClip;
        private final Vec3d position;
        private final Vec3d velocity;
        private final float yaw;
        private final float pitch;
        private final float health;
        private final float absorption;
        private final int fireTicks;
        private final int frozenTicks;
        private final int air;
        private final int selectedSlot;
        private final NbtList inventory;
        private final ItemStack cursorStack;
        private final List<StatusEffectInstance> statusEffects;
        private final Map<Item, Integer> itemCooldownTicks;
        private final Map<String, NbtCompound> components = new LinkedHashMap<>();

        private PlayerSnapshot(@NotNull ServerPlayerEntity player) {
            RegistryWrapper.WrapperLookup registryLookup = player.getRegistryManager();
            this.uuid = player.getUuid();
            this.aliveAndSurvival = GameFunctions.isPlayerAliveAndSurvival(player);
            this.gameMode = player.interactionManager.getGameMode();

            NbtCompound lifeStateData = captureComponent(PlayerLifeStateComponent.KEY, player, registryLookup);
            this.aliveOverride = lifeStateData.getBoolean(ALIVE_IN_NON_SURVIVAL_MODE_KEY);
            this.roundDead = lifeStateData.getBoolean("RoundDead");

            this.invisible = player.isInvisible();
            this.noGravity = player.hasNoGravity();
            this.noClip = player.noClip;
            this.position = player.getPos();
            this.velocity = player.getVelocity();
            this.yaw = player.getYaw();
            this.pitch = player.getPitch();
            this.health = player.getHealth();
            this.absorption = player.getAbsorptionAmount();
            this.fireTicks = player.getFireTicks();
            this.frozenTicks = player.getFrozenTicks();
            this.air = player.getAir();
            this.selectedSlot = player.getInventory().selectedSlot;
            this.inventory = player.getInventory().writeNbt(new NbtList());
            this.cursorStack = player.currentScreenHandler.getCursorStack().copy();
            this.statusEffects = copyStatusEffects(player.getStatusEffects());
            this.itemCooldownTicks = captureItemCooldownTicks(player);

            for (ComponentEntry entry : allPlayerComponents()) {
                this.components.put(entry.id(), captureComponent(entry.key(), player, registryLookup));
            }
        }

        private PlayerSnapshot(@NotNull PlayerSnapshot other) {
            this.uuid = other.uuid;
            this.aliveAndSurvival = other.aliveAndSurvival;
            this.gameMode = other.gameMode;
            this.aliveOverride = other.aliveOverride;
            this.roundDead = other.roundDead;
            this.invisible = other.invisible;
            this.noGravity = other.noGravity;
            this.noClip = other.noClip;
            this.position = other.position;
            this.velocity = other.velocity;
            this.yaw = other.yaw;
            this.pitch = other.pitch;
            this.health = other.health;
            this.absorption = other.absorption;
            this.fireTicks = other.fireTicks;
            this.frozenTicks = other.frozenTicks;
            this.air = other.air;
            this.selectedSlot = other.selectedSlot;
            this.inventory = other.inventory.copy();
            this.cursorStack = other.cursorStack.copy();
            this.statusEffects = copyStatusEffects(other.statusEffects);
            this.itemCooldownTicks = new HashMap<>(other.itemCooldownTicks);
            copyNbtMap(other.components, this.components);
        }

        private boolean isPlayableAlive() {
            /*
             * “真实可复活快照”必须同时满足两件事：
             * 1. Wathe 在该快照时间点认为玩家仍属于存活玩家；
             * 2. 玩家当时不在 spectator / creative 这类非正常游玩模式。
             *
             * 第二点很重要。时间狭缝会用 PlayerLifeStateApi 把 spectator 临时标成“玩法存活”，
             * 这样死者能在 30 秒内被回溯救回；但狭缝本身不是复活点。
             * 如果只看 aliveAndSurvival，就会把“特殊存活旁观”误判成真实活人，
             * 导致已经死透的玩家在第二次回溯里过早参与倒放，甚至回到另一个狭缝状态。
             */
            return this.aliveAndSurvival && !PlayerLifeStateApi.isNonSurvivalMode(this.gameMode);
        }

        private void apply(@NotNull ServerPlayerEntity player, boolean syncClientState) {
            RegistryWrapper.WrapperLookup registryLookup = player.getRegistryManager();

            /*
             * 先恢复玩法生命授权，再切模式。
             * 如果快照本身就是“特殊存活旁观”，必须走 PlayerLifeStateApi，
             * 否则 Wathe 的 ServerPlayerEntity.changeGameMode mixin 会把 alive override 清掉。
             */
            if (PlayerLifeStateApi.isNonSurvivalMode(this.gameMode) && this.aliveOverride) {
                PlayerLifeStateApi.changeGameModeAsGameplayAlive(player, this.gameMode);
            } else {
                PlayerLifeStateApi.clearAliveOverride(player);
                if (player.interactionManager.getGameMode() != this.gameMode) {
                    player.changeGameMode(this.gameMode);
                }
            }

            PlayerLifeStateComponent.KEY.get(player).setRoundDead(this.roundDead);
            player.teleport(player.getServerWorld(), this.position.x, this.position.y, this.position.z, this.yaw, this.pitch);
            player.setVelocity(this.velocity);
            player.velocityModified = true;
            /*
             * 恢复玩家实体底层 flag。
             *
             * 灵术师附身会直接使用 setInvisible/noGravity/noClip 把本体变成隐藏空气壳；
             * 这些标记不属于状态效果，也不会随组件 NBT 自动回滚。若不在快照里恢复，
             * 回溯到附身前的时间点时，组件可能已经是 NORMAL，本体却仍保留未来时间线的隐身标记。
             */
            player.setInvisible(this.invisible);
            player.setNoGravity(this.noGravity);
            player.noClip = this.noClip;
            player.setHealth(Math.max(1.0F, this.health));
            player.setAbsorptionAmount(this.absorption);
            player.setFireTicks(this.fireTicks);
            player.setFrozenTicks(this.frozenTicks);
            player.setAir(this.air);
            if (syncClientState) {
                restoreStatusEffects(player);
                player.getInventory().clear();
                player.getInventory().readNbt(this.inventory.copy());
                player.getInventory().selectedSlot = Math.max(0, Math.min(this.selectedSlot, 8));
                player.currentScreenHandler.setCursorStack(this.cursorStack.copy());
                player.getInventory().markDirty();
                player.currentScreenHandler.sendContentUpdates();
                restoreItemCooldownTicks(player, this.itemCooldownTicks);
            }

            boolean wasInTimeRiftBeforeRestore = TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();

            for (ComponentEntry entry : allPlayerComponents()) {
                NbtCompound data = this.components.get(entry.id());
                if (data != null) {
                    restoreComponent(entry.key(), player, data, registryLookup,
                            syncClientState || entry.syncOnIntermediateFrame());
                }
            }

            /* 迈尔斯的冲刺/强制举刀状态需要在组件批量恢复后重新压回实体动作。 */
            MyersPlayerComponent.KEY.get(player).reconcileAfterSnapshotRestore();

            /*
             * 组件和实体 flag 都恢复后，再让灵术师本体状态做一次收口。
             * 这一步只处理灵术师自己的“空气壳运行期缓存”，避免回溯绕过 finishPossession 后，
             * invisible/noClip 或缓存标记滞留在错误时间点。
             */
            SpiritualistPlayerComponent.KEY.get(player).reconcileDetachedBodyShellAfterSnapshotRestore();

            /*
             * 回溯到玩家仍活着的快照时，时间狭缝中的死者应被拉回正常游戏。
             * 这里用恢复前的狭缝标记做判断，因为 TimekeeperPlayerComponent 已经随目标快照恢复：
             * 若目标点仍是活人，旧组件 NBT 通常会把 inTimeRift 还原为 false，
             * 但我们仍需要走一次专门出口来补语音频道和脱离狭缝提示。
             * 注意 Wathe 的 isPlayerAliveAndSurvival 也会把“特殊存活旁观”视作活人；
             * 时间狭缝本身正是这种状态，所以真正复活必须额外要求目标快照不是旁观/创造模式。
             */
            TimekeeperPlayerComponent timekeeperState = TimekeeperPlayerComponent.KEY.get(player);
            boolean targetWasPlayableAlive = isPlayableAlive();
            if (targetWasPlayableAlive && wasInTimeRiftBeforeRestore) {
                timekeeperState.finishTimeRiftAsRewoundAlive();
            }

            if (GameFunctions.isPlayerAliveAndSurvival(player)) {
                TrainVoicePlugin.resetPlayer(this.uuid);
            } else if (!timekeeperState.isInTimeRift()) {
                TrainVoicePlugin.addPlayer(this.uuid);
            } else {
                TrainVoicePlugin.resetPlayer(this.uuid);
            }
        }

        private void restoreStatusEffects(@NotNull ServerPlayerEntity player) {
            player.clearStatusEffects();
            for (StatusEffectInstance effect : this.statusEffects) {
                player.addStatusEffect(new StatusEffectInstance(effect));
            }
        }
    }

    private static @NotNull List<StatusEffectInstance> copyStatusEffects(@NotNull Collection<StatusEffectInstance> source) {
        List<StatusEffectInstance> result = new ArrayList<>();
        for (StatusEffectInstance effect : source) {
            result.add(new StatusEffectInstance(effect));
        }
        return result;
    }

    private static @NotNull Map<Item, Integer> captureItemCooldownTicks(@NotNull ServerPlayerEntity player) {
        Map<Item, Integer> cooldownTicks = new HashMap<>();
        ItemCooldownManager cooldownManager = player.getItemCooldownManager();
        ItemCooldownManagerAccessor accessor = (ItemCooldownManagerAccessor) (Object) cooldownManager;
        int currentTick = accessor.noellesroles$getTick();
        for (Map.Entry<Item, Object> entry : accessor.noellesroles$getEntries().entrySet()) {
            int remainingTicks = ((ItemCooldownEntryAccessor) entry.getValue()).noellesroles$getEndTick() - currentTick;
            if (remainingTicks > 0) {
                cooldownTicks.put(entry.getKey(), remainingTicks);
            }
        }
        return cooldownTicks;
    }

    private static void restoreItemCooldownTicks(@NotNull ServerPlayerEntity player, @NotNull Map<Item, Integer> itemCooldownTicks) {
        ItemCooldownManager cooldownManager = player.getItemCooldownManager();
        List<Item> currentItems = new ArrayList<>(((ItemCooldownManagerAccessor) (Object) cooldownManager).noellesroles$getEntries().keySet());
        for (Item item : currentItems) {
            cooldownManager.remove(item);
        }
        for (Map.Entry<Item, Integer> entry : itemCooldownTicks.entrySet()) {
            if (entry.getValue() > 0) {
                cooldownManager.set(entry.getKey(), entry.getValue());
            }
        }
    }

    private static @NotNull NbtCompound captureComponent(
            @NotNull ComponentKey<? extends Component> key,
            @NotNull Object provider,
            RegistryWrapper.WrapperLookup registryLookup
    ) {
        NbtCompound tag = new NbtCompound();
        if (key == HeliumBuzzPlayerComponent.KEY && provider instanceof net.minecraft.entity.player.PlayerEntity player) {
            /* 调试等级是永久保存的配置，不能被时间回溯覆盖；快照只取普通时间线字段。 */
            HeliumBuzzPlayerComponent.KEY.get(player).writeTimekeeperSnapshot(tag);
        } else {
            key.get(provider).writeToNbt(tag, registryLookup);
        }
        return tag;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void restoreComponent(
            @NotNull ComponentKey<? extends Component> key,
            @NotNull Object provider,
            @NotNull NbtCompound tag,
            RegistryWrapper.WrapperLookup registryLookup,
            boolean syncClientState
    ) {
        Component component = key.get(provider);
        if (key == HeliumBuzzPlayerComponent.KEY && provider instanceof net.minecraft.entity.player.PlayerEntity player) {
            /* 恢复普通变声时保留当前调试等级，满足调试等级永久、全局有效的约定。 */
            HeliumBuzzPlayerComponent.KEY.get(player).readTimekeeperSnapshot(tag.copy());
        } else {
            component.readFromNbt(tag.copy(), registryLookup);
        }
        if (syncClientState) {
            ((ComponentKey) key).sync(provider);
        }
    }

    private static <T> void copyNbtMap(@NotNull Map<T, NbtCompound> source, @NotNull Map<T, NbtCompound> target) {
        for (Map.Entry<T, NbtCompound> entry : source.entrySet()) {
            target.put(entry.getKey(), entry.getValue().copy());
        }
    }

    private static void copyNestedNbtMap(
            @NotNull Map<UUID, Map<String, NbtCompound>> source,
            @NotNull Map<UUID, Map<String, NbtCompound>> target
    ) {
        for (Map.Entry<UUID, Map<String, NbtCompound>> playerEntry : source.entrySet()) {
            Map<String, NbtCompound> copiedPlayerData = new LinkedHashMap<>();
            copyNbtMap(playerEntry.getValue(), copiedPlayerData);
            target.put(playerEntry.getKey(), copiedPlayerData);
        }
    }

    private static void copyPlayerMap(@NotNull Map<UUID, PlayerSnapshot> source, @NotNull Map<UUID, PlayerSnapshot> target) {
        for (Map.Entry<UUID, PlayerSnapshot> entry : source.entrySet()) {
            target.put(entry.getKey(), new PlayerSnapshot(entry.getValue()));
        }
    }

    private record ComponentEntry(
            @NotNull String id,
            @NotNull ComponentKey<? extends Component> key,
            boolean syncOnIntermediateFrame
    ) {
    }

    private record RewindListenerEntry(
            @NotNull String id,
            int priority,
            @NotNull TimekeeperRewindListener listener
    ) {
    }
}
