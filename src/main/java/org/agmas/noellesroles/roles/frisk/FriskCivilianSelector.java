package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.harpymodloader.Harpymodloader;
import org.agmas.harpymodloader.config.HarpyModLoaderConfig;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import java.util.*;

/** 每次宽恕只建一次候选池。Harpy 的开局分配会话已结束，必须在这里核对场上真实身份。 */
final class FriskCivilianSelector {
    private final List<Role> choices = new ArrayList<>();

    FriskCivilianSelector(ServerWorld world, Collection<ServerPlayerEntity> changing) {
        var game = GameWorldComponent.KEY.get(world);
        var occupied = new HashSet<Role>();
        for (var player : world.getPlayers()) {
            if (FriskAbility.living(player) && !changing.contains(player)) occupied.add(game.getRole(player));
        }
        var disabled = HarpyModLoaderConfig.HANDLER.instance().disabled;
        for (Role role : WatheRoles.ROLES) {
            var id = role.identifier();
            if (role.getFaction() != Faction.CIVILIAN || Harpymodloader.VANNILA_ROLES.contains(role)
                    || occupied.contains(role) || disabled.contains(id.toString()) || disabled.contains(id.getPath())
                    || (Harpymodloader.ROLE_MAX.containsKey(id) && Harpymodloader.ROLE_MAX.get(id) <= 0)) continue;
            // Hacker 自己正在转职时不再占用互斥位，其他仍存活的 Hacker 继续排除 Mimic。
            if (role == NoellesRoleRegistry.MIMIC && occupied.contains(NoellesRoleRegistry.HACKER)) continue;
            choices.add(role);
        }
    }

    Role take(ServerWorld world) {
        // 两人先后抽取互不重复。池耗尽时按约定无条件落回普通平民，允许兜底重复。
        return choices.isEmpty() ? WatheRoles.CIVILIAN : choices.remove(world.random.nextInt(choices.size()));
    }
}
