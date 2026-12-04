package org.agmas.noellesroles.roles.pikachu;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.registry.NoellesEventIds;

import java.util.Locale;

/** 声明顺序同时用于背包按钮从左到右的排列和技能选择包编号。 */
public enum PikachuSkill {
    ATTACK(NoellesEventIds.PIKACHU_ATTACK, PikachuConstants.ATTACK_COST, PikachuConstants.ATTACK_COOLDOWN),
    STUN(NoellesEventIds.PIKACHU_STUN, PikachuConstants.STUN_COST, PikachuConstants.STUN_COOLDOWN),
    SEEK(NoellesEventIds.PIKACHU_SEEK, PikachuConstants.SEEK_COST, PikachuConstants.SEEK_COOLDOWN),
    CHARGE(NoellesEventIds.PIKACHU_CHARGE, PikachuConstants.CHARGE_COST, PikachuConstants.CHARGE_COOLDOWN);

    private final Identifier replayId;
    private final int cost;
    private final int cooldown;

    PikachuSkill(Identifier replayId, int cost, int cooldown) {
        this.replayId = replayId;
        this.cost = cost;
        this.cooldown = cooldown;
    }

    Identifier replayId() { return replayId; }
    public int cost() { return cost; }
    public int cooldown() { return cooldown; }

    public Text text() {
        return Text.translatable("skill.noellesroles.pikachu." + name().toLowerCase(Locale.ROOT));
    }
}
