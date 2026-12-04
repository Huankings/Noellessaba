package org.agmas.noellesroles.roles.prophet;

import dev.doctor4t.wathe.game.GameConstants;

/**
 * 先知相关常量。
 *
 * <p>把数值集中在这里，后续你想平衡价格、冷却、距离时，
 * 只需要改这一处即可。</p>
 */
public final class ProphetConstants {

    /**
     * 水晶球商店售价。
     */
    public static final int CRYSTAL_BALL_PRICE = 25;

    /** 查询存活平民人数的商店金币售价。 */
    public static final int SEARCH_CIVILIANS_PRICE = 50;
    /** 查询存活义警人数的商店金币售价。 */
    public static final int SEARCH_VIGILANTES_PRICE = 25;
    /** 查询存活杀手人数的商店金币售价。 */
    public static final int SEARCH_KILLERS_PRICE = 100;
    /** 查询存活中立人数的商店金币售价。 */
    public static final int SEARCH_NEUTRALS_PRICE = 75;
    /** 一次购买所开启的实时人数显示秒数。 */
    public static final int SEARCH_SECONDS = 5;
    /** 人数显示在服务端和客户端共用的剩余 tick 数。 */
    public static final int SEARCH_TICKS = GameConstants.getInTicks(0, SEARCH_SECONDS);
    /** HUD 和指南书把游戏时长换算为秒时使用的 tick 频率。 */
    private static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);

    /**
     * 先知发动揭露能力时需要消耗的金币。
     */
    public static final int REVEAL_COST = 75;

    /**
     * 先知揭露能力冷却时间：120 秒。
     */
    public static final int REVEAL_COOLDOWN_TICKS = GameConstants.getInTicks(2, 0);

    /**
     * 水晶球蓄力完成所需时长：0.1 秒。
     */
    public static final int CRYSTAL_BALL_CHARGE_TICKS = 2;

    /**
     * 水晶球对准玩家的检测距离。
     * 按照 wathe 原版 Knife 的 3 格距离实现。
     */
    public static final float CRYSTAL_BALL_RANGE = 3.0F;

    private ProphetConstants() {
    }

    public static int cooldownSeconds(int ticks) {
        return Math.ceilDiv(ticks, TICKS_PER_SECOND);
    }

    /** 指南书读取职业常量，和游戏内价格及持续时间保持一致。 */
    public static Object[] guidebookDescriptionArguments() {
        return new Object[] { CRYSTAL_BALL_PRICE, REVEAL_COST,
                cooldownSeconds(REVEAL_COOLDOWN_TICKS),
                SEARCH_CIVILIANS_PRICE, SEARCH_VIGILANTES_PRICE, SEARCH_KILLERS_PRICE,
                SEARCH_NEUTRALS_PRICE, SEARCH_SECONDS };
    }
}
