package org.agmas.noellesroles;

import org.agmas.noellesroles.roles.wizard.WizardMode;

import org.agmas.noellesroles.item.WizardWandItem;

import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunItem;
import org.agmas.noellesroles.roles.demon_hunter.DemonHuntingMarkItem;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import com.mojang.serialization.Codec;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.item.RevolverItem;
import dev.doctor4t.wathe.index.WatheItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.ComponentType;
import net.minecraft.item.Item;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.item.*;
import org.agmas.noellesroles.roles.bomber.BomberPlayerComponent;
import org.agmas.noellesroles.roles.arsonist.ArsonistConstants;
import org.agmas.noellesroles.item.LighterItem;
import org.agmas.noellesroles.roles.cleaner.CleanerConstants;
import org.agmas.noellesroles.roles.cook.CookConstants;
import org.agmas.noellesroles.roles.dreamer.DreamerConstants;
import org.agmas.noellesroles.roles.drugmaker.DrugmakerConstants;
import org.agmas.noellesroles.roles.hacker.HackerConstants;
import org.agmas.noellesroles.roles.bounty_hunter.BountyHunterConstants;
import org.agmas.noellesroles.roles.hunter.HunterConstants;
import org.agmas.noellesroles.roles.kidnapper.KidnapperConstants;
import org.agmas.noellesroles.roles.killer_queen.KillerQueenConstants;
import org.agmas.noellesroles.roles.killer_queen.MarkerStaffItem;
import org.agmas.noellesroles.roles.lich.LichConstants;
import org.agmas.noellesroles.roles.lich.LichMagicBarrierItem;
import org.agmas.noellesroles.roles.lich.LichPsychoStaffItem;
import org.agmas.noellesroles.roles.lich.LichStaffItem;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConstants;
import org.agmas.noellesroles.roles.physician.PhysicianConstants;
import org.agmas.noellesroles.roles.jason.JasonConstants;
import org.agmas.noellesroles.roles.jason.JasonOnceLighterItem;
import org.agmas.noellesroles.roles.jason.JasonThrownWeaponItem;
import org.agmas.noellesroles.roles.spring_trap.SpringTrapConstants;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperConstants;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWatchMode;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWatchState;
import org.agmas.noellesroles.roles.myers.MyersConstants;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskForgiveBatItem;
import org.agmas.noellesroles.roles.vecna.VecnaMarkBatItem;

