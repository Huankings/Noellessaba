package org.agmas.noellesroles.client.ui.roles.medium;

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
import org.agmas.noellesroles.client.roles.medium.MediumClient;
import org.agmas.noellesroles.client.ui.common.PlayerHeadTextureHelper;
import org.agmas.noellesroles.packet.role.medium.MediumRosterS2C;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import java.util.ArrayList;
import java.util.Comparator;

/** 名单以服务端开局参加记录为准，在线列表只补头像资源。 */
public final class MediumInventoryButtons {
    private MediumInventoryButtons() {}

    public static void register() {
        NoellesInventoryButtonSupport.registerLimited("medium", context ->
                NoellesInventoryButtonSupport.isRole(context.requirePlayer(), NoellesRoleRegistry.MEDIUM)
                        && !context.requirePlayer().isSpectator() ? new Selection() : null);
    }

    private static final class Selection extends NoellesInventoryButtonSupport.PagedExtension<Head> {
        private Selection() { super("medium"); }

        @Override
        protected void populate(InventoryButtonContext context, LimitedInventoryScreen screen, ClientPlayerEntity player) {
            var entries = new ArrayList<>(MediumClient.roster());
            entries.sort(Comparator.comparing(entry -> !entry.id().equals(player.getUuid())));
            int y = InventoryButtonLayout.getPlayerRowY(context.height());
            for (var entry : entries) {
                PlayerListEntry skin = NoellesInventoryButtonSupport.entry(player, entry.id());
                if (skin == null) skin = new PlayerListEntry(new GameProfile(entry.id(), entry.name()), false);
                buttons.addWidget(context, new Head(y, entry, skin));
            }
        }

        @Override
        public void render(InventoryButtonContext context, DrawContext draw, int mouseX, int mouseY, float delta) {
            Text text = Text.translatable("hud.noellesroles.medium.inventory", MediumClient.selectedName());
            int y = InventoryButtonLayout.getPlayerRowY(context.height()) - MediumConstants.INVENTORY_LABEL_GAP;
            draw.drawTextWithShadow(context.textRenderer(), text, (context.width() - context.textRenderer().getWidth(text)) / 2,
                    y, MediumConstants.ROLE_COLOR);
        }
    }

    private static final class Head extends ButtonWidget {
        private final MediumRosterS2C.Entry entry;
        private final PlayerListEntry skin;

        private Head(int y, MediumRosterS2C.Entry entry, PlayerListEntry skin) {
            super(0, y, 16, 16, Text.literal(entry.name()), button -> MediumClient.select(entry.id()), DEFAULT_NARRATION_SUPPLIER);
            this.entry = entry;
            this.skin = skin;
        }

        @Override
        protected void renderWidget(DrawContext draw, int mouseX, int mouseY, float delta) {
            draw.drawGuiTexture(ShopEntry.Type.TOOL.getTexture(), getX() - 7, getY() - 7, 30, 30);
            PlayerSkinDrawer.draw(draw, PlayerHeadTextureHelper.resolveStableSkinTextures(entry.id(), skin).texture(), getX(), getY(), getWidth());
            var client = MinecraftClient.getInstance();
            var selected = MediumClient.selected();
            if (selected == null && client.player != null) selected = client.player.getUuid();
            if (entry.id().equals(selected)) draw.drawBorder(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, 0xff000000 | MediumConstants.ROLE_COLOR);
            if (isHovered()) draw.drawTooltip(client.textRenderer, getMessage(), mouseX, mouseY);
        }
    }
}
