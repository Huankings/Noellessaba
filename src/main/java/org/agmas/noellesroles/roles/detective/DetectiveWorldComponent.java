package org.agmas.noellesroles.roles.detective;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.jetbrains.annotations.Nullable;
import org.ladysnake.cca.api.v3.component.Component;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** 服务端的本局击杀历史，按 UUID 保存，随时间线回溯。 */
public final class DetectiveWorldComponent implements Component {
    public static final ComponentKey<DetectiveWorldComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("detective_world"), DetectiveWorldComponent.class);

    private final Set<UUID> killers = new HashSet<>();
    private @Nullable UUID round;

    public DetectiveWorldComponent(World world) {}

    public @Nullable UUID round() {
        return round;
    }

    public void beginRound() {
        killers.clear();
        round = UUID.randomUUID();
    }

    public void endRound() {
        killers.clear();
        round = null;
    }

    public void recordKill(UUID killer) {
        if (round != null) {
            killers.add(killer);
        }
    }

    public boolean hasKilled(UUID player) {
        return killers.contains(player);
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        if (round != null) {
            tag.putUuid("round", round);
        }
        NbtList killerList = new NbtList();
        for (UUID killer : killers) {
            killerList.add(NbtHelper.fromUuid(killer));
        }
        tag.put("killers", killerList);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        round = tag.containsUuid("round") ? tag.getUuid("round") : null;
        killers.clear();
        for (NbtElement killer : tag.getList("killers", NbtElement.INT_ARRAY_TYPE)) {
            killers.add(NbtHelper.toUuid(killer));
        }
    }
}
