package org.agmas.noellesroles.roles.wizard;

import net.minecraft.text.Text;

/** 物品数据、切换包和技能共用固定模式顺序。背包按钮可以单独决定排列顺序。 */
public enum WizardMode {
    ATTACK("attack", WizardConstants.ATTACK_COST, WizardConstants.ATTACK_CD, WizardConstants.MOMENT_ATTACK_CD, 0),
    HEAL("heal", WizardConstants.HEAL_COST, WizardConstants.HEAL_CD, WizardConstants.MOMENT_HEAL_CD, 0),
    FLOAT("float", WizardConstants.FLOAT_COST, WizardConstants.FLOAT_CD, WizardConstants.MOMENT_FLOAT_CD, WizardConstants.FLOAT_CHARGE),
    DISARM("disarm", WizardConstants.DISARM_COST, WizardConstants.DISARM_CD, WizardConstants.MOMENT_DISARM_CD, 0),
    EXORCISE("exorcise", WizardConstants.EXORCISE_COST, WizardConstants.EXORCISE_CD, WizardConstants.MOMENT_EXORCISE_CD, WizardConstants.EXORCISE_CHARGE);

    private final String id;
    private final int cost;
    private final int cooldown;
    private final int momentCooldown;
    private final int charge;

    WizardMode(String id, int cost, int cooldown, int momentCooldown, int charge) {
        this.id = id;
        this.cost = cost;
        this.cooldown = cooldown;
        this.momentCooldown = momentCooldown;
        this.charge = charge;
    }

    public String id() { return id; }

    public Text text() { return Text.translatable("item.noellesroles.wand.mode." + id); }

    public int cost(boolean moment) { return moment ? WizardConstants.MOMENT_MANA_COST : cost; }

    public int cooldown(boolean moment) { return moment ? momentCooldown : cooldown; }

    public int charge() { return charge; }

    public WizardMode next() { return values()[(ordinal() + 1) % values().length]; }

    public static WizardMode get(int index) {
        return index >= 0 && index < values().length ? values()[index] : null;
    }
}