public class ModItems {
    public static void init() {
        GameConstants.ITEM_COOLDOWNS.put(FAKE_REVOLVER, GameConstants.getInTicks(0,8));
        GameConstants.ITEM_COOLDOWNS.put(TOOLBOX, GameConstants.getInTicks(0, 20));
        GameConstants.ITEM_COOLDOWNS.put(POWER_RESTORATION, GameConstants.getInTicks(1, 0));
        // 飞斧使用固定冷却，避免受 Wathe 初始化顺序影响。
        GameConstants.ITEM_COOLDOWNS.put(THROWING_AXE, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(BLOOD_AXE, SpringTrapConstants.BLOOD_AXE_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(THROWING_SPEED_AXE, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(THROWING_BOMB_AXE, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(SPRING_TRAP, SpringTrapConstants.SPRING_TRAP_COOLDOWN_TICKS);
        // 杰森普通投掷武器购买后一次性使用，不额外走物品冷却。
        GameConstants.ITEM_COOLDOWNS.put(THROWING_BLOOD_AXE, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(THROWING_MACHETE, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(TOMAHAWK, GameConstants.getInTicks(0, 0));
        GameConstants.ITEM_COOLDOWNS.put(THROWING_TOYS_AXE, GameConstants.getInTicks(0, 0));
        // 杰森模式飞镐按需求不消耗且无冷却；真正限制由杰森模式持续时间控制。
        GameConstants.ITEM_COOLDOWNS.put(THROWING_PICKAXE, GameConstants.getInTicks(0, 0));
        // 投掷油桶是一件一次性大件，购买限制走商店价格，不再叠加物品冷却。
        GameConstants.ITEM_COOLDOWNS.put(THROWING_JERRY_CAN, GameConstants.getInTicks(0, 0));
        // 一次性打火机只在油桶投出后临时获得，使用后消耗，不需要冷却。
        GameConstants.ITEM_COOLDOWNS.put(ONCE_LIGHTER, GameConstants.getInTicks(0, 0));
        // 杰森模式商店图标的冷却按用户指定 4 分 15 秒，方便 tooltip 显示真实剩余时间。
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_JASON, JasonConstants.PSYCHO_COOLDOWN_TICKS);
        // 强盗手枪使用固定冷却，与飞斧分开控制，后续改数值也更直观。
        GameConstants.ITEM_COOLDOWNS.put(ROBBER_PISTOL, GameConstants.getInTicks(0, 35));
        /*
         * 赏金手枪有 30 秒开局冷却、15 秒目标击杀冷却、45 秒失败/非目标冷却三种来源。
         * 这里登记最长的失败冷却作为服务端默认值；客户端 tooltip 直接读取每次实际写入的冷却条目。
         */
        GameConstants.ITEM_COOLDOWNS.put(BOUNTY_PISTOL, BountyHunterConstants.BOUNTY_PISTOL_FAILED_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(BOUNTY_DERRINGER, BountyHunterConstants.BOUNTY_DERRINGER_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(BOUNTY_MODE, BountyHunterConstants.BOUNTY_MODE_COOLDOWN_TICKS);
        // 刺刀是刺客的主力近战武器，击杀后进入 35 秒冷却。
        GameConstants.ITEM_COOLDOWNS.put(BAYONET, GameConstants.getInTicks(0, 35));
        // 无声左轮沿用用户指定的 15 秒冷却。
        GameConstants.ITEM_COOLDOWNS.put(SILENCED_REVOLVER, SilencedRevolverItem.COOLDOWN_TICKS);
        // 无声手雷是一次性大件，投出后 5 分钟内无法再次购买。
        GameConstants.ITEM_COOLDOWNS.put(SILENT_GRENADE, GameConstants.getInTicks(5, 0));
        // 定时炸弹存在“开局冷却”和“传递冷却”两种时长。
        // 这里先登记更长的开局冷却作为默认值，客户端 tooltip 再根据当前状态动态修正。
        GameConstants.ITEM_COOLDOWNS.put(TIMED_BOMB, BomberPlayerComponent.BOMBER_START_COOLDOWN_TICKS);
        // 狙击枪同样有多种冷却来源，这里登记开局 30 秒作为默认基线。
        GameConstants.ITEM_COOLDOWNS.put(SNIPER_RIFLE, org.agmas.noellesroles.roles.rememberer.RemembererConstants.SNIPER_START_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(ICON_WEAPON_COOLDOWN_REFRESH, HackerConstants.REFRESH_WEAPON_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(ICON_ABILITY_COOLDOWN_REFRESH, HackerConstants.REFRESH_ABILITY_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(ICON_POTION_EFFECT_REFRESH, HackerConstants.REFRESH_POTION_EFFECT_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(MEDICAL_KIT, PhysicianConstants.MEDICAL_KIT_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(PAN, CookConstants.PAN_COOLDOWN_TICKS);
        // 飞锅和飞斧一样是购买后一次性投掷物，不额外叠加使用冷却。
        GameConstants.ITEM_COOLDOWNS.put(THROWING_PAN, GameConstants.getInTicks(0, 0));
        // 疯魔飞锅的使用限制来自厨师疯魔状态本身，不消耗也不需要额外冷却。
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_THROWING_PAN, GameConstants.getInTicks(0, 0));
        // 厨师疯魔商店图标使用独立 3 分 45 秒冷却，方便 tooltip 显示真实剩余时间。
        GameConstants.ITEM_COOLDOWNS.put(FORGIVE_TIME, FriskConstants.FORGIVE_TIME_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_COOK, CookConstants.PSYCHO_COOK_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(PILL, PhysicianConstants.PILL_COOLDOWN_TICKS);
        // 静语者胶带冷却来自原 StarryExpress Muzzler 配置，现固定为 NoellesRoles 常量。
        GameConstants.ITEM_COOLDOWNS.put(TAPE, MuzzlerConstants.TAPE_COOLDOWN_TICKS);
        // 猎刀和硫酸桶来自 kinssaba，冷却值迁入各自职业常量，避免继续读取 kinssaba config。
        GameConstants.ITEM_COOLDOWNS.put(HUNTING_KNIFE, HunterConstants.HUNTING_KNIFE_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(SULFURIC_ACID_BARREL, CleanerConstants.SULFURIC_ACID_BARREL_COOLDOWN_TICKS);
        // 制毒师/绑匪三件迁移物品的数值全部落在各自职业常量中，不再依赖 kinssaba config。
        GameConstants.ITEM_COOLDOWNS.put(BLOWGUN, DrugmakerConstants.BLOWGUN_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(POISON_INJECTOR, DrugmakerConstants.POISON_INJECTOR_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(DELUSION_SYRINGE, DreamerConstants.DELUSION_SYRINGE_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(KNOCKOUT_DRUG, KidnapperConstants.KNOCKOUT_DRUG_COOLDOWN_TICKS);
        // 纵火犯道具的真实冷却会根据存活人数动态写入，这里登记默认值只用于客户端物品说明。
        GameConstants.ITEM_COOLDOWNS.put(JERRY_CAN, ArsonistConstants.getDouseCooldownTicks(0));
        GameConstants.ITEM_COOLDOWNS.put(LIGHTER, ArsonistConstants.getDouseCooldownTicks(0));
        // 巫妖简易法杖是一次性远程击杀武器，正式玩家使用后进入 10 秒物品冷却。
        GameConstants.ITEM_COOLDOWNS.put(ONCE_STAFF, LichConstants.ONCE_STAFF_COOLDOWN_TICKS);
        // 巫妖疯魔法杖右键瞬发亡灵骷髅，右键冷却按用户要求独立为 2 秒。
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_STAFF, LichConstants.PSYCHO_STAFF_COOLDOWN_TICKS);
        // 魔法屏障使用后消耗，并刷新正式玩家 10 秒物品冷却。
        GameConstants.ITEM_COOLDOWNS.put(MAGIC_BARRIER, LichConstants.MAGIC_BARRIER_ITEM_COOLDOWN_TICKS);
        // 巫妖疯魔商店图标走即时购买逻辑，不进入背包，但仍登记冷却以便 tooltip 显示。
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_LICH, LichConstants.PSYCHO_LICH_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_VECNA, org.agmas.noellesroles.roles.vecna.VecnaConstants.PSYCHO_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(BUTCHER_KNIFE, MyersConstants.BUTCHER_KNIFE_COOLDOWN_TICKS);
        GameConstants.ITEM_COOLDOWNS.put(EVIL_POSSESS, MyersConstants.EVIL_POSSESS_COOLDOWN_TICKS);
        // 杀手皇后疯魔商店图标使用 4 分 30 秒冷却；标记法杖的节奏由攻击速度而不是物品冷却控制。
        GameConstants.ITEM_COOLDOWNS.put(PSYCHO_KILLER_QUEEN, KillerQueenConstants.PSYCHO_COOLDOWN_TICKS);

        /*
         * 这里把 NoellesRoles 自己的“实物道具”挂到 Wathe 的装备创造栏里。
         *
         * 只放对局中会真正拿在手里使用的物品，不把商店图标、即时结算图标塞进来，
         * 这样创造物品栏里的展示会和实际可玩道具保持一致，也不会出现一堆纯按钮占位物。
         *
         * 参考 kinssaba / StupidExpress / StarryExpress 的做法，都是通过 Wathe 的
         * equipment 组来追加扩展物品；这里采用同样的方式，但保持 NoellesRoles 现有的
         * 原生注册方式不变，避免改动面扩大。
         */
        ItemGroupEvents.modifyEntriesEvent(WatheItems.EQUIPMENT_GROUP).register(entries -> {
            // 伪装与进攻类武器
            entries.add(FAKE_KNIFE);
            entries.add(FAKE_GRENADE);
            entries.add(FAKE_REVOLVER);
            entries.add(THROWING_AXE);
            entries.add(BLOOD_AXE);
            entries.add(COLORFUL_AXE);
            entries.add(THROWING_SPEED_AXE);
            entries.add(THROWING_BOMB_AXE);
            entries.add(THROWING_BLOOD_AXE);
            entries.add(THROWING_MACHETE);
            entries.add(TOMAHAWK);
            entries.add(THROWING_TOYS_AXE);
            entries.add(THROWING_PICKAXE);
            entries.add(THROWING_JERRY_CAN);
            entries.add(ONCE_LIGHTER);
            entries.add(CRYSTAL_BALL);
            entries.add(ROBBER_PISTOL);
            entries.add(BOUNTY_PISTOL);
            entries.add(BOUNTY_DERRINGER);
            entries.add(BAYONET);
            entries.add(SILENCED_REVOLVER);
            entries.add(SILENT_GRENADE);
            entries.add(BUTCHER_KNIFE);

            // 猎魔人整组装备，便于在创造物品栏拿取和查看说明。
            entries.add(HUNTING_GUN);
            entries.add(DEMON_HUNTING_MARK);
            entries.add(DEMON_HUNTING_TIME);
            entries.add(DEMON_HUNTING_RIGHT_GUN);
            entries.add(DEMON_HUNTING_LEFT_GUN);

            // 角色机制与功能道具
            entries.add(MASTER_KEY);
            entries.add(DELUSION_VIAL);
            entries.add(ACID_SOLUTION);
            entries.add(DELUSION_SYRINGE);
            entries.add(WIND_MARK);
            entries.add(DREAM_IMPRINT);
            entries.add(MEDICAL_KIT);
            entries.add(PAN);
            entries.add(THROWING_PAN);
            entries.add(PSYCHO_THROWING_PAN);
            entries.add(PILL);
            entries.add(TAPE);
            entries.add(HUNTING_KNIFE);
            entries.add(SULFURIC_ACID_BARREL);
            entries.add(BLOWGUN);
            entries.add(POISON_INJECTOR);
            entries.add(KNOCKOUT_DRUG);
            entries.add(MORPH_REAGENT);
            entries.add(MORPH_DEVICE);
            entries.add(JERRY_CAN);
            entries.add(LIGHTER);
            entries.add(ONCE_STAFF);
            entries.add(PSYCHO_STAFF);
            entries.add(MARKER_STAFF);
            entries.add(MARK_BAT);
            entries.add(FORGIVE_BAT); // 宽恕时刻仅是商店按钮，不加入创造物品栏。
            entries.add(MAGIC_BARRIER);
            entries.add(PHONE);
            entries.add(DEFENSE_VIAL);
            entries.add(DOORPASSING_POTION);
            entries.add(POWER_POTION);
            entries.add(INVISIBILITY_POTION);
            entries.add(INSTINCT_POTION);
            entries.add(TRUTH_POTION);
            entries.add(SEDATIVE);
            entries.add(ROLE_MINE);
            entries.add(TOOLBOX);
            entries.add(CAPTURE_DEVICE);
            entries.add(TIMED_BOMB);
            entries.add(SNIPER_RIFLE);
            entries.add(SNIPER_RIFLE_BULLET);
            entries.add(SLEEPING_BAG);
            entries.add(BOOK);
            entries.add(DYING_WATCH);
            entries.add(WAND);


        });
    }

    /**
     * 狙击枪当前装填弹药量。
     *
     * <p>追忆者的狙击枪需要把“装了几发子弹”稳定写在物品本体上，
     * 这样无论是装填、切格子、掉落还是回放读取，都能直接从同一份数据源拿到结果。</p>
     */
    public static final ComponentType<Integer> SNIPER_AMMO = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "sniper_ammo"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.INTEGER)
                    .build()
    );

    /**
     * 标记“赏金模式临时给予”的德林加。
     *
     * <p>结束赏金模式时只移除带这个标记的那一把，避免误删玩家通过其他来源拿到的普通赏金德林加。</p>
     */
    public static final ComponentType<Boolean> BOUNTY_MODE_GRANTED = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "bounty_mode_granted"),
            ComponentType.<Boolean>builder()
                    .codec(Codec.BOOL)
                    .packetCodec(PacketCodecs.BOOL)
                    .build()
    );

    /**
     * 标记“执照恶棍时刻临时给予”的 Wathe 物品。
     *
     * <p>执照恶棍时刻会被亡命时刻临时压制。回收时只删除带此标记的副本，
     * 避免误删玩家原本持有、商店购买或其它职业给予的同类物品。</p>
     */
    public static final ComponentType<Boolean> LICENSED_VILLAIN_MOMENT_GRANTED = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "licensed_villain_moment_granted"),
            ComponentType.<Boolean>builder()
                    .codec(Codec.BOOL)
                    .packetCodec(PacketCodecs.BOOL)
                    .build()
    );

    /**
     * 标记“影子小丑第四阶段临时补发”的 Wathe 物品。
     *
     * <p>第三阶段已经获得的左轮或开锁器不会带这个标记，因此亡命徒让位时
     * 只会撤回谢幕时刻的额外补给，不会破坏缔结誓言阶段本来就拥有的机制。</p>
     */
    public static final ComponentType<Boolean> SHADOW_JESTER_CURTAIN_CALL_GRANTED = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "shadow_jester_curtain_call_granted"),
            ComponentType.<Boolean>builder()
                    .codec(Codec.BOOL)
                    .packetCodec(PacketCodecs.BOOL)
                    .build()
    );

    /**
     * 濒毁怀表当前状态。
     *
     * <p>0=普通、1=损坏、2=精致。这里刻意用 int 而不是字符串，
     * 是为了让物品数据组件的网络同步更轻，同时避免旧存档里写入未知字符串导致模型谓词崩掉。</p>
     */
    public static final ComponentType<Integer> TIMEKEEPER_WATCH_STATE = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "timekeeper_watch_state"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.INTEGER)
                    .build()
    );

    /**
     * 濒毁怀表当前选择的技能模式。
     *
     * <p>0=物品加速、1=技能加速、2=时间回溯。服务端右键使用时只信任这份组件数据，
     * 客户端左键切换后也会发包给服务端写回，保证 HUD/tooltip/实际效果读同一份状态。</p>
     */
    public static final ComponentType<Integer> TIMEKEEPER_WATCH_MODE = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(NoellesRolesCore.MOD_ID, "timekeeper_watch_mode"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.INTEGER)
                    .build()
    );
    ///添加noellesroles的物品
    /** 魔杖当前模式及本次缴械掉落的实例标记，分别保存于实际堆栈。 */
    public static final ComponentType<Integer> WAND_MODE = Registry.register(
            Registries.DATA_COMPONENT_TYPE, NoellesRolesCore.id("wand_mode"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build());
    public static final ComponentType<String> WAND_DISARM_LOCK = Registry.register(
            Registries.DATA_COMPONENT_TYPE, NoellesRolesCore.id("wand_disarm_lock"),
            ComponentType.<String>builder().codec(Codec.STRING).packetCodec(PacketCodecs.STRING).build());

    // 魔法少女开局持有的魔杖
    public static final Item WAND = register(new WizardWandItem(new Item.Settings().maxCount(1)
            .component(WAND_MODE, WizardMode.ATTACK.ordinal())), "wand");

    //假刀
    public static final Item FAKE_KNIFE = register(
            new FakeKnifeItem(new Item.Settings().maxCount(1)),
            "fake_knife"
    );
    //假手雷
    public static final Item FAKE_GRENADE = register(
            new FakeGrenadeItem(new Item.Settings().maxCount(1)),
            "fake_grenade"
    );
    //假枪
    public static final Item FAKE_REVOLVER = register(
            new RevolverItem(new Item.Settings().maxCount(1)),
            "fake_revolver"
    );
    //飞斧
    public static final Item THROWING_AXE = register(
            new ThrowingAxeItem(new Item.Settings().maxCount(1)),
            "throwing_axe"
    );
    // 血斧
    public static final Item BLOOD_AXE = register(
            new BloodAxeItem(new Item.Settings().maxCount(1)),
            "blood_axe"
    );
    // 彩虹斧
    public static final Item COLORFUL_AXE = register(
            new ColorfulAxeItem(new Item.Settings().maxCount(1)),
            "colorful_axe"
    );
    // 增速飞斧
    public static final Item THROWING_SPEED_AXE = register(
            new ThrowingAxeItem(new Item.Settings().maxCount(1)),
            "throwing_speed_axe"
    );
    // 爆炸飞斧
    public static final Item THROWING_BOMB_AXE = register(
            new ThrowingAxeItem(new Item.Settings().maxCount(1)),
            "throwing_bomb_axe"
    );
    // 杰森沾血飞斧：蓄力投掷后造成重伤倒地。
    public static final Item THROWING_BLOOD_AXE = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "throwing_blood_axe"
    );
    // 杰森投掷砍刀：蓄力投掷后造成重伤倒地。
    public static final Item THROWING_MACHETE = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "throwing_machete"
    );
    // 杰森战斧：蓄力投掷后造成重伤倒地。
    public static final Item TOMAHAWK = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "tomahawk"
    );
    // 杰森玩具飞斧：蓄力投掷后造成重伤倒地。
    public static final Item THROWING_TOYS_AXE = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "throwing_toys_axe"
    );
    // 杰森模式飞镐：疯魔期间授予，投掷不消耗且无冷却。
    public static final Item THROWING_PICKAXE = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "throwing_pickaxe"
    );
    // 杰森投掷油桶：落地后给范围内玩家沾油，并等待打火机或自动点燃。
    public static final Item THROWING_JERRY_CAN = register(
            new JasonThrownWeaponItem(new Item.Settings().maxCount(1)),
            "throwing_jerry_can"
    );
    // 杰森一次性打火机：只用于点燃自己已经落地的投掷油桶。
    public static final Item ONCE_LIGHTER = register(
            new JasonOnceLighterItem(new Item.Settings().maxCount(1)),
            "once_lighter"
    );
    //水晶球
    public static final Item CRYSTAL_BALL = register(
            new CrystalBallItem(new Item.Settings().maxCount(1)),
            "crystal_ball"
    );
    // 先知查询图标仅作商店条目和购买回放的展示物，创造物品栏不添加这四项。
    public static final Item SEARCH_CIVILIANS_NUMBER = register(new Item(new Item.Settings()), "search_civilians_number");
    public static final Item SEARCH_VIGILANTES_NUMBER = register(new Item(new Item.Settings()), "search_vigilantes_number");
    public static final Item SEARCH_KILLERS_NUMBER = register(new Item(new Item.Settings()), "search_killers_number");
    public static final Item SEARCH_NEUTRALS_NUMBER = register(new Item(new Item.Settings()), "search_neutrals_number");
    //强盗手枪
    public static final Item ROBBER_PISTOL = register(
            new RobberPistolItem(new Item.Settings().maxCount(1)),
            "robber_pistol"
    );
    //赏金手枪
    public static final Item BOUNTY_PISTOL = register(
            new BountyPistolItem(new Item.Settings().maxCount(1)),
            "bounty_pistol"
    );
    //赏金德林加
    public static final Item BOUNTY_DERRINGER = register(
            new BountyDerringerItem(new Item.Settings().maxCount(1)),
            "bounty_derringer"
    );
    // 刺刀
    public static final Item BAYONET = register(
            new BayonetItem(new Item.Settings().maxCount(1)),
            "bayonet"
    );
    // 无声左轮
    public static final Item SILENCED_REVOLVER = register(
            new SilencedRevolverItem(new Item.Settings().maxCount(1)),
            "silenced_revolver"
    );
    // 无声手雷
    public static final Item SILENT_GRENADE = register(
            new SilentGrenadeItem(new Item.Settings().maxCount(1)),
            "silent_grenade"
    );
    //万能钥匙
    public static final Item MASTER_KEY = register(
            new Item(new Item.Settings().maxCount(1)),
            "master_key"
    );
    //幻觉试剂
    public static final Item DELUSION_VIAL = register(
            new Item(new Item.Settings().maxCount(1)),
            "delusion_vial"
    );
    /** 杀手皇后可混入托盘食品或饮品的酸液。 */
    public static final Item ACID_SOLUTION = register(
            new Item(new Item.Settings().maxCount(KillerQueenConstants.ITEM_MAX_COUNT)),
            "acid_solution"
    );
    // 幻觉注剂：蓄力瞄准 3 格内玩家，成功后直接复用幻觉组件。
    public static final Item DELUSION_SYRINGE = register(
            new DelusionSyringeItem(new Item.Settings().maxCount(1)),
            "delusion_syringe"
    );
    //风之印记
    public static final Item WIND_MARK = register(
            new WindMarkItem(new Item.Settings().maxCount(1)),
            "wind_mark"
    );
    //梦之印记
    public static final Item DREAM_IMPRINT = register(
            // 梦者最多只能动态拿到 3 个梦之印记；堆叠上限也跟随常量，避免创造栏/其它交付入口出现 4 个一组的旧上限。
            new DreamImprintItem(new Item.Settings().maxCount(DreamerConstants.MAX_DREAM_IMPRINT_COUNT)),
            "dream_imprint"
    );
    //医疗箱
    public static final Item MEDICAL_KIT = register(
            new MedicalKitItem(new Item.Settings().maxCount(1)),
            "medical_kit"
    );
    //平底锅
    public static final Item PAN = register(
            new PanItem(new Item.Settings().maxCount(1)),
            "pan"
    );
    // 飞锅：蓄力投掷后贯穿路径上的玩家并造成平底锅眩晕效果。
    public static final Item THROWING_PAN = register(
            new ThrowingPanItem(new Item.Settings().maxCount(1)),
            "throwing_pan"
    );
    // 疯魔飞锅：厨师疯魔期间授予，投掷不消耗且落地后短时间清理。
    public static final Item PSYCHO_THROWING_PAN = register(
            new ThrowingPanItem(new Item.Settings().maxCount(1)),
            "psycho_throwing_pan"
    );
    //药丸
    public static final Item PILL = register(
            new PillItem(new Item.Settings().maxCount(1)),
            "pill"
    );
    //静语者胶带
    public static final Item TAPE = register(
            new TapeItem(new Item.Settings().maxCount(1)),
            "tape"
    );
    // 猎刀
    public static final Item HUNTING_KNIFE = register(
            new HuntingKnifeItem(new Item.Settings().maxCount(1)),
            "hunting_knife"
    );
    // 硫酸桶
    public static final Item SULFURIC_ACID_BARREL = register(
            new SulfuricAcidBarrelItem(new Item.Settings().maxCount(1)),
            "sulfuric_acid_barrel"
    );
    // 吹矢
    public static final Item BLOWGUN = register(
            new BlowgunItem(new Item.Settings().maxCount(1)),
            "blowgun"
    );
    // 毒液注射器
    public static final Item POISON_INJECTOR = register(
            new PoisonInjectorItem(new Item.Settings().maxCount(1)),
            "poison_injector"
    );
    // 迷药
    public static final Item KNOCKOUT_DRUG = register(
            new KnockoutDrugItem(new Item.Settings().maxCount(4)),
            "knockout_drug"
    );
    // 变形试剂
    public static final Item MORPH_REAGENT = register(
            new MorphReagentItem(new Item.Settings().maxCount(1)),
            "morph_reagent"
    );
    // 变形遥控器
    public static final Item MORPH_DEVICE = register(
            new MorphDeviceItem(new Item.Settings().maxCount(1)),
            "morph_device"
    );
    // 汽油桶
    public static final Item JERRY_CAN = register(
            new Item(new Item.Settings().maxCount(1)),
            "jerry_can"
    );
    // 打火机
    public static final Item LIGHTER = register(
            new LighterItem(new Item.Settings().maxCount(1)),
            "lighter"
    );
    //黑客手机
    public static final Item PHONE = register(
            new PhoneItem(new Item.Settings().maxCount(1)),
            "phone"
    );
    //防御试剂
    public static final Item DOORPASSING_POTION = register(new Item(new Item.Settings()), "doorpassing_potion");
    public static final Item POWER_POTION = register(new Item(new Item.Settings()), "power_potion");
    public static final Item INVISIBILITY_POTION = register(new Item(new Item.Settings()), "invisibility_potion");
    public static final Item INSTINCT_POTION = register(new Item(new Item.Settings()), "instinct_potion");
    public static final Item TRUTH_POTION = register(new Item(new Item.Settings()), "truth_potion");
    public static final Item PROFESSOR_REMOTE_FEEDING_REFRESH = register(new Item(new Item.Settings()), "professor_remote_feeding_refresh");

