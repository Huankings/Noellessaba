package org.agmas.noellesroles.client.roles.professor;

import dev.doctor4t.wathe.api.client.invisibility.HeldItemInvisibilityApi;
import dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi;
import net.minecraft.text.Text;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.professor.ProfessorConstants;
import org.agmas.noellesroles.roles.professor.ProfessorReagent;

/** 试剂 Tooltip 数值直接读取职业常量；手持隐藏不限制试剂持有者的职业。 */
public final class ProfessorItemDisplays {
    private ProfessorItemDisplays() {}

    public static void registerTooltips() {
        ItemTooltipApi.registerItem(ModItems.PROFESSOR_REMOTE_FEEDING_REFRESH);
        for (ProfessorReagent reagent : ProfessorReagent.values()) {
            if (reagent == ProfessorReagent.DEFENSE) continue;
            ItemTooltipApi.registerAppender(NoellesRolesCore.id("tooltip/professor_" + reagent.id()),
                    ItemTooltipApi.DEFAULT_PRIORITY, reagent.item(), context -> {
                        context.tooltip().add(line("hand", ProfessorConstants.FEED_RANGE));
                        context.tooltip().add(line(reagent.id(), reagent.seconds()));
                        if (reagent.seconds() > 0) context.tooltip().add(line("professor_sees"));
                    });
        }
    }

    private static Text line(String key, Object... args) {
        return Text.translatable("tip.noellesroles.professor." + key, args).withColor(ItemTooltipApi.REGULAR_TOOLTIP_COLOR);
    }

    public static void registerHeldVisibility() {
        if (!ProfessorConstants.HIDE_HELD_REAGENTS) return;
        // 注册为跨职业的主动隐藏物品，由 Wathe 同时处理手持渲染和 Actionbar 提示。
        for (ProfessorReagent reagent : ProfessorReagent.values()) {
            if (reagent != ProfessorReagent.DEFENSE) HeldItemInvisibilityApi.registerHiddenItem(reagent.item());
        }
    }
}
