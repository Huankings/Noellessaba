package org.agmas.noellesroles.roles.pikachu;

import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import java.math.BigDecimal;

public final class PikachuConstants {
    /** 皮卡丘职业公告、技能状态文字和背包标题的 RGB。 */
    public static final int ROLE_COLOR = 0xE6DC28;
    /** 随机义警池内允许同时生成的皮卡丘人数。 */
    public static final int RANDOM_LIMIT = 1;
    /** Wathe 商店组件内伏特账户的稳定标识。 */
    public static final Identifier VOLT = NoellesRolesCore.id("volt");
    /** 默认字体中对应伏特图标的字形。 */
    public static final String VOLT_ICON = "\uE786";

    /** 每项技能从分配职业到首次可用的冷却。 */
    public static final int STARTING_COOLDOWN = GameConstants.getInTicks(0, 30);
    /** 被动收入每次到账之间需要累计的对局时间。 */
    public static final int PASSIVE_INCOME_INTERVAL = GameConstants.getInTicks(0, 10);
    /** 每次被动到账的伏特数量。 */
    public static final int PASSIVE_INCOME = 5;
    /** 每实际完成一个心情任务的伏特数量。 */
    public static final int TASK_INCOME = 25;

    /** 闪电攻击每次消耗的伏特。 */
    public static final int ATTACK_COST = 5;
    /** 闪电攻击成功释放后的冷却。 */
    public static final int ATTACK_COOLDOWN = GameConstants.getInTicks(0, 8);
    /** 从玩家视线起点量起的闪电攻击射程，单位为格。 */
    public static final double ATTACK_RANGE = 30.0;
    /** 地面落雷到玩家碰撞箱的最大伤害距离，单位为格。 */
    public static final double ATTACK_SPLASH_RADIUS = 0.7;

    /** 闪电震慑每次消耗的伏特。 */
    public static final int STUN_COST = 25;
    /** 闪电震慑成功释放后的冷却。 */
    public static final int STUN_COOLDOWN = GameConstants.getInTicks(0, 30);
    /** 闪电震慑选择其他存活玩家的三维半径，单位为格。 */
    public static final double STUN_RADIUS = 5.0;
    /** 每次震慑的持续时间，也是非无辜目标的本能禁用时间。 */
    public static final int STUN_DURATION = GameConstants.getInTicks(0, 20);
    /** 震慑附加的反胃时间。 */
    public static final int NAUSEA_DURATION = GameConstants.getInTicks(0, 10);
    /** 震慑附加的缓慢时间。 */
    public static final int SLOWNESS_DURATION = GameConstants.getInTicks(0, 15);
    /** Minecraft 药水放大器从零起算，反胃 I 使用默认等级。 */
    public static final int NAUSEA_AMPLIFIER = 0;
    /** Minecraft 药水放大器从零起算，1 表示缓慢 II。 */
    public static final int SLOWNESS_AMPLIFIER = 1;
    /** 震慑添加的远离施法者的水平速度。 */
    public static final double KNOCKBACK_HORIZONTAL = 0.9;
    /** 震慑同时添加的向上速度。 */
    public static final double KNOCKBACK_VERTICAL = 0.35;

    /** 闪电寻觅每次消耗的伏特。 */
    public static final int SEEK_COST = 45;
    /** 闪电寻觅成功释放后的冷却。 */
    public static final int SEEK_COOLDOWN = GameConstants.getInTicks(1, 0);
    /** 寻觅仅选择三维距离严格大于此值的其他玩家，单位为格。 */
    public static final double SEEK_MIN_RANGE = 30.0;
    /** 寻觅对每名目标施加的发光时间。 */
    public static final int SEEK_GLOW_DURATION = GameConstants.getInTicks(0, 30);
    /** 只点燃寻觅目标本身，持续对应的 Minecraft tick 数。 */
    public static final int SEEK_FIRE_DURATION = GameConstants.getInTicks(0, 5);