    public static final Item DEFENSE_VIAL = register(
            new Item(new Item.Settings().maxCount(1)),
            "defense_vial"
    );
    //镇静试剂
    public static final Item SEDATIVE = register(
            new Item(new Item.Settings().maxCount(1)),
            "sedative"
    );
    //角色装置检测器
    public static final Item ROLE_MINE = register(
            new RoleMineItem(new Item.Settings().maxCount(1)),
            "role_mine"
    );
    //工具箱
    public static final Item TOOLBOX = register(
            new ToolboxItem(new Item.Settings().maxCount(1)),
            "toolbox"
    );
    //捕捉装置
    public static final Item CAPTURE_DEVICE = register(
            new CaptureDeviceItem(new Item.Settings().maxCount(1)),
            "capture_device"
    );
    //定时炸弹
    public static final Item TIMED_BOMB = register(
            new TimedBombItem(new Item.Settings().maxCount(1)),
            "timed_bomb"
    );
    //狙击枪
    public static final Item SNIPER_RIFLE = register(
            new SniperRifleItem(new Item.Settings().maxCount(1).component(SNIPER_AMMO, 0)),
            "sniper_rifle"
    );
    //狙击枪子弹
    public static final Item SNIPER_RIFLE_BULLET = register(
            new SniperRifleBulletItem(new Item.Settings()),
            "sniper_rifle_bullet"
    );
    //睡袋
    public static final Item SLEEPING_BAG = register(
            new Item(new Item.Settings().maxCount(1)),
            "sleeping_bag"
    );
    //图书
    public static final Item BOOK = register(
            new Item(new Item.Settings().maxCount(1)),
            "book"
    );
    // 濒毁怀表：时停者开局获得的核心物品，状态与模式由上方数据组件保存。
    public static final Item DYING_WATCH = register(
            new TimekeeperWatchItem(new Item.Settings()
                    .maxCount(KillerQueenConstants.ITEM_MAX_COUNT)
                    .component(TIMEKEEPER_WATCH_STATE, TimekeeperWatchState.NORMAL.ordinal())
                    .component(TIMEKEEPER_WATCH_MODE, TimekeeperWatchMode.ITEM_ACCELERATE.ordinal())),
            "dying_watch"
    );
    // 简易法杖：巫妖默认商店替代左轮的一次性扇形骷髅发射物。
    public static final Item ONCE_STAFF = register(
            new LichStaffItem(new Item.Settings().maxCount(1)),
            "once_staff"
    );
    // 疯魔法杖：巫妖疯魔 profile 授予，左键走 Wathe 疯魔近战击杀链，右键释放亡灵骷髅。
    public static final Item PSYCHO_STAFF = register(
            new LichPsychoStaffItem(new Item.Settings()
                    .maxCount(1)
                    // 主手攻击速度必须写入物品属性，否则 Wathe 的满力球棒击杀会按空手速度触发。
                    .attributeModifiers(LichPsychoStaffItem.createAttributeModifiers())),
            "psycho_staff"
    );
    // 魔法屏障：蓄力后生成前飞粒子球，压制好人/义警/独立中立的武器与能力冷却。
    public static final Item MAGIC_BARRIER = register(
            new LichMagicBarrierItem(new Item.Settings().maxCount(1)),
            "magic_barrier"
    );
    
