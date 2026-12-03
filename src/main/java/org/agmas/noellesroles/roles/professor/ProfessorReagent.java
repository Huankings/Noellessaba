package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.game.GameConstants;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.agmas.noellesroles.ModItems;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** 商店、手持、远程按钮和回放共用的试剂表，英文键也用于存档和网络。 */
public enum ProfessorReagent {
    DOOR("doorpassing_potion", () -> ModItems.DOORPASSING_POTION, ProfessorConstants.DOOR_SECONDS, ProfessorConstants.DOOR_COLOR, ProfessorConstants.DOOR_PRICE),
    POWER("power_potion", () -> ModItems.POWER_POTION, ProfessorConstants.POWER_SECONDS, ProfessorConstants.POWER_COLOR, ProfessorConstants.POWER_PRICE),
    INVISIBILITY("invisibility_potion", () -> ModItems.INVISIBILITY_POTION, ProfessorConstants.INVISIBILITY_SECONDS, ProfessorConstants.INVISIBILITY_COLOR, ProfessorConstants.INVISIBILITY_PRICE),
    INSTINCT("instinct_potion", () -> ModItems.INSTINCT_POTION, ProfessorConstants.INSTINCT_SECONDS, ProfessorConstants.INSTINCT_COLOR, ProfessorConstants.INSTINCT_PRICE),
    TRUTH("truth_potion", () -> ModItems.TRUTH_POTION, 0, 0, ProfessorConstants.TRUTH_PRICE),
    DEFENSE("defense_vial", () -> ModItems.DEFENSE_VIAL, 0, ProfessorConstants.DEFENSE_COLOR, ProfessorConstants.DEFENSE_PRICE);

    private final String id;
    private final Supplier<Item> item;
    private final int seconds;
    private final int color;
    private final int price;

    ProfessorReagent(String id, Supplier<Item> item, int seconds, int color, int price) {
        this.id = id;
        this.item = item;
        this.seconds = seconds;
        this.color = color;
        this.price = price;
    }

    public String id() { return id; }
    public Item item() { return item.get(); }
    public int seconds() { return seconds; }
    public int ticks() { return GameConstants.getInTicks(0, seconds); }
    public int color() { return color; }
    public int price() { return price; }

    public static @Nullable ProfessorReagent byId(String id) {
        for (ProfessorReagent reagent : values()) if (reagent.id.equals(id)) return reagent;
        return null;
    }

    /** 防御试剂始终交给 Wathe 托盘处理普通右键。 */
    public static @Nullable ProfessorReagent findHandReagent(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (ProfessorReagent reagent : values()) {
            if (reagent != DEFENSE && stack.isOf(reagent.item())) return reagent;
        }
        return null;
    }
}
