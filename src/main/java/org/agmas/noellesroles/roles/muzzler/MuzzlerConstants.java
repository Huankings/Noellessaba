package org.agmas.noellesroles.roles.muzzler;

import dev.doctor4t.wathe.game.GameConstants;

/**
 * 静语者全部玩法数值。
 *
 * <p>在 NoellesRoles 中维护玩法数值，供职业逻辑和 StarryExpress 指南书共用。</p>
 */
public final class MuzzlerConstants {
    private MuzzlerConstants() {
    }

    /** 静语者的职业色，HUD、提示和被动透视共用。 */
    public static final int ROLE_COLOR = 0x370387;
    /** 胶带在静语者商店中的金币价格。 */
    public static final int TAPE_PRICE = 65;
    /** 对局内以非存活身份使用胶带所需的管理员权限等级。 */
    public static final int TAPE_DEBUG_PERMISSION_LEVEL = 2;
    /** 无声左轮比 Wathe 左轮商品多收的金币。 */
    public static final int SILENCED_REVOLVER_SURCHARGE = 15;
    /** 首次按能力键时，准心射线可触及玩家碰撞箱的最大格数。 */
    public static final double MARK_RANGE = 2.0D;
    /** 开局到第一次可以标记的冷却。 */
    public static final int INITIAL_COOLDOWN = GameConstants.getInTicks(0, 30);
    /** 首次标记到必须释放静语之间的时间。 */
    public static final int MARK_WINDOW = GameConstants.getInTicks(0, 15);
    /** 成功释放后受术者的静语时长。 */
    public static final int SILENCE_DURATION = GameConstants.getInTicks(0, 45);
    /** 成功释放后施法者的能力冷却。 */
    public static final int RELEASE_COOLDOWN = GameConstants.getInTicks(1, 0);
    /** 标记过期或目标提前失效时的能力冷却。 */
    public static final int EXPIRED_MARK_COOLDOWN = GameConstants.getInTicks(0, 20);
    /** 乘在原有自然掉 SAN 速率上的倍率。 */
    public static final float SILENCE_MOOD_DRAIN_MULTIPLIER = 2.0F;
    /** HUD 读秒和剩余时间校准使用的每秒 tick 数。 */
    public static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);
    /** 被动透视排在 Wathe 默认主动本能之后。 */
    public static final int PASSIVE_HIGHLIGHT_PRIORITY = -1;

    /** 一次成功贴带后的使用冷却，以秒为单位。 */
    public static final int TAPE_COOLDOWN_SECONDS = 5;
    /** 胶带物品冷却的服务端 tick 数。 */
    public static final int TAPE_COOLDOWN_TICKS = GameConstants.getInTicks(0, TAPE_COOLDOWN_SECONDS);

    /** 被胶带封嘴后，在室外连续停留多久会窒息。 */
    public static final int SUFFOCATION_SECONDS = 1;
    /** 被封嘴者的室外窒息判定 tick 数。 */
    public static final int SUFFOCATION_TICKS = GameConstants.getInTicks(0, SUFFOCATION_SECONDS);

    /** 完全撕下胶带所需的互动次数。 */
    public static final int TAPE_TEAR_CHECK_COUNT = 5;
    /** 撕带判定从目标当前 SAN 扣除的数值。 */
    public static final float TAPE_TEAR_MOOD_CHANGE = 1.0F;
    /** 撕带判定扣至零心情后是否尝试击杀目标。 */
    public static final boolean KILL_IF_CHECKED_AT_ZERO = true;

    /** 沿用原先实际生效的 30 秒封嘴准心提示延迟。 */
    public static final int DISPLAY_SILENCED_TIP_DELAY_SECONDS = 30;
    /** 封嘴准心提示延迟的 tick 数。 */
    public static final int DISPLAY_SILENCED_TIP_DELAY_TICKS = GameConstants.getInTicks(0, DISPLAY_SILENCED_TIP_DELAY_SECONDS);

    /**
     * 按 NoellesRoles 中中英文静语者描述的占位顺序提供数值。
     * 通过方法在运行时读取，避免 StarryExpress 编译时内联职业数值。
     */
    public static Object[] guidebookDescriptionArguments() {
        return new Object[]{
                SILENCED_REVOLVER_SURCHARGE,
                MARK_RANGE,
                MARK_WINDOW / TICKS_PER_SECOND,
                SILENCE_DURATION / TICKS_PER_SECOND,
                SILENCE_MOOD_DRAIN_MULTIPLIER,
                INITIAL_COOLDOWN / TICKS_PER_SECOND,
                RELEASE_COOLDOWN / TICKS_PER_SECOND,
                EXPIRED_MARK_COOLDOWN / TICKS_PER_SECOND
        };
    }

    /** 供仍使用旧版指南书的 StarryExpress 读取。 */
    public static int guidebookSuffocationSeconds() {
        return SUFFOCATION_SECONDS;
    }

    /** 供仍使用旧版指南书的 StarryExpress 读取。 */
    public static int guidebookTapeTearCheckCount() {
        return TAPE_TEAR_CHECK_COUNT;
    }
}
