package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.game.GameConstants;

/** 猎魔人独立玩法数值，复用 Wathe 本体规则的数值则从本体直接读取。 */
public final class DemonHunterConstants {
    /** 职业名、公告与被疯魔看到时使用的职业色。 */
    public static final int ROLE_COLOR = 0x789BD2;
    /** 满心情时的心情条颜色。 */
    public static final int MOOD_HAPPY = 0xD7BE1E;
    /** 中等阈值处的心情条颜色。 */
    public static final int MOOD_MID = 0xD7821E;
    /** 低落阈值及以下的心情条颜色。 */
    public static final int MOOD_LOW = 0xD7461E;
    /** 猎魔时刻倒计时条颜色。 */
    public static final int PSYCHO_BAR = 0x3273C8;
    /** 猎魔时刻跑马文字颜色。 */
    public static final int PSYCHO_TEXT = 0x507DCD;
    /** 符合可视条件时的爪印描边颜色。 */
    public static final int MARK_COLOR = 0xC8AF32;
    /** 常规随机分配最大名额。 */
    public static final int MAX_RANDOM_COUNT = 1;
    /** 单次完成心情任务的金币收入。 */
    public static final int TASK_INCOME = 50;
    /** 每次购买一个爪印的价格。 */
    public static final int MARK_PRICE = 35;
    /** 购买一次猎魔时刻的价格。 */
    public static final int MOMENT_PRICE = 255;
    /** 猎魔爪印的最大堆叠数量。 */
    public static final int MARK_STACK_SIZE = 4;
    /** 枪械和猎魔时刻图标的最大堆叠数量。 */
    public static final int EQUIPMENT_STACK_SIZE = 1;
    /** 爪印蓄力时间，4 tick 为 0.2 秒。 */
    public static final int MARK_CHARGE = 4;
    /** 原版长按物品的使用计时初值，实际施加时机由松手与蓄力阈值判定。 */
    public static final int MARK_MAX_USE_TICKS = GameConstants.getInTicks(60, 0);
    /** 给其他玩家上爪印的准心射线距离。 */
    public static final double MARK_RANGE = 2.0;
    /** 被标记玩家保留爪印的时间。 */
    public static final int MARK_DURATION = GameConstants.getInTicks(3, 10);
    /** 击杀带印玩家的敌对疯魔定身时间。 */
    public static final int VICTIM_MARK_ROOT = GameConstants.getInTicks(0, 5);
    /** 带印敌对疯魔击杀其他玩家后的定身时间。 */
    public static final int KILLER_MARK_ROOT = GameConstants.getInTicks(0, 3);
    /** 带印平民和义警开疯魔时的速度倍率。 */
    public static final float MARK_SPEED_MULTIPLIER = 2.5F;
    /** 猎枪射程。 */
    public static final double HUNTING_GUN_RANGE = 25.0;
    /** 开局配发猎枪时施加的初始冷却。 */
    public static final int HUNTING_GUN_START_COOLDOWN_TICKS = GameConstants.getInTicks(0, 30);
    /** 猎魔时刻双枪各自的射程。 */
    public static final double DUAL_GUN_RANGE = 30.0;
    /** 猎枪命中敌对疯魔时的基础冷却。 */
    public static final int HUNTING_GUN_PSYCHO_COOLDOWN = GameConstants.getInTicks(0, 4);
    /** 双枪正常开火时的基础冷却。 */
    public static final int DUAL_GUN_COOLDOWN = GameConstants.getInTicks(0, 4);
    /** 双枪命中敌对疯魔时的基础冷却。 */
    public static final int DUAL_GUN_PSYCHO_COOLDOWN = GameConstants.getInTicks(0, 2);
    /** 普通猎枪因误伤掉落时的拾取延迟，沿用左轮的长度。 */
    public static final int PENALTY_PICKUP_DELAY = 10;
    /** 猎魔时刻持续时间。 */
    public static final int MOMENT_DURATION = GameConstants.getInTicks(1, 7);
    /** 从成功购买时起算的冷却。 */
    public static final int MOMENT_COOLDOWN = GameConstants.getInTicks(3, 50);
    /** 进入时刻时获得的疯魔护盾层数。 */
    public static final int MOMENT_ARMOUR = 1;
    /** 猎魔时刻发放原版夜视 I，持续时间直接使用疯魔剩余 tick。 */
    public static final int MOMENT_NIGHT_VISION_AMPLIFIER = 0;
    /** 状态效果与疯魔可能在同一 tick 内先后递减，容许 1 tick 的顺序差。 */
    public static final int MOMENT_NIGHT_VISION_TICK_TOLERANCE = 1;
    /** 猎魔音乐的淡出时长。 */
    public static final int MUSIC_FADE_TICKS = GameConstants.getInTicks(0, 1);
    /** 在通用枪械处理前拦截旧的主手专用通道，避免同一把枪走两次结算。 */
    public static final int LEGACY_GUN_GUARD_PRIORITY = 10_000;
    /** 在速度加成之后归零，使自主移动受到定身限制。 */
    public static final int ROOT_SPEED_PRIORITY = -10_000;
    /** 定身输入比普通武器和能力输入优先。 */
    public static final int ROOT_INPUT_PRIORITY = 10_000;
    /** 本能被动描边低于常规主动处理。 */
    public static final int PASSIVE_INSTINCT_PRIORITY = -100;
    /** 主动看猎魔人的颜色优先于 Wathe 默认本能色。 */
    public static final int ACTIVE_INSTINCT_PRIORITY = 30;
    /** 猎魔武器准心优先于 Wathe 通用左轮准心。 */
    public static final int CROSSHAIR_PRIORITY = 100;
    /** 优先清理刚死亡的人，确保进入时间狭缝前解除爪印。 */
    public static final int DEATH_PRIORITY_OFFSET = 10;
    /** 枪击校验和技能射线的浮点边界容差。 */
    public static final double RAY_EPSILON = 1.0E-6;
    /** 与左轮约定一致，打空时没有可送交服务端的目标实体。 */
    public static final int MISSED_SHOT_TARGET = -1;
    /** 客户端扣扳机时的抬枪角度，使用 Wathe 左轮的后坐力幅度。 */
    public static final float GUN_RECOIL_DEGREES = 4.0F;

    private DemonHunterConstants() {
    }
}
