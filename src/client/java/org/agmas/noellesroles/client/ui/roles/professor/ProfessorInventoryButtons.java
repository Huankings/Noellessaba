package org.agmas.noellesroles.client.ui.roles.professor;

import dev.doctor4t.wathe.api.client.inventory.InventoryButtonContext;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonExtension;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonLayout;
import dev.doctor4t.wathe.api.client.tooltip.ItemTooltipApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.util.ShopEntry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.client.inventory.NoellesInventoryButtonSupport;
import org.agmas.noellesroles.client.ui.common.PlayerHeadTextureHelper;
import org.agmas.noellesroles.packet.role.professor.ProfessorRemoteFeedC2S;
import org.agmas.noellesroles.roles.professor.ProfessorConstants;
import org.agmas.noellesroles.roles.professor.ProfessorCooldownComponent;
import org.agmas.noellesroles.roles.professor.ProfessorFeeding;
import org.agmas.noellesroles.roles.professor.ProfessorReagent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** 教授背包的两级选择。界面状态只属于当前 screen，重开背包从第一级开始。 */
public final class ProfessorInventoryButtons {
    private static final Identifier REAGENT_GROUP = NoellesInventoryButtonSupport.id("inventory_group/professor_reagents");
    /** 复用造尸怪的 16 像素图标。 */
    private static final int ICON_SIZE = 16;
    /** 造尸怪风格的外框边长。 */
    private static final int FRAME_SIZE = 30;
    /** 外框相对图标四边外扩的像素。 */
    private static final int FRAME_OFFSET = (FRAME_SIZE - ICON_SIZE) / 2;
    /** 提示文字与下方按钮的垂直间距。 */
    private static final int PROMPT_OFFSET = 18;
    /** 悬停时在图标上叠加的浅色高亮。 */
    private static final int HOVER_COLOR = 0x55FFFFFF;

    private ProfessorInventoryButtons() {}

    public static void register() {
        // 按当前职业刷新可见性。背包打开期间转职时，扩展对象已经存在。
        NoellesInventoryButtonSupport.registerLimited("professor", context -> new Extension());
    }

    private static final class Extension implements InventoryButtonExtension {
        private final NoellesInventoryButtonSupport.PagedButtons<IconButton> playerButtons =
                new NoellesInventoryButtonSupport.PagedButtons<>("professor");
        private List<UUID> roster = List.of();
        private UUID selected;
        private boolean initialized;

        @Override
        public void tick(InventoryButtonContext context) {
            update(context);
        }

        @Override
        public void render(InventoryButtonContext context, DrawContext draw, int mouseX, int mouseY, float delta) {
            if (!update(context)) return;
            int ticks = ProfessorCooldownComponent.KEY.get(context.requirePlayer()).ticks();
            Text prompt = ticks > 0
                    ? Text.translatable("ui.noellesroles.professor.cooldown", ItemTooltipApi.formatCooldownTicks(ticks))
                    : Text.translatable(selected == null ? "ui.noellesroles.professor.player" : "ui.noellesroles.professor.reagent");
            draw.drawCenteredTextWithShadow(context.textRenderer(), prompt, context.width() / 2,
                    InventoryButtonLayout.getPlayerRowY(context.height()) - PROMPT_OFFSET, 0xFF000000 | ProfessorConstants.ROLE_COLOR);
        }

        private boolean update(InventoryButtonContext context) {
            var player = context.requirePlayer();
            if (!ProfessorFeeding.canUseRemote(player)) {
                if (initialized) {
                    selected = null;
                    playerButtons.refresh(context, false);
                    context.setGroupVisible(REAGENT_GROUP, false);
                }
                return false;
            }
            if (!initialized) {
                initialized = true;
                createReagentButtons(context);
            }
            GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
            List<UUID> ids = new ArrayList<>(NoellesInventoryButtonSupport.onlineUuids(player).stream()
                    .filter(id -> game.getAssignedRole(id) != null).toList());
            // 离线参赛者仍可在名单中显示，服务端独立决定不可投喂并记录失败原因。
            game.getRoles().keySet().stream().sorted().filter(id -> !ids.contains(id)).forEach(ids::add);
            if (!ids.equals(roster)) rebuildPlayers(context, ids);
            if (ProfessorCooldownComponent.KEY.get(player).ticks() > 0) selected = null;
            playerButtons.refresh(context, selected == null);
            context.setGroupVisible(REAGENT_GROUP, selected != null);
            return true;
        }

        private void rebuildPlayers(InventoryButtonContext context, List<UUID> ids) {
            var player = context.requirePlayer();
            roster = ids;
            playerButtons.reset(context);
            for (UUID id : ids) {
                var entry = NoellesInventoryButtonSupport.entry(player, id);
                Text name = entry == null ? Text.literal(id.toString().substring(0, 8))
                        : entry.getDisplayName() == null ? Text.literal(entry.getProfile().getName()) : entry.getDisplayName();
                playerButtons.addWidget(context, new IconButton(context, 0, 0, name, button -> {
                    if (ProfessorCooldownComponent.KEY.get(player).ticks() == 0) selected = id;
                }, (draw, x, y) -> {
                    var skin = entry == null ? DefaultSkinHelper.getSkinTextures(id)
                            : PlayerHeadTextureHelper.resolveStableSkinTextures(id, entry);
                    PlayerSkinDrawer.draw(draw, skin.texture(), x, y, ICON_SIZE);
                }));
            }
            playerButtons.addPageButtons(context);
        }

        private void createReagentButtons(InventoryButtonContext context) {
            ProfessorReagent[] reagents = ProfessorReagent.values();
            int y = InventoryButtonLayout.getPlayerRowY(context.height());
            int x = InventoryButtonLayout.getCenteredGroupStartX(context.width(), reagents.length, false, false);
            for (ProfessorReagent reagent : reagents) {
                context.addWidget(REAGENT_GROUP, new IconButton(context, x, y, reagent.item().getName(), button -> {
                    if (selected == null) return;
                    ClientPlayNetworking.send(new ProfessorRemoteFeedC2S(selected, reagent.id()));
                    selected = null;
                }, (draw, px, py) -> draw.drawItem(reagent.item().getDefaultStack(), px, py)));
                x += InventoryButtonLayout.SLOT_APART;
            }
        }
    }

    private static final class IconButton extends ButtonWidget {
        private final InventoryButtonContext context;
        private final Icon icon;

        private IconButton(InventoryButtonContext context, int x, int y, Text title, Consumer<ButtonWidget> click, Icon icon) {
            super(x, y, ICON_SIZE, ICON_SIZE, title, click::accept, DEFAULT_NARRATION_SUPPLIER);
            this.context = context;
            this.icon = icon;
        }

        @Override
        protected void renderWidget(DrawContext draw, int mouseX, int mouseY, float delta) {
            draw.drawGuiTexture(ShopEntry.Type.WEAPON.getTexture(), getX() - FRAME_OFFSET, getY() - FRAME_OFFSET, FRAME_SIZE, FRAME_SIZE);
            icon.draw(draw, getX(), getY());
            if (isHovered()) {
                draw.fill(getX(), getY(), getRight(), getBottom(), HOVER_COLOR);
                draw.drawTooltip(context.textRenderer(), getMessage(), mouseX, mouseY);
            }
        }
    }

    @FunctionalInterface
    private interface Icon {
        void draw(DrawContext context, int x, int y);
    }
}
