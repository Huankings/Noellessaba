package org.agmas.noellesroles.roles.medium;

import org.agmas.noellesroles.roles.professor.ProfessorEffectComponent;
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
import org.agmas.noellesroles.roles.angel.AngelPlayerComponent;
import org.agmas.noellesroles.roles.coward.SedativePlayerComponent;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import java.util.List;

/** 身体只有一份可交互库存和身体效果。转移时先清交出方，再在接管方恢复。 */
final class MediumBody {
    private MediumBody() {}

    static NbtCompound capture(ServerPlayerEntity player) {
        NbtCompound body = new NbtCompound();
        body.put("inventory", player.getInventory().writeNbt(new NbtList()));
        body.putInt("slot", player.getInventory().selectedSlot);
        body.put("mood", capture(player, PlayerMoodComponent.KEY));
        body.put("poison", capture(player, PlayerPoisonComponent.KEY));
        body.put("stamina", capture(player, PlayerStaminaComponent.KEY));
        // 镇静要保存完整组件，含剩余时间和施加者；只复制掉心情保护会漏掉枪械和过量判定。
        body.put("sedative", capture(player, SedativePlayerComponent.KEY));
        body.put("professor_effects", capture(player, ProfessorEffectComponent.KEY));
        // 只有受安抚的倒计时随身体走，不能把天使的守护对象或粒子演出转给观察方。
        body.putInt("soothed_ticks", AngelPlayerComponent.KEY.get(player).getSoothedTicks());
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
        restore(player, SedativePlayerComponent.KEY, body.getCompound("sedative"));
        // 已喝下的试剂随身体交接，教授本人的远程技能冷却留在本人。
        restore(player, ProfessorEffectComponent.KEY, body.getCompound("professor_effects"));
        ProfessorEffectComponent.KEY.get(player).reconcileInvisibility();
        AngelPlayerComponent.KEY.get(player).restoreSoothe(body.getInt("soothed_ticks"));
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

    /** 交出身体时直接移走库存和效果，不触发服用、过量或自然结束的重复事件。 */
    static NbtCompound take(ServerPlayerEntity player) {
        NbtCompound body = capture(player);
        player.getInventory().clear();
        player.currentScreenHandler.sendContentUpdates();
        clearBodyEffects(player);
        return body;
    }

    /** 原身体已被快照保存，留在镜像侧的状态不能继续推进或产生效果。 */
    static void clearBodyEffects(ServerPlayerEntity player) {
        SedativePlayerComponent.KEY.get(player).reset();
        ProfessorEffectComponent.KEY.get(player).clear();
        AngelPlayerComponent.KEY.get(player).restoreSoothe(0);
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

}
