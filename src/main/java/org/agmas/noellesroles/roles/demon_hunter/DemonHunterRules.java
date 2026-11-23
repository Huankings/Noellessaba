package org.agmas.noellesroles.roles.demon_hunter;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

/** 统一判断有效身份、真实参赛状态和创造调试资格。 */
public final class DemonHunterRules {
    private DemonHunterRules() {
    }

    public static boolean isHunter(PlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).isRole(player, NoellesRoleRegistry.DEMON_HUNTER);
    }

    public static boolean isPlaying(PlayerEntity player) {
        return GameWorldComponent.KEY.get(player.getWorld()).isRunning()
                && GameFunctions.isPlayerAliveAndSurvival(player)
                && !TimekeeperPlayerComponent.KEY.get(player).isInTimeRift();
    }

    public static boolean isDebugCreative(PlayerEntity player) {
        return player.isCreative() && GameFunctions.isPlayerSpectatingOrCreative(player);
    }

    public static boolean isRewinding(PlayerEntity player) {
        return player.getWorld() instanceof ServerWorld world && TimekeeperSnapshotApi.isRewinding(world);
    }

    public static Faction faction(PlayerEntity player) {
        Role role = GameWorldComponent.KEY.get(player.getWorld()).getRole(player);
        return role == null ? null : role.getFaction();
    }

    public static boolean isFriendly(PlayerEntity player) {
        Faction faction = faction(player);
        return faction == Faction.CIVILIAN || faction == Faction.VIGILANTE;
    }

    public static boolean isHostile(PlayerEntity player) {
        Faction faction = faction(player);
        return faction == Faction.KILLER || faction == Faction.NEUTRAL;
    }
}
