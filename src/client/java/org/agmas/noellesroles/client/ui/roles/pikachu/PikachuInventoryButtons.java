package org.agmas.noellesroles.client.ui.roles.pikachu;

import dev.doctor4t.wathe.api.client.inventory.InventoryButtonContext;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonExtension;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonLayout;
import dev.doctor4t.wathe.api.client.inventory.InventoryPageSwitchWidget;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.client.inventory.NoellesInventoryButtonSupport;
import org.agmas.noellesroles.client.roles.pikachu.PikachuStatusHud;
import org.agmas.noellesroles.packet.role.pikachu.PikachuSelectSkillC2S;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuAbility;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;
import org.agmas.noellesroles.roles.pikachu.PikachuPlayerComponent;
import org.agmas.noellesroles.roles.pikachu.PikachuSkill;

public final class PikachuInventoryButtons {
    private static final Identifier GROUP = NoellesRolesCore.id("inventory_group/pikachu_skills");

    private PikachuInventoryButtons() {}

    public static void register() {
        NoellesInventoryButtonSupport.registerLimited("pikachu/skills", context -> new Extension());
    }

    private static final class Extension implements InventoryButtonExtension {
        private boolean initialized;

        @Override
        public void tick(InventoryButtonContext context) {
            update(context);
        }

        @Override
        public void render(InventoryButtonContext context, DrawContext draw, int mouseX, int mouseY, float delta) {
            if (!update(context)) return;
            var skill = PikachuPlayerComponent.KEY.get(context.requirePlayer()).selected();
            draw.drawCenteredTextWithShadow(context.textRenderer(), PikachuStatusHud.currentSkill(skill), context.width() / 2,
                    InventoryButtonLayout.getPlayerRowY(context.height()) - PikachuConstants.INVENTORY_PROMPT_OFFSET,
                    0xFF000000 | PikachuConstants.ROLE_COLOR);
        }

        private boolean update(InventoryButtonContext context) {
            boolean visible = PikachuAbility.canSelect(context.requirePlayer());
            if (visible && !initialized) {
                initialized = true;
                createButtons(context);
            }
            if (initialized) context.setGroupVisible(GROUP, visible);
            return visible;
        }
    }

    private static void createButtons(InventoryButtonContext context) {
        // 用 Wathe 玩家按钮行的坐标和原版翻页图标按钮布局，不单独控制背包屏幕。
        PikachuSkill[] skills = PikachuSkill.values();
        int x = InventoryButtonLayout.getCenteredGroupStartX(context.width(), skills.length, false, false);
        int y = InventoryButtonLayout.getPlayerRowY(context.height());
        for (PikachuSkill skill : skills) {
            context.addWidget(GROUP, new InventoryPageSwitchWidget(x, y, dye(skill).getDefaultStack(), skill.text(), button ->
                    ClientPlayNetworking.send(new PikachuSelectSkillC2S(skill.ordinal()))));
            x += InventoryButtonLayout.SLOT_APART;
        }
    }

    private static Item dye(PikachuSkill skill) {
        return switch (skill) {
            case ATTACK -> Items.WHITE_DYE;
            case STUN -> Items.RED_DYE;
            case SEEK -> Items.YELLOW_DYE;
            case CHARGE -> Items.BLUE_DYE;
        };
    }
}