    /** 闪电充能每次消耗的伏特。 */
    public static final int CHARGE_COST = 60;
    /** 闪电充能成功释放后的冷却。 */
    public static final int CHARGE_COOLDOWN = GameConstants.getInTicks(1, 30);
    /** 充能恢复供电后全体存活玩家的发光时间。 */
    public static final int CHARGE_GLOW_DURATION = GameConstants.getInTicks(0, 20);
    /** 皮卡丘发光使用原版发光的默认药水等级。 */
    public static final int GLOW_AMPLIFIER = 0;
    /** 全局充能雷声每个玩家收听的音量。 */
    public static final float CHARGE_THUNDER_VOLUME = 1.0F;
    /** 全局充能雷声的播放音调。 */
    public static final float CHARGE_THUNDER_PITCH = 1.0F;

    /** 技能 HUD 的目标可用性查询间隔，变化才同步。 */
    public static final int TARGET_PREVIEW_INTERVAL = 5;
    /** 每包雷电坐标数上限，人数更多时按此长度分包。 */
    public static final int MAX_LIGHTNING_POINTS_PER_PACKET = 64;
    /** 皮卡丘专用经济判定覆盖默认义警金币收入。 */
    public static final int ECONOMY_PRIORITY = 100;
    /** 震慑优先于普通和特殊职业本能，时间狭缝仍保留既有优先级。 */
    public static final int INSTINCT_SUPPRESSION_PRIORITY = 25000;

    /** 心情满值对应的黄颜色条。 */
    public static final int MOOD_HAPPY_COLOR = 0xE1D719;
    /** 到达 Wathe 中等心情阈值时对应的青颜色条。 */
    public static final int MOOD_MID_COLOR = 0x23D2CD;
    /** 到达 Wathe 低落心情阈值时对应的紫颜色条。 */
    public static final int MOOD_DEPRESSIVE_COLOR = 0xAF19C8;
    /** 背包提示文字与玩家按钮行之间的像素间距。 */
    public static final int INVENTORY_PROMPT_OFFSET = 18;
    /** 客户端临时落雷的起始实体编号，使用与服务端实体隔离的负值。 */
    public static final int FIRST_CLIENT_LIGHTNING_ID = Integer.MIN_VALUE / 2;

    private PikachuConstants() {}

    /** 绿皮书按占位索引读取名称、距离、时长与费用。所有数值来自实际玩法，技能名与 HUD 共用翻译。 */
    public static Object[] guidebookDescriptionArguments() {
        PikachuSkill attack = PikachuSkill.ATTACK;
        PikachuSkill stun = PikachuSkill.STUN;
        PikachuSkill seek = PikachuSkill.SEEK;
        PikachuSkill charge = PikachuSkill.CHARGE;
        return new Object[]{
                // %1$s–%3$s：任务和被动伏特收入。
                TASK_INCOME, guidebookSeconds(PASSIVE_INCOME_INTERVAL), PASSIVE_INCOME,
                // %4$s–%7$s：技能名称在多段说明中重复使用。
                attack.text(), stun.text(), seek.text(), charge.text(),
                // %8$s–%16$s：按技能顺序提供范围和效果时间。
                guidebookNumber(ATTACK_RANGE), guidebookNumber(ATTACK_SPLASH_RADIUS),
                guidebookNumber(STUN_RADIUS), guidebookSeconds(STUN_DURATION),
                guidebookSeconds(NAUSEA_DURATION), guidebookSeconds(SLOWNESS_DURATION),
                guidebookNumber(SEEK_MIN_RANGE), guidebookSeconds(SEEK_GLOW_DURATION),
                guidebookSeconds(CHARGE_GLOW_DURATION),
                // %17$s–%24$s：每项技能依次提供伏特费用和冷却秒数。
                attack.cost(), guidebookSeconds(attack.cooldown()),
                stun.cost(), guidebookSeconds(stun.cooldown()),
                seek.cost(), guidebookSeconds(seek.cooldown()),
                charge.cost(), guidebookSeconds(charge.cooldown())
        };
    }

    /** 只在显示时换算 tick，整数不显示小数点，调整为不足一秒时仍保留其小数。 */
    private static String guidebookSeconds(int ticks) {
        return guidebookNumber(ticks / (double) GameConstants.getInTicks(0, 1));
    }

    private static String guidebookNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
