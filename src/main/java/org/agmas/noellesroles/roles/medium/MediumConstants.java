package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.game.GameConstants;

public final class MediumConstants {
    private MediumConstants() {}
    /** 灵媒职业色和提示文字颜色。 */
    public static final int ROLE_COLOR = 0xA52DD2;
    /** 每局随机分配的灵媒上限。 */
    public static final int MAX_RANDOM_COUNT = 1;
    /** 每秒游戏刻，用于显示倒计时。 */
    public static final int TICKS_PER_SECOND = GameConstants.getInTicks(0, 1);
    /** 开局后可发动前的等待时间。 */
    public static final int START_TICKS = GameConstants.getInTicks(0, 30);
    /** 发送申请后允许死者回应的时间。 */
    public static final int INVITE_TICKS = GameConstants.getInTicks(0, 8);
    /** 同意申请至接管身体的过渡时间。 */
    public static final int TRANSITION_TICKS = GameConstants.getInTicks(0, 7);
    /** 对仍然存活的玩家发动失败的冷却。 */
    public static final int ALIVE_TARGET_TICKS = GameConstants.getInTicks(0, 45);
    /** 申请被忽略或在等待期间失效的冷却。 */
    public static final int IGNORED_TICKS = GameConstants.getInTicks(0, 20);
    /** 过渡时灵魂掉线的冷却。 */
    public static final int TRANSITION_DISCONNECT_TICKS = GameConstants.getInTicks(0, 45);
    /** 已经接管身体的灵魂掉线的冷却。 */
    public static final int POSSESSION_DISCONNECT_TICKS = GameConstants.getInTicks(0, 40);
    /** 灵魂承受致死伤害的冷却。 */
    public static final int SOUL_DEATH_TICKS = GameConstants.getInTicks(0, 60);
    /** 灵媒同局重连后重新计算的冷却。 */
    public static final int MEDIUM_REJOIN_TICKS = GameConstants.getInTicks(1, 15);
    /** 灵媒主动解除接管的冷却。 */
    public static final int RELEASE_TICKS = GameConstants.getInTicks(0, 55);
    /** 镜像心情连续变化的合包间隔，任务变化仍立即同步。 */
    public static final int MOOD_SYNC_INTERVAL = GameConstants.PLAYER_STATE_SYNC_INTERVAL_TICKS;
    /** 轮询语音连接是否就绪的间隔，避免刚上线时拿不到语音连接。 */
    public static final int VOICE_RETRY_INTERVAL = TICKS_PER_SECOND;
    /** 服务端接管状态先于普通职业死亡联动处理的优先级偏移。 */
    public static final int HOOK_PRIORITY_OFFSET = 100;
    /** 较长邀请文本最大宽度相对屏幕边缘预留的像素。 */
    public static final int HUD_EDGE_PADDING = 8;
    /** 邀请文本中心与屏幕底边的距离，位于 actionbar 之下。 */
    public static final int INVITE_HUD_BOTTOM = 54;
    /** 背包选人标题绘制基线到头像按钮行之间的垂直距离，需给头像边框留出间隙。 */
    public static final int INVENTORY_LABEL_GAP = 20;
    /** 使用职业肤色覆盖和输入过滤的优先级。 */
    public static final int CLIENT_RULE_PRIORITY = 500;
    /** 是否向非存活观察者统一显示灵媒的职业名、职业色和身体词条资料。 */
    public static final boolean OVERRIDE_OBSERVER_ROLE_DISPLAY = true;
    /** 是否保存接受召唤前的真实职业色，作为该灵魂原尸体的独立透视显示色。 */
    public static final boolean PRESERVE_SOUL_BODY_ROLE_COLOR = true;
    /** 观察者身份与尸体颜色在公开显示接口内部的覆盖优先级。 */
    public static final int OBSERVER_DISPLAY_PRIORITY = CLIENT_RULE_PRIORITY;
    /** 被附身提示在准心动态附加行中的排列优先级。 */
    public static final int OBSERVER_STATUS_PRIORITY = CLIENT_RULE_PRIORITY;
    /** 被附身提示相对于 Wathe 准心名字文字的缩放。 */
    public static final float OBSERVER_STATUS_SCALE = 1.0F;
    /** 尸体尚未保存召唤前职业色时使用的标记。 */
    public static final int UNSET_BODY_ROLE_COLOR = -1;
    /** 交接包先于目标实体进入追踪时，最多等待一个游戏秒。 */
    public static final int POSE_PACKET_WAIT_TICKS = TICKS_PER_SECOND;
    /** 姿态同步标记位，表示身体处于潜行状态。 */
    public static final int POSE_SNEAKING_FLAG = 1;
    /** 姿态同步标记位，表示身体处于冲刺状态。 */
    public static final int POSE_SPRINTING_FLAG = 2;
    /** 姿态同步标记位，表示身体处于游泳状态。 */
    public static final int POSE_SWIMMING_FLAG = 4;
    /** 姿态同步标记位，表示身体当前着地。 */
    public static final int POSE_ON_GROUND_FLAG = 8;
    /** 快照、回放和选择名单对单个玩家名称的长度上限。 */
    public static final int MAX_NAME_LENGTH = 64;
    /** 每个数据包能承载的参赛玩家上限。 */
    public static final int MAX_ROSTER_SIZE = 4096;
}
