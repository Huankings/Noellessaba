package org.agmas.noellesroles.client.ui.roles.frisk;

import com.mojang.authlib.GameProfile;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonContext;
import dev.doctor4t.wathe.api.client.inventory.InventoryButtonLayout;
import dev.doctor4t.wathe.client.gui.screen.ingame.LimitedInventoryScreen;
import dev.doctor4t.wathe.util.ShopEntry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.agmas.noellesroles.client.inventory.NoellesInventoryButtonSupport;
import org.agmas.noellesroles.client.roles.frisk.FriskClient;
import org.agmas.noellesroles.client.ui.common.PlayerHeadTextureHelper;
import org.agmas.noellesroles.packet.role.frisk.FriskRosterS2C;
import static org.agmas.noellesroles.roles.frisk.FriskConstants.*;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import org.agmas.noellesroles.roles.frisk.FriskPlayerComponent;
import org.agmas.noellesroles.roles.frisk.FriskAbility;

/** 名单以服务端开局参加记录为准，在线列表只补头像资源。 */
public final class FriskInventoryButtons {
    private FriskInventoryButtons() {}

    public static void register() {
        NoellesInventoryButtonSupport.registerLimited("frisk", context ->
                FriskAbility.isFrisk(context.requirePlayer())
                        && !context.requirePlayer().isSpectator() ? new Selection() : null);
    }

    private static final class Selection extends NoellesInventoryButtonSupport.PagedExtension<Head> {
        private Selection() { super("frisk"); }

        @Override
        protected void populate(InventoryButtonContext context, LimitedInventoryScreen screen, ClientPlayerEntity player) {
            var entries = FriskClient.roster();
            // 服务端名单不含自己。离线成员仍用开局名字和默认头像占位。
            int y = InventoryButtonLayout.getPlayerRowY(context.height());
            for (var entry : entries) {
                PlayerListEntry skin = NoellesInventoryButtonSupport.entry(player, entry.id());
                if (skin == null) skin = new PlayerListEntry(new GameProfile(entry.id(), entry.name()), false);
                buttons.addWidget(context, new Head(y, entry, skin));
            }
        }

        @Override
        public void render(InventoryButtonContext context, DrawContext draw, int mouseX, int mouseY, float delta) {
            Text text = Text.translatable("hud.noellesroles.frisk.inventory");
            int y = InventoryButtonLayout.getPlayerRowY(context.height()) - LABEL_GAP;
            draw.drawTextWithShadow(context.textRenderer(), text, (context.width() - context.textRenderer().getWidth(text)) / 2,
                    y, FriskConstants.ROLE_COLOR);
        }
    }

    private static final class Head extends ButtonWidget {
        private final FriskRosterS2C.Entry entry;
        private final PlayerListEntry skin;

        private Head(int y, FriskRosterS2C.Entry entry, PlayerListEntry skin) {
            super(0, y, HEAD_SIZE, HEAD_SIZE, Text.literal(entry.name()), button -> FriskClient.select(entry.id()), DEFAULT_NARRATION_SUPPLIER);
            this.entry = entry;
            this.skin = skin;
        }

        @Override
        protected void renderWidget(DrawContext draw, int mouseX, int mouseY, float delta) {
            draw.drawGuiTexture(ShopEntry.Type.TOOL.getTexture(), getX() - FRAME_PADDING, getY() - FRAME_PADDING, HEAD_SIZE + 2 * FRAME_PADDING, HEAD_SIZE + 2 * FRAME_PADDING);
            PlayerSkinDrawer.draw(draw, PlayerHeadTextureHelper.resolveStableSkinTextures(entry.id(), skin).texture(), getX(), getY(), getWidth());
            var client = MinecraftClient.getInstance();
            var selected = client.player == null ? null : FriskPlayerComponent.KEY.get(client.player).target();
            // 只在服务器确认后显示已选中边框。
            if (entry.id().equals(selected)) draw.drawBorder(getX() - BORDER, getY() - BORDER, getWidth() + 2 * BORDER, getHeight() + 2 * BORDER, 0xff000000 | FriskConstants.ROLE_COLOR);
            if (isHovered()) draw.drawTooltip(client.textRenderer, getMessage(), mouseX, mouseY);
        }
    }
}
