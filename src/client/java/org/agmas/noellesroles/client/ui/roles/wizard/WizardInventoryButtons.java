package org.agmas.noellesroles.client.ui.roles.wizard;

import dev.doctor4t.wathe.api.client.inventory.InventoryButtonContext;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonExtension;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonLayout;
import dev.doctor4t.wathe.api.client.inventory.InventoryPageSwitchWidget;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.client.inventory.NoellesInventoryButtonSupport;
import org.agmas.noellesroles.packet.role.wizard.WizardModePayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.wizard.WizardMode;
import org.agmas.noellesroles.roles.wizard.WizardSpells;

import java.util.List;

public final class WizardInventoryButtons {
    private static final Identifier BUTTON_GROUP = NoellesRolesCore.id("inventory_group/wizard_modes");
    /** 背包背景底部到染料图标的距离，也为按钮外框预留间距。 */
    private static final int ROW_OFFSET_BELOW_INVENTORY = 12;
    private static final List<Option> OPTIONS = List.of(new Option(WizardMode.ATTACK, Items.RED_DYE),
            new Option(WizardMode.FLOAT, Items.YELLOW_DYE), new Option(WizardMode.DISARM, Items.LIME_DYE),
            new Option(WizardMode.HEAL, Items.BLUE_DYE), new Option(WizardMode.EXORCISE, Items.PURPLE_DYE));

    private WizardInventoryButtons() {}

    public static void register() {
        // 魔杖快捷按钮属于 Wathe 对局背包，使用职业按钮共用的限定界面入口。
        NoellesInventoryButtonSupport.registerLimited("wizard/wand_modes", context -> {
            if (!WizardSpells.canSelectInventoryMode(context.player())) return null;
            return new InventoryButtonExtension() {
                @Override public void init(InventoryButtonContext context) { createButtons(context); }

                @Override public void tick(InventoryButtonContext context) {
                    // 背包打开期间切换游戏模式、转职或停局时，按最新权限刷新整组按钮。
                    context.setGroupVisible(BUTTON_GROUP, WizardSpells.canSelectInventoryMode(context.player()));
                }
            };
        });
    }

    private static void createButtons(InventoryButtonContext context) {
        int x = InventoryButtonLayout.getCenteredPlayerStartX(context.width(), OPTIONS.size());
        // 紧贴 Wathe 提供的背包背景，停留在头像列表上方，并按当前缩放后的屏幕高度限制位置。
        int row = context.backgroundY() + context.backgroundHeight() + ROW_OFFSET_BELOW_INVENTORY;
        int y = Math.min(row, context.height() - InventoryButtonLayout.SLOT_APART);
        for (Option option : OPTIONS) {
            context.addWidget(BUTTON_GROUP, new InventoryPageSwitchWidget(x, y, option.icon().getDefaultStack(), option.mode().text(),
                    button -> {
                        if (!WizardSpells.findWand(context.requirePlayer()).isEmpty()) {
                            ClientPlayNetworking.send(new WizardModePayload(false, option.mode().ordinal()));
                        }
                    }));
            x += InventoryButtonLayout.SLOT_APART;
        }
    }

    private record Option(WizardMode mode, Item icon) {}
}
