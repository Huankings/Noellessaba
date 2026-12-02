package org.agmas.noellesroles.roles.necromancer;

import dev.doctor4t.wathe.game.GameConstants;

/**
 * 死灵法师全部玩法数值。
 *
 * <p>这些值来自 StupidExpress 的实际代码实现。旧 config 中“死灵法师是否有商店”
 * 搬运后固定为常量，符合 NoellesRoles 当前新增职业的配置风格。</p>
 */
public final class NecromancerConstants {
    private NecromancerConstants() {
    }

    public static final int ROLE_COLOR = 0x9457ff;
    public static final int REVIVE_COOLDOWN_TICKS = GameConstants.getInTicks(2, 30);
    /** 指南书秒数从服务端实际使用的冷却 tick 换算，修改冷却时只需调整上面的常量。 */
    public static final int REVIVE_COOLDOWN_SECONDS = REVIVE_COOLDOWN_TICKS / GameConstants.getInTicks(0, 1);
    public static final int REVIVED_BALANCE = 200;
    public static final boolean HAS_KILLER_SHOP = true;

    /** 给 StarryExpress 绿皮书读取用，避免说明文字和 NoellesRoles 当前常量漂移。 */
    public static int guidebookReviveCooldownSeconds() {
        return REVIVE_COOLDOWN_SECONDS;
    }

    /** 保留旧版指南书 %13$s 的整数分钟参数，供沿用旧占位符的资源包使用。 */
    public static int guidebookReviveCooldownMinutes() {
        return REVIVE_COOLDOWN_SECONDS / 60;
    }
}
