package org.agmas.noellesroles.roles.prophet;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.PlayerParticipationApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperWorldComponent;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import org.ladysnake.cca.api.v3.component.tick.ServerTickingComponent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** 先知本人购买的实时查询窗口，列表顺序从最新到最早。 */
public final class ProphetSearchComponent implements AutoSyncedComponent, ServerTickingComponent, ClientTickingComponent {
    public static final ComponentKey<ProphetSearchComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("prophet_search"), ProphetSearchComponent.class);

    private final PlayerEntity player;
    private final List<Search> searches = new ArrayList<>();

    public ProphetSearchComponent(PlayerEntity player) {
        this.player = player;
    }

    public List<Search> visibleSearches() {
        return List.copyOf(searches);
    }

    public boolean startSearch(ServerPlayerEntity prophet, Faction faction) {
        if (!isActiveProphet(prophet) || TimekeeperWorldComponent.KEY.get(prophet.getWorld()).isRewinding()) {
            return false;
        }
        int count = countFactions(prophet.getServerWorld()).getOrDefault(faction, 0);
        // 同阵营购买覆盖原窗口并移到最上方，其他已买窗口保持各自的期限。
        searches.removeIf(search -> search.faction == faction);
        searches.addFirst(new Search(faction, count, ProphetConstants.SEARCH_TICKS));
        KEY.sync(player);
        return true;
    }

    public void reset() {
        if (!searches.isEmpty()) {
            searches.clear();
            KEY.sync(player);
        }
    }

    static boolean isActiveProphet(PlayerEntity player) {
        GameWorldComponent game = GameWorldComponent.KEY.get(player.getWorld());
        return game.getGameStatus() == GameWorldComponent.GameStatus.ACTIVE
                && game.isRole(player, NoellesRoleRegistry.PROPHET)
                && GameFunctions.isPlayerAliveAndSurvival(player);
    }

    @Override
    public void serverTick() {
        if (searches.isEmpty() || TimekeeperWorldComponent.KEY.get(player.getWorld()).isRewinding()) {
            return;
        }
        if (!isActiveProphet(player)) {
            reset();
            return;
        }

        boolean changed = tickTimers();
        if (!searches.isEmpty() && player.getWorld() instanceof ServerWorld world) {
            // 只在有有效购买时统计，死亡、转职与进入时间狭缝都会实时反映到当前窗口。
            Map<Faction, Integer> counts = countFactions(world);
            var iterator = searches.listIterator();
            while (iterator.hasNext()) {
                Search search = iterator.next();
                int count = counts.getOrDefault(search.faction, 0);
                if (count != search.count) {
                    iterator.set(new Search(search.faction, count, search.remainingTicks));
                    changed = true;
                }
            }
        }
        if (changed) {
            KEY.sync(player);
        }
    }

    @Override
    public void clientTick() {
        if (!TimekeeperWorldComponent.KEY.get(player.getWorld()).isRewinding()) {
            tickTimers();
        }
    }

    private boolean tickTimers() {
        boolean expired = searches.removeIf(search -> search.remainingTicks <= 1);
        searches.replaceAll(search -> new Search(search.faction, search.count, search.remainingTicks - 1));
        return expired;
    }

    private static Map<Faction, Integer> countFactions(ServerWorld world) {
        GameWorldComponent game = GameWorldComponent.KEY.get(world);
        Map<Faction, Integer> counts = new EnumMap<>(Faction.class);
        for (ServerPlayerEntity candidate : world.getPlayers()) {
            // 特殊存活授权覆盖原版游戏模式。时间狭缝单独排除，附身只统计占胜负席位的一方。
            if (game.getAssignedRole(candidate.getUuid()) == null || !GameFunctions.isPlayerAliveAndSurvival(candidate)
                    || TimekeeperPlayerComponent.KEY.get(candidate).isInTimeRift()
                    || !PlayerParticipationApi.countsForVictory(candidate)) {
                continue;
            }
            var effectiveRole = game.getRole(candidate);
            if (effectiveRole != null) {
                counts.merge(effectiveRole.getFaction(), 1, Integer::sum);
            }
        }
        return counts;
    }

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity recipient) {
        return player.equals(recipient);
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        NbtList list = new NbtList();
        for (Search search : searches) {
            NbtCompound entry = new NbtCompound();
            entry.putString("faction", search.faction.name());
            entry.putInt("count", search.count);
            entry.putInt("remaining", search.remainingTicks);
            list.add(entry);
        }
        tag.put("searches", list);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        searches.clear();
        for (NbtElement element : tag.getList("searches", NbtElement.COMPOUND_TYPE)) {
            NbtCompound entry = (NbtCompound) element;
            for (Faction faction : Faction.values()) {
                if (faction.name().equals(entry.getString("faction")) && entry.getInt("remaining") > 0) {
                    searches.add(new Search(faction, entry.getInt("count"), entry.getInt("remaining")));
                    break;
                }
            }
        }
    }

    public record Search(Faction faction, int count, int remainingTicks) {}
}
