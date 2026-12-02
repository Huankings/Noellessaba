package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi;
import net.minecraft.text.Text;
import org.agmas.noellesroles.ModItems;
import org.agmas.noellesroles.item.WizardWandItem;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.agmas.noellesroles.roles.wizard.WizardMode;
import org.agmas.noellesroles.roles.wizard.WizardPlayerComponent;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

import java.util.List;

public final class WizardWandTooltip {
    private static final String PREFIX = "item.noellesroles.wand.tooltip.";

    private WizardWandTooltip() {}

    public static void register() {
        ItemTooltipApi.registerAppender(NoellesRolesCore.id("wizard/wand_tooltip"), ItemTooltipApi.DEFAULT_PRIORITY,
                ModItems.WAND, context -> {
                    WizardMode mode = WizardWandItem.mode(context.stack());
                    boolean debug = context.player() != null && WizardSpells.isDebug(context.player());
                    WizardPlayerComponent state = context.player() == null ? null : WizardPlayerComponent.KEY.get(context.player());
                    boolean revived = state != null && state.isRevived();
                    int remaining = state == null || debug ? 0 : state.cooldown(mode);
                    var lines = context.tooltip();
                    line(lines, "intro");
                    line(lines, "usage");
                    line(lines, "mode", mode.text());
                    line(lines, "cost", debug ? WizardConstants.MOMENT_MANA_COST : mode.cost(revived), WizardConstants.MANA_ICON);
                    line(lines, "cooldown", remaining == 0 ? Text.translatable(PREFIX + "ready")
                            : Text.translatable(PREFIX + "seconds", WizardSpells.seconds(remaining)));
                    line(lines, "describe", mode.text());
                    int cooldown = WizardSpells.seconds(mode.cooldown(revived));
                    switch (mode) {
                        case ATTACK -> {
                            line(lines, "attack.1");
                            line(lines, "attack.2", cooldown);
                        }
                        case HEAL -> {
                            line(lines, "heal.1", (int) WizardConstants.HEAL_RADIUS);
                            line(lines, "heal.2");
                            line(lines, "cooldown_after", cooldown);
                        }
                        case FLOAT -> {
                            line(lines, "float.1", (int) WizardConstants.FLOAT_RANGE);
                            line(lines, "float.2");
                            line(lines, "float.3");
                            line(lines, "duration_cooldown", WizardSpells.seconds(WizardConstants.FLOAT_DURATION), cooldown);
                        }
                        case DISARM -> {
                            line(lines, "disarm.1", (int) WizardConstants.DISARM_ANGLE, (int) WizardConstants.DISARM_RANGE);
                            line(lines, "disarm.2");
                            line(lines, "cooldown_after", cooldown);
                        }
                        case EXORCISE -> {
                            line(lines, "exorcise.1", (int) WizardConstants.EXORCISE_RADIUS);
                            line(lines, "exorcise.2");
                            line(lines, "duration_cooldown", WizardSpells.seconds(WizardConstants.EXORCISE_DURATION), cooldown);
                        }
                    }
                });
    }

    private static void line(List<Text> lines, String key, Object... args) {
        lines.add(Text.translatable(PREFIX + key, args).withColor(WizardConstants.ROLE_COLOR));
    }
}
