package org.agmas.noellesroles.roles.detective;

import dev.doctor4t.wathe.game.GameConstants;

/**
 * 侦探职业常量。
 *
 * <p>服务端、HUD 与指南书共用这些配置。</p>
 */
public final class DetectiveConstants {
    /** 职业名、公告与勘察反馈的侦探职业色。 */
    public static final int ROLE_COLOR = 0xFFFFCC;
    /** 一次成功查验玩家收取的金币。 */
    public static final int ABILITY_PRICE = 50;
    /** 成功查验后通用技能的冷却秒数。 */
    public static final int ABILITY_COOLDOWN_SECONDS = 45;
    /** 服务器技能组件使用的查验冷却 tick 数。 */
    public static final int ABILITY_COOLDOWN_TICKS = GameConstants.getInTicks(0, ABILITY_COOLDOWN_SECONDS);
    /** 准心查验活人的最大射线距离。 */
    public static final float TARGET_RANGE = 2.0f;
    /** 右键勘察尸体的最大射线距离。 */
    public static final float BODY_RANGE = 2.0f;
    /** 成功勘察尸体后的独立冷却秒数。 */
    public static final int BODY_COOLDOWN_SECONDS = 30;
    /** 尸体勘察组件使用的独立冷却 tick 数。 */
    public static final int BODY_COOLDOWN_TICKS = GameConstants.getInTicks(0, BODY_COOLDOWN_SECONDS);
    /** 凶手距离在此范围内时提示「就在你的身边」。 */
    public static final double NEARBY_RADIUS = 3.0;
    /** 凶手距离在此范围内时提示「就在周围」。 */
    public static final double SURROUNDING_RADIUS = 7.0;
    /** 凶手距离超过此范围后提示「已经远去」。 */
    public static final double DISTANT_RADIUS = 20.0;
    /** 清白目标被描边的秒数。 */
    public static final int CLEAR_SECONDS = 10;
    /** 染血目标和关联尸体一同被描边的秒数。 */
    public static final int BLOODY_SECONDS = 30;
    /** 清白目标描边时长的 tick 数。 */
    public static final int CLEAR_TICKS = GameConstants.getInTicks(0, CLEAR_SECONDS);
    /** 染血目标与关联尸体描边时长的 tick 数。 */
    public static final int BLOODY_TICKS = GameConstants.getInTicks(0, BLOODY_SECONDS);
    /** 将 HUD 冷却 tick 向上换算为秒时采用的游戏 tick 频率。 */
    private static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);
    /** 准心附加行沿用 Wathe 的正常文字比例。 */
    public static final float TARGET_HINT_SCALE = 1.0f;
    /** 查验反馈仅向本人播放，采用正常音量。 */
    public static final float FEEDBACK_VOLUME = 1.0f;
    /** 查验反馈采用原音高。 */
    public static final float FEEDBACK_PITCH = 1.0f;
    /** 比进入时间狭缝的同阶段处理先运行，读取死亡当下的确认状态。 */
    public static final int DEATH_PRIORITY_OFFSET = 1;

    private DetectiveConstants() {
    }

    public static int cooldownSeconds(int ticks) {
        return Math.ceilDiv(ticks, TICKS_PER_SECOND);
    }

    /** 指南书的玩法参数直接取自本类，保持与技能和 HUD 一致。 */
    public static Object[] guidebookDescriptionArguments() {
        return new Object[] { BODY_RANGE, BODY_COOLDOWN_SECONDS, TARGET_RANGE, ABILITY_PRICE,
                ABILITY_COOLDOWN_SECONDS, CLEAR_SECONDS, BLOODY_SECONDS,
                NEARBY_RADIUS, SURROUNDING_RADIUS, DISTANT_RADIUS };
    }
}