    ///添加noellesroles的商店图标
    //服务员随机食物图标
    public static final Item RANDOM_FOOD = register(
            new Item(new Item.Settings().maxCount(1)),
            "random_food"
    );
    //服务员随机饮品图标
    public static final Item RANDOM_DRINK = register(
            new Item(new Item.Settings().maxCount(1)),
            "random_drink"
    );
    //服务员随机药水图标
    public static final Item RANDOM_POTION = register(
            new Item(new Item.Settings().maxCount(1)),
            "random_potion"
    );
    // 赏金模式图标：购买后立即进入赏金德林加模式，不会作为普通物品进入背包。
    public static final Item BOUNTY_MODE = register(
            new Item(new Item.Settings().maxCount(1)),
            "bounty_mode"
    );
    // 弹簧陷阱状态图标：购买后立即启动状态，不进入背包。
    public static final Item SPRING_TRAP = register(
            new SpringTrapShopIconItem(new Item.Settings().maxCount(1)),
            "spring_trap"
    );
    // 弹簧陷阱续时器图标：购买后直接延长当前状态，不进入背包。
    public static final Item SPRING_TRAP_ADDTIME = register(
            new SpringTrapShopIconItem(new Item.Settings().maxCount(1)),
            "spring_trap_addtime"
    );
    // 杰森随机投掷武器商店图标：购买后随机交付四种普通投掷武器之一。
    public static final Item RANDOM_THROWING_WEAPON = register(
            new Item(new Item.Settings().maxCount(1)),
            "random_throwing_weapon"
    );
    // 杰森模式商店图标：购买后启动杰森专属疯魔 profile，不进入背包。
    public static final Item PSYCHO_JASON = register(
            new Item(new Item.Settings().maxCount(1)),
            "psycho_jason"
    );
    // 厨师疯魔商店图标：购买后直接启动厨师专属疯魔，不作为普通物品进入背包。
    public static final Item PSYCHO_COOK = register(
            new Item(new Item.Settings().maxCount(1)),
            "psycho_cook"
    );
    // 巫妖疯魔商店图标：购买时立即启动巫妖专属疯魔，不作为普通物品交付。
    public static final Item PSYCHO_LICH = register(
            new Item(new Item.Settings().maxCount(1)),
            "psycho_lich"
    );
    /** 杀手皇后疯魔期间由 profile 临时授予的非致死标记法杖。 */
    public static final Item MARKER_STAFF = register(
            new MarkerStaffItem(new Item.Settings()
                    .maxCount(KillerQueenConstants.ITEM_MAX_COUNT)
                    .attributeModifiers(MarkerStaffItem.createAttributeModifiers())),
            "marker_staff"
    );
    /** 蓄力对玩家或自己施加猎魔爪印。 */
    public static final Item DEMON_HUNTING_MARK = register(new DemonHuntingMarkItem(new Item.Settings().maxCount(DemonHunterConstants.MARK_STACK_SIZE)), "demon_hunting_mark");
    /** 开局配发的猎枪，非猎魔人可按普通左轮规则使用。 */
    public static final Item HUNTING_GUN = register(new DemonHunterGunItem(new Item.Settings().maxCount(DemonHunterConstants.EQUIPMENT_STACK_SIZE)), "hunting_gun");
    /** 猎魔时刻的主手枪。 */
    public static final Item DEMON_HUNTING_RIGHT_GUN = register(new DemonHunterGunItem(new Item.Settings().maxCount(DemonHunterConstants.EQUIPMENT_STACK_SIZE)), "demon_hunting_right_gun");
    /** 猎魔时刻的副手枪。 */
    public static final Item DEMON_HUNTING_LEFT_GUN = register(new DemonHunterGunItem(new Item.Settings().maxCount(DemonHunterConstants.EQUIPMENT_STACK_SIZE)), "demon_hunting_left_gun");
    /** 立即启动猎魔时刻的商店图标。 */
    public static final Item DEMON_HUNTING_TIME = register(new Item(new Item.Settings().maxCount(DemonHunterConstants.EQUIPMENT_STACK_SIZE)), "demon_hunting_time");
    /** 购买后立即启动杀手皇后疯魔的商店图标。 */
    public static final Item PSYCHO_KILLER_QUEEN = register(
            new Item(new Item.Settings().maxCount(KillerQueenConstants.ITEM_MAX_COUNT)),
            "psycho_killer_queen"
    );
    // 维克那颠倒疯魔商店图标：购买后立即启动专属疯魔 profile。
    public static final Item PSYCHO_VECNA = register(new Item(new Item.Settings().maxCount(1)), "psycho_vecna");
    // 颠倒疯魔临时授予的实物球棒，创造栏也可拿取未绑定的调试副本。
    public static final Item MARK_BAT = register(new VecnaMarkBatItem(), "mark_bat");
    // Frisk 的球棒保留独立攻击速度，图标只作为即时购买及物品冷却的标识。
    public static final Item FORGIVE_BAT = register(new FriskForgiveBatItem(), "forgive_bat");
    public static final Item FORGIVE_TIME = register(new Item(new Item.Settings().maxCount(FriskConstants.MAX_STACK)), "forgive_time");
    /** 迈尔斯恶灵附身期间授予的屠刀。 */
    public static final Item BUTCHER_KNIFE = register(
            new MyersButcherKnifeItem(new Item.Settings().maxCount(1)), "butcher_knife"
    );
    /** 恶灵附身商店即时购买图标。 */
    public static final Item EVIL_POSSESS = register(
            new Item(new Item.Settings().maxCount(1)), "evil_possess"
    );
    // 维克那游戏时间增加商店图标：购买后立即增加 30 秒，不进入背包。
    public static final Item VECNA_ADDTIME = register(new Item(new Item.Settings().maxCount(1)), "vecna_addtime");
    //电力恢复装置
    public static final Item POWER_RESTORATION = register(
            new PowerRestorationItem(new Item.Settings().maxCount(1)),
            "power_restoration"
    );
    // 刺刀冷却刷新图标
    public static final Item BAYONET_COLDOWN_REFRESH = register(
            new BayonetCooldownRefreshItem(new Item.Settings().maxCount(1)),
            "bayonet_coldown_refresh"
    );
    // 黑客刷新武器冷却图标
    public static final Item ICON_WEAPON_COOLDOWN_REFRESH = register(
            new Item(new Item.Settings().maxCount(1)),
            "icon_weapon_cooldown_refresh"
    );
    // 黑客刷新技能冷却图标
    public static final Item ICON_ABILITY_COOLDOWN_REFRESH = register(
            new Item(new Item.Settings().maxCount(1)),
            "icon_ability_cooldown_refresh"
    );
    // 黑客清除药水状态图标
    public static final Item ICON_POTION_EFFECT_REFRESH = register(
            new Item(new Item.Settings().maxCount(1)),
            "icon_potion_effect_refresh"
    );
    // 回溯保护商店图标：购买成功只写入玩家标记，不会发进背包。
    public static final Item DYING_WATCH_PROTECT = register(
            new Item(new Item.Settings().maxCount(1)),
            "dying_watch_protect"
    );



    public static Item register(Item item, String id) {
        // Create the identifier for the item.
        Identifier itemID = Identifier.of(NoellesRolesCore.MOD_ID, id);

        // Register the item.
        Item registeredItem = Registry.register(Registries.ITEM, itemID, item);

        // Return the registered item!
        return registeredItem;
    }

}
