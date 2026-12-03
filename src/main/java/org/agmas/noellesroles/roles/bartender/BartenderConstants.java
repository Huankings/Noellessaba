package org.agmas.noellesroles.roles.bartender;

import dev.doctor4t.wathe.game.GameConstants;

/** 酒保的投喂和饮用反馈数值。 */
public final class BartenderConstants {
    /** 酒保职业色，同时用于投喂双方的快捷栏消息和静语提示。 */
    public static final int ROLE_COLOR = 0xD9F1F0;
    /** 投喂的准心距离，初始与厨师一致。 */
    public static final float FEED_RANGE_BLOCKS = 3.0F;
    /** 每次投喂从酒保使用的那只手消耗的鸡尾酒份数。 */
    public static final int FEED_SERVINGS = 1;
    /** 确实替对方完成饮用任务后，额外发给酒保的金币。 */
    public static final int FEED_TASK_BONUS_COINS = 75;
    /** 玩家饮用或接受鸡尾酒投喂后，可被酒保本能高亮的时长。 */
    public static final int DRINK_GLOW_TICKS = GameConstants.getInTicks(0, 40);

    private BartenderConstants() {
    }
}
