package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.MapVariablesWorldComponent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.api.timekeeper.TimekeeperSnapshotApi;
import org.agmas.noellesroles.packet.role.frisk.FriskRosterS2C;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import java.util.*;

/** 每局名单是固定输入，不随时停重建。仅给本人发姓名和头像 UUID，断线重连时补发。 */
final class FriskForgivenessManager {
    private FriskForgivenessManager() {}

    private static final Map<ServerWorld, Round> ROUNDS = new IdentityHashMap<>();
    private static final class Round {
        final Map<UUID, String> roster = new LinkedHashMap<>();
        final Set<UUID> sent = new HashSet<>();
    }

    static void begin(ServerWorld world, GameWorldComponent game) {
        Round round = new Round();
        game.getRoles().keySet().forEach(id -> {
            var player = world.getPlayerByUuid(id);
            // 专用测试服或离线环境可能没有 UserCache，缺少资料时仍保留参赛 UUID。
            String name = player == null ? Optional.ofNullable(world.getServer().getUserCache())
                    .flatMap(cache -> cache.getByUuid(id)).map(profile -> profile.getName()).orElse(id.toString())
                    : player.getGameProfile().getName();
            round.roster.put(id, name);
        });
        ROUNDS.put(world, round);
    }

    static String name(ServerWorld world, UUID id) {
        Round round = ROUNDS.get(world);
        return round == null ? null : round.roster.get(id);
    }

    static void tick(ServerWorld world) {
        Round round = ROUNDS.get(world);
        if (round == null || TimekeeperSnapshotApi.isRewinding(world)) return;
        GameWorldComponent game = GameWorldComponent.KEY.get(world);
        if (game.getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) return;
        for (ServerPlayerEntity owner : world.getPlayers()) {
            if (!game.isRole(owner, NoellesRoleRegistry.FRISK)) continue;
            var state = FriskPlayerComponent.KEY.get(owner);
            if (FriskAbility.living(owner) && round.sent.add(owner.getUuid())) {
                var entries = round.roster.entrySet().stream().filter(e -> !e.getKey().equals(owner.getUuid()))
                        .limit(FriskConstants.MAX_ROSTER_SIZE)
                        .map(e -> new FriskRosterS2C.Entry(e.getKey(), e.getValue())).toList();
                ServerPlayNetworking.send(owner, new FriskRosterS2C(entries));
            }
            state.serverStep();
            FriskPsychoHandler.updateVision(owner, state, !FriskPsychoHandler.isActive(owner));
            if (state.target() == null) continue;
            if (state.remaining() <= 0 || !FriskAbility.living(owner)
                    || !FriskAbility.living(world.getPlayerByUuid(state.target()))) {
                end(owner);
            } else {
                rememberSafePosition(owner);
            }
        }
    }

    /** 只保存车内确实站稳的位置。这个位置与标记一起进入时停快照。 */
    static void rememberSafePosition(ServerPlayerEntity player) {
        Vec3d pos = player.getPos();
        if (player.isOnGround() && MapVariablesWorldComponent.KEY.get(player.getWorld()).getPlayArea().contains(pos)) {
            FriskPlayerComponent.KEY.get(player).safe = pos;
        }
    }

    static void end(ServerPlayerEntity owner) {
        UUID target = FriskPlayerComponent.KEY.get(owner).clearMark();
        if (target != null) FriskReplay.record(owner, target, NoellesEventIds.FRISK_ENDED);
    }

    /** 确认死亡或离线后立即解除其施加和承受的全部标记，各施法者冷却仍独立推进。 */
    static void invalidate(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Round round = ROUNDS.get(world);
        if (round == null) return;
        round.sent.remove(player.getUuid()); // 断线重连或复活后重新发放本局头像名单。
        end(player);
        for (ServerPlayerEntity other : world.getPlayers()) {
            if (player.getUuid().equals(FriskPlayerComponent.KEY.get(other).target())) end(other);
        }
    }

    static void clear(ServerWorld world) {
        if (ROUNDS.remove(world) != null) {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (FriskPlayerComponent.KEY.get(player).target() != null || FriskPsychoHandler.isActive(player)
                        || GameWorldComponent.KEY.get(world).isRole(player, NoellesRoleRegistry.FRISK)) {
                    FriskResetHandler.release(player);
                }
            }
        }
        FriskRewind.clear(world);
    }
}
