package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import dev.doctor4t.wathe.cca.PlayerPoisonComponent;
import dev.doctor4t.wathe.cca.PlayerStaminaComponent;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.mixin.roles.convener.ItemCooldownEntryAccessor;
import org.agmas.noellesroles.mixin.roles.convener.ItemCooldownManagerAccessor;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import java.util.List;

/** 身体只有一份可交互库存。转移时先清交出方，再在接管方按槽位恢复。 */
final class MediumBody {
    private MediumBody() {}

    static NbtCompound capture(ServerPlayerEntity player) {
        NbtCompound body = new NbtCompound();
        body.put("inventory", player.getInventory().writeNbt(new NbtList()));
        body.putInt("slot", player.getInventory().selectedSlot);
        body.put("mood", capture(player, PlayerMoodComponent.KEY));
        body.put("poison", capture(player, PlayerPoisonComponent.KEY));
        body.put("stamina", capture(player, PlayerStaminaComponent.KEY));
        NbtCompound cooldowns = new NbtCompound();
        var accessor = (ItemCooldownManagerAccessor) (Object) player.getItemCooldownManager();
        accessor.noellesroles$getEntries().forEach((item, value) -> {
            int remaining = ((ItemCooldownEntryAccessor) value).noellesroles$getEndTick() - accessor.noellesroles$getTick();
            if (remaining > 0) cooldowns.putInt(Registries.ITEM.getId(item).toString(), remaining);
        });
        body.put("cooldowns", cooldowns);
        return body;
    }

    static void apply(ServerPlayerEntity player, NbtCompound body) {
        player.getInventory().readNbt(body.getList("inventory", NbtList.COMPOUND_TYPE));
        player.getInventory().selectedSlot = body.getInt("slot");
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
        player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket(player.getInventory().selectedSlot));
        restore(player, PlayerMoodComponent.KEY, body.getCompound("mood"));
        restore(player, PlayerPoisonComponent.KEY, body.getCompound("poison"));
        restore(player, PlayerStaminaComponent.KEY, body.getCompound("stamina"));
        var manager = player.getItemCooldownManager();
        var accessor = (ItemCooldownManagerAccessor) (Object) manager;
        for (Item item : List.copyOf(accessor.noellesroles$getEntries().keySet())) manager.remove(item);
        NbtCompound cooldowns = body.getCompound("cooldowns");
        for (String id : cooldowns.getKeys()) {
            Identifier key = Identifier.tryParse(id);
            if (key != null && Registries.ITEM.containsId(key) && cooldowns.getInt(id) > 0) {
                manager.set(Registries.ITEM.get(key), cooldowns.getInt(id));
            }
        }
    }

    static void clearInventory(ServerPlayerEntity player) {
        player.getInventory().clear();
        player.currentScreenHandler.sendContentUpdates();
    }

    static NbtCompound capture(ServerPlayerEntity player, ComponentKey<?> key) {
        NbtCompound result = new NbtCompound();
        key.get(player).writeToNbt(result, player.getRegistryManager());
        return result;
    }

    static void restore(ServerPlayerEntity player, ComponentKey<?> key, NbtCompound state) {
        key.get(player).readFromNbt(state.copy(), player.getRegistryManager());
        key.sync(player);
    }

    static void moveTo(ServerPlayerEntity player, ServerPlayerEntity body) {
        player.teleport(body.getServerWorld(), body.getX(), body.getY(), body.getZ(), body.getYaw(), body.getPitch());
        player.setVelocity(body.getVelocity());
        player.velocityModified = true;
    }
}
