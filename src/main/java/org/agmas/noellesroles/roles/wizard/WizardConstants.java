package org.agmas.noellesroles.roles.wizard;

import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 魔法少女的玩法数值和资源常量。时长统一使用游戏 tick。 */
public final class WizardConstants {
    /** 魔法少女的职业色，也是技能提示和物品动态说明的文字颜色。 */
    public static final int ROLE_COLOR = 0xE6AFDC;
    /** Harpy 随机发放的同局人数上限。 */
    public static final int RANDOM_LIMIT = 1;
    /** 魔法值在 Wathe 多货币账户中的稳定 ID。 */
    public static final Identifier MANA = NoellesRolesCore.id("mana");
    /** 默认字体中的魔法值图标。 */
    public static final String MANA_ICON = "\uE785";
    /** 普通状态下每次被动收入的间隔。 */
    public static final int MANA_PERIOD = GameConstants.getInTicks(0, 15);
    /** 每次被动补充的魔法值。 */
    public static final int PASSIVE_MANA = 10;
    /** 每个实际完成的任务奖励的魔法值。 */
    public static final int TASK_MANA = 25;
    /** 开局账户余额。 */
    public static final int STARTING_MANA = 0;
    /** 绝境逢生时任意模式的费用。 */
    public static final int MOMENT_MANA_COST = 0;
    /** 普通魔法攻击消耗的魔法值。 */
    static final int ATTACK_COST = 15;
    /** 普通魔法治疗消耗的魔法值。 */
    static final int HEAL_COST = 30;
    /** 普通魔法悬浮消耗的魔法值。 */
    static final int FLOAT_COST = 40;
    /** 普通魔法缴械消耗的魔法值。 */
    static final int DISARM_COST = 45;
    /** 普通魔法驱魔消耗的魔法值。 */
    static final int EXORCISE_COST = 60;
    /** 普通魔法攻击冷却。 */
    static final int ATTACK_CD = GameConstants.getInTicks(0, 6);
    /** 普通魔法治疗冷却。 */
    static final int HEAL_CD = GameConstants.getInTicks(0, 35);
    /** 普通魔法悬浮成功冷却。 */
    static final int FLOAT_CD = GameConstants.getInTicks(0, 35);
    /** 普通魔法缴械冷却。 */
    static final int DISARM_CD = GameConstants.getInTicks(0, 50);
    /** 普通魔法驱魔冷却。 */
    static final int EXORCISE_CD = GameConstants.getInTicks(1, 0);
    /** 绝境魔法攻击冷却。 */
    static final int MOMENT_ATTACK_CD = GameConstants.getInTicks(0, 1);
    /** 绝境魔法治疗冷却。 */
    static final int MOMENT_HEAL_CD = GameConstants.getInTicks(0, 5);
    /** 绝境魔法悬浮成功冷却。 */
    static final int MOMENT_FLOAT_CD = GameConstants.getInTicks(0, 5);
    /** 绝境魔法缴械冷却。 */
    static final int MOMENT_DISARM_CD = GameConstants.getInTicks(0, 10);
    /** 绝境魔法驱魔冷却。 */
    static final int MOMENT_EXORCISE_CD = GameConstants.getInTicks(0, 20);
    /** 普通悬浮落空后的冷却，绝境期间落空为零。 */
    static final int FLOAT_MISS_CD = GameConstants.getInTicks(0, 5);
    /** 魔法攻击最大射程，单位为格。 */
    public static final double ATTACK_RANGE = 30.0;
    /** 攻击射线每 tick 推进的格数。 */
    public static final double ATTACK_SPEED = 5.0;
    /** 魔法攻击的粒子颜色。 */
    public static final int ATTACK_COLOR = 0xD26EDC;
    /** 魔法治疗的半径。 */
    public static final double HEAL_RADIUS = 10.0;
    /** 治疗给真实心情目标的 SAN 回复量。 */
    static final float HEAL_MOOD = 0.15F;
    /** 治疗粒子的展示时长。 */
    public static final int HEAL_PARTICLE_TICKS = GameConstants.getInTicks(0, 5);
    /** 魔法治疗的粒子颜色。 */
    public static final int HEAL_COLOR = 0xD2A5DC;
    /** 魔法悬浮初次锁定的最远距离。 */
    public static final double FLOAT_RANGE = 15.0;
    /** 魔法悬浮开始前的蓄力时长(tick) */
    public static final int FLOAT_CHARGE = 5;
    /** 魔法悬浮成功后的最长持续时长。 */
    public static final int FLOAT_DURATION = GameConstants.getInTicks(0, 6);
    /** 牵引绳的颜色，只绘制到施法者客户端。 */
    public static final int FLOAT_COLOR = 0xFFFFFF;
    /** 牵引加速度与目标偏差的比例。 */
    static final double FLOAT_PULL = 0.24;
    /** 限制横向和纵向牵引速度，减小急甩或撞墙的风险。 */
    static final double FLOAT_MAX_SPEED = 0.82;
    /** 牵引时保留的原速度比例。 */
    static final double FLOAT_INERTIA = 0.46;
    /** 目标与视线锚点允许的最大误差，在墙边卡住时也复用该约束。 */
    static final double FLOAT_BREAK_GAP = 4.5;
    /** 撞墙稍有迟滞，连着这么多 tick 不见好转才中断。 */
    static final int FLOAT_STUCK_TICKS = 5;
    /** 碰撞时超过此残差才开始累计卡墙时长。 */
    static final double FLOAT_COLLISION_GAP = 1.0;
    /** 缴械扇形采样以中线为中心，两边各绘制两道粒子。 */
    public static final int DISARM_PARTICLE_SIDE_RAYS = 2;
    /** 缴械扇形的完整开角，左右各为一半。 */
    public static final double DISARM_ANGLE = 5.0;
    /** 魔法缴械的最大半径。 */
    public static final double DISARM_RANGE = 5.0;
    /** 魔法缴械粒子颜色。 */
    public static final int DISARM_COLOR = 0xE65AB4;
    /** 驱魔球完全展开后的半径。 */
    public static final double EXORCISE_RADIUS = 5.0;
    /** 驱魔蓄力时长，1.5 秒。 */
    public static final int EXORCISE_CHARGE = 30;
    /** 驱魔球从中心扩展到最大半径的时长，1.5 秒。 */
    public static final int EXORCISE_EXPAND = 30;
    /** 驱魔持续时间包含展开阶段。 */
    public static final int EXORCISE_DURATION = GameConstants.getInTicks(0, 15);
    /** 驱魔球粒子颜色。 */
    public static final int EXORCISE_COLOR = 0xAA5AE6;
    /** 驱魔失明离场后的短过渡，继续受实际失明实例时长约束。 */
    static final int BLIND_TAIL = GameConstants.getInTicks(0, 3);
    /** 驱魔夜视离场后的自然倒计时，留出原版淡出阶段。 */
    static final int VISION_TAIL = GameConstants.getInTicks(0, 12);
    /** 刷新短药水的间隔，避免每 tick 广播药水包。 */
    static final int EFFECT_REFRESH = 10;
    /** 蓄力与持续使用共用的最长按住时间，覆盖这两种技能。 */
    public static final int MAX_USE_TIME = GameConstants.getInTicks(0, 8);
    /** 假死后开始播放绝境音乐前的等待时间。 */
    static final int MUSIC_DELAY = GameConstants.getInTicks(0, 2);
    /** 音乐开始到实际复活的等待时间。 */
    static final int REVIVE_AFTER_MUSIC = GameConstants.getInTicks(0, 10);
    /** 复活后的无敌时长，坠落列车除外。 */
    static final int INVULNERABLE_TIME = GameConstants.getInTicks(0, 10);
    /** 至少有这么多存活的非无辜玩家才可以触发假死。 */
    static final int MIN_OPPONENTS = 3;
    /** 绝境复活后的移动速度倍率。 */
    static final float MOMENT_SPEED = 3.0F;
    /** 主动本能标亮所有真实存活玩家时的颜色。 */
    public static final int INSTINCT_COLOR = 0xFF0000;
    /** 尸体封锁、局内输入与本能规则优先级。 */
    public static final int RULE_PRIORITY = 1_200;
    /** 禁止拾回自己被缴械的物品优先于其它职业拾取特权。 */
    static final int PICKUP_PRIORITY = 500;
    /** 可接收同一批公开法术粒子的最大观测半径。 */
    static final double VFX_VIEW_DISTANCE = 64.0;
    /** 粒子分段长度，供客户端绘制弹道和牵引线。 */
    public static final double PARTICLE_STEP = 0.45;
    /** 驱魔球每个可见 tick 的采样点预算。 */
    public static final int SPHERE_PARTICLES = 28;
    /** 治疗粒子每个可见 tick 的采样点预算。 */
    public static final int HEAL_PARTICLES = 16;
    /** 一秒的 tick 数，用于 Tooltip 和 NBT 计时显示。 */
    public static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);

    private WizardConstants() {}
}
