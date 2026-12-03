package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.game.GameConstants;

/** 教授的所有玩法数值和可调开关。 */
public final class ProfessorConstants {
    private ProfessorConstants() {}

    /** 教授职业色，用于职业注册、提示和吐真公告。 */
    public static final int ROLE_COLOR = 0x5064D2;
    /** 手持试剂时，以玩家准心为起点的最大投喂距离（格）。 */
    public static final double FEED_RANGE = 2.0;
    /** 开启后，五种新增试剂会对其他存活玩家隐藏手持显示。 */
    public static final boolean HIDE_HELD_REAGENTS = true;
    /** 教授默认随机生成上限。 */
    public static final int ROLE_MAX = 1;
    /** 教授每次正常完成任务获得的金币。 */
    public static final int TASK_INCOME = 50;
    /** 穿门试剂持续秒数。 */
    public static final int DOOR_SECONDS = 30;
    /** 强化试剂持续秒数。 */
    public static final int POWER_SECONDS = 25;
    /** 隐身试剂持续秒数，可独立于透视试剂调整。 */
    public static final int INVISIBILITY_SECONDS = 20;
    /** 透视试剂持续秒数，可独立于隐身试剂调整。 */
    public static final int INSTINCT_SECONDS = 20;
    /** 穿门受试者的教授描边颜色。 */
    public static final int DOOR_COLOR = 0x6E46C8;
    /** 强化受试者的教授描边颜色。 */
    public static final int POWER_COLOR = 0xD7D23C;
    /** 隐身受试者的教授描边颜色。 */
    public static final int INVISIBILITY_COLOR = 0xAA2DC3;
    /** 透视试剂的受试者标记和饮用者全员描边颜色。 */
    public static final int INSTINCT_COLOR = 0xC828AA;
    /** 防御护盾的描边颜色，与酒保的 Color.BLUE 一致。 */
    public static final int DEFENSE_COLOR = 0x0000FF;
    /** 强化期间连续移动的体力消耗倍率。 */
    public static final float POWER_STAMINA_MULTIPLIER = 0.5F;
    /** 穿门试剂金币价格。 */
    public static final int DOOR_PRICE = 50;
    /** 强化试剂金币价格。 */
    public static final int POWER_PRICE = 75;
    /** 隐身试剂金币价格。 */
    public static final int INVISIBILITY_PRICE = 100;
    /** 透视试剂金币价格。 */
    public static final int INSTINCT_PRICE = 125;
    /** 吐真试剂金币价格。 */
    public static final int TRUTH_PRICE = 150;
    /** 防御试剂在教授商店中的金币价格。 */
    public static final int DEFENSE_PRICE = 175;
    /** 远程投喂刷新图标金币价格。 */
    public static final int REFRESH_PRICE = 50;
    /** 远程投喂成功后的秒数。 */
    public static final int REMOTE_SUCCESS_SECONDS = 90;
    /** 有效远程请求因无药、目标死亡或静语失败后的秒数。 */
    public static final int REMOTE_FAILURE_SECONDS = 45;
    /** 远程成功冷却 tick 数。 */
    public static final int REMOTE_SUCCESS_TICKS = GameConstants.getInTicks(0, REMOTE_SUCCESS_SECONDS);
    /** 远程失败冷却 tick 数。 */
    public static final int REMOTE_FAILURE_TICKS = GameConstants.getInTicks(0, REMOTE_FAILURE_SECONDS);
    /** 隐身屏蔽优先于一般职业描边，仍低于狭缝、尸体伪装和强制隔离。 */
    public static final int INSTINCT_HIDE_PRIORITY = 19_000;
    /** 药剂描边优先于普通职业标记，仍让位于特殊隔离和身份覆盖。 */
    public static final int INSTINCT_COLOR_PRIORITY = 1_100;
    /** 关门内效果到期时在门面两侧搜索落点的距离。 */
    public static final double DOOR_EXIT_SEARCH_RANGE = 1.5;
    /** 门体到期移位时的方块外框余量。 */
    public static final double DOOR_EXIT_MARGIN = 0.001;
    /** 每次投喂或刷新所消耗的试剂份数。 */
    public static final int SERVINGS = 1;

    /** 防御托盘粒子与现有酒保 provider 使用相同优先级。 */
    public static final int TRAY_PARTICLE_PRIORITY = 100;
    /** 防御托盘粒子随机数上限，包含该值。 */
    public static final int TRAY_PARTICLE_ROLL_MAX = 20;
    /** 随机数达到此值时才生成粒子。 */
    public static final int TRAY_PARTICLE_ROLL_THRESHOLD = 17;
    /** 生成粒子时的方块中心偏移。 */
    public static final double TRAY_PARTICLE_CENTER = 0.5;
    /** 防御托盘粒子的上升速度。 */
    public static final double TRAY_PARTICLE_SPEED = 0.15;

    /** 投喂时播放的原版饮用声响度。 */
    public static final float DRINK_VOLUME = 1.0F;
    /** 投喂时播放的原版饮用声音调。 */
    public static final float DRINK_PITCH = 1.0F;

    /** 独立于指南书通用参数表，直接取职业玩法常量。 */
    public static Object[] guidebookDescriptionArguments() {
        return new Object[]{DOOR_SECONDS, POWER_SECONDS, INVISIBILITY_SECONDS, INSTINCT_SECONDS,
                FEED_RANGE, REMOTE_SUCCESS_SECONDS, REMOTE_FAILURE_SECONDS};
    }
}
