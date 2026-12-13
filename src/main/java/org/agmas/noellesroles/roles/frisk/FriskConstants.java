package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.game.GameConstants;

/** Frisk 的平衡数值和界面参数。时间由 Wathe 统一换算为游戏刻。 */
public final class FriskConstants {
    private FriskConstants() {}

    /** 职业色，公告、提示与心情条共用 RGB(230, 7, 248)。 */
    public static final int ROLE_COLOR = 0xE607F8;
    /** 每局随机分配的 Frisk 数量上限，调试强制职业不受此限制。 */
    public static final int MAX_ROLE_COUNT = 1;
    /** 每完成一个正常心情任务获得的金币。 */
    public static final int TASK_INCOME_COINS = 50;
    /** 商店购买一次宽恕时刻所需的金币。 */
    public static final int FORGIVE_TIME_PRICE = 275;
    /** 宽恕时刻和配套夜视的持续时间。 */
    public static final int FORGIVE_TIME_DURATION_TICKS = GameConstants.getInTicks(0, 45);
    /** 成功购买时开始计时的图标冷却。 */
    public static final int FORGIVE_TIME_COOLDOWN_TICKS = GameConstants.getInTicks(3, 50);
    /** 启动及每次成功挡伤后应有的护盾层数。 */
    public static final int ARMOUR = 1;
    /** 夜视 I 的原版效果放大值。 */
    public static final int NIGHT_VISION_AMPLIFIER = 0;
    /** 首次获得该职业时背包能力的等待时间。 */
    public static final int INITIAL_COOLDOWN = GameConstants.getInTicks(0, 30);
    /** 施加成功当刻开始计算的技能冷却。 */
    public static final int SUCCESS_COOLDOWN = GameConstants.getInTicks(1, 0);
    /** 选中死亡、狭缝或离线参赛者后的冷却。 */
    public static final int FAILURE_COOLDOWN = GameConstants.getInTicks(0, 30);
    /** 指定玩家的一次性免死窗口。 */
    public static final int MARK_DURATION = GameConstants.getInTicks(0, 15);
    /** 转职初始化完毕后覆盖的普通金币余额。 */
    public static final int CONVERTED_PLAYER_COINS = 200;
    /** 每一名实际转职者给 Frisk 恢复的真实心情值。 */
    public static final float MOOD_REWARD = 0.5F;
    /** 球棒和图标的单格堆叠上限。 */
    public static final int MAX_STACK = 1;
    /** 球棒每秒攻击次数，与 Wathe 普通球棒一致。 */
    public static final double BAT_ATTACK_SPEED = 1.0;
    /** 原版玩家基础攻击速度，用于换算主手加成。 */
    public static final double BASE_ATTACK_SPEED = 4.0;
    /** 受击图标短暂显示时间，独立于护盾层数。 */
    public static final int HIT_TICKS = 5;
    /** 宽恕曲的渐变时间。 */
    public static final int MUSIC_FADE_TICKS = 20;
    /** 优先于普通穿盾规则，只匹配本职业疯魔。 */
    public static final int SHIELD_PRIORITY = 3000;
    /** 主动本能隐藏先于敌方主动描边。 */
    public static final int INSTINCT_PRIORITY = 12000;
    /** 疯魔样式优先于默认图标。 */
    public static final int HUD_PRIORITY = 100;
    /** 坠车返回时检查攻击者附近的最大水平格数。 */
    public static final int SAFE_RADIUS = 3;
    /** 安全落点允许向上下搜索的格数。 */
    public static final int SAFE_HEIGHT = 2;
    /** 参赛名单中单个玩家名的网络长度上限。 */
    public static final int MAX_NAME_LENGTH = 64;
    /** 名单解码前限制分配数量。 */
    public static final int MAX_ROSTER_SIZE = 4096;
    /** 头像行与选择提示之间的纵向像素间距。 */
    public static final int LABEL_GAP = 20;
    /** 背包选择头像边长，单位为像素。 */
    public static final int HEAD_SIZE = 16;
    /** Wathe 按钮边框在头像每侧预留的像素。 */
    public static final int FRAME_PADDING = 7;
    /** 选中目标的职业色描边像素宽度。 */
    public static final int BORDER = 1;
    /** HUD 向上取整及服务端定期校准所用的一秒刻数。 */
    public static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);
}
