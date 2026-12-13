package org.agmas.noellesroles.roles.frisk;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.record.GameRecordManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.magician.MagicianPlaybackManager;
import org.agmas.noellesroles.roles.vecna.VecnaResetHandler;
import java.util.*;

/**
 * 全局职业表不随普通时停快照回滚。为宽恕单独保留每人的最近转职批次，
 * 每帧只引用职业实例和不可变记录，绝不把身份历史发给客户端。
 */
public final class FriskRewind {
    private FriskRewind() {}
    private record Change(UUID batch, Role result, boolean paired, UUID vecnaBatch) {}
    private static final Map<ServerWorld, Map<UUID, Change>> CHANGES = new IdentityHashMap<>();

    static void record(ServerWorld world, List<ServerPlayerEntity> players, List<Role> roles, boolean paired) {
        UUID batch = UUID.randomUUID();
        var changes = CHANGES.computeIfAbsent(world, ignored -> new HashMap<>());
        for (int i = 0; i < players.size(); i++) {
            UUID id = players.get(i).getUuid();
            changes.put(id, new Change(batch, roles.get(i), paired, VecnaResetHandler.getOwnerRoleBatch(world, id)));
        }
    }

    static void clear(ServerWorld world) { CHANGES.remove(world); }

    /** 历史帧与原本的物品、组件快照使用相同的采样点，避免同一游戏刻内先后两次转职混淆。 */
    public static final class Frame {
        private final Map<UUID, Change> changes;
        private final Map<UUID, Role> roles;
        private final Map<UUID, MagicianPlaybackManager.RewindState> recordings = new HashMap<>();

        public Frame(ServerWorld world) {
            changes = Map.copyOf(CHANGES.getOrDefault(world, Map.of()));
            roles = new HashMap<>(GameWorldComponent.KEY.get(world).getRoles());
            for (var player : world.getPlayers()) {
                if (roles.get(player.getUuid()) == NoellesRoleRegistry.MAGICIAN) {
                    recordings.put(player.getUuid(), new MagicianPlaybackManager.RewindState(player));
                }
            }
        }

        /** 职业配对是世界状态。与灵媒一样，只有一方能回滚时停在最近的完整帧。 */
        public boolean canRestore(ServerWorld world, Set<UUID> protectedIds) {
            for (var entry : CHANGES.getOrDefault(world, Map.of()).entrySet()) {
                var id = entry.getKey();
                var change = entry.getValue();
                if (!change.paired() || change.equals(changes.get(id))) continue;
                if (protectedIds.contains(id) || world.getPlayerByUuid(id) == null) return false;
            }
            return true;
        }

        /** 仅最终帧执行。恢复组件后静默写回职业，再让影子小丑、亡命徒等读取正确身份。 */
        public void restore(ServerWorld world, Set<UUID> protectedIds) {
            var active = CHANGES.get(world);
            if (active == null) return;
            var game = GameWorldComponent.KEY.get(world);
            boolean dirty = false;
            for (UUID id : List.copyOf(active.keySet())) {
                Change change = active.get(id);
                if (protectedIds.contains(id) || change.equals(changes.get(id))
                        || !(world.getPlayerByUuid(id) instanceof ServerPlayerEntity player)) continue;
                Role previous = roles.get(id);
                Role current = game.getAssignedRole(id);
                // 已由无关机制再次转职时保留其身份，防止旧宽恕批次覆盖后续独立玩法。
                if (previous != null && current == change.result()) {
                    game.getRoles().put(id, previous);
                    if (previous == NoellesRoleRegistry.VECNA) {
                        VecnaResetHandler.restoreRoleBatch(world, id, change.vecnaBatch());
                    }
                    if (recordings.containsKey(id)) recordings.get(id).restore(player);
                    // correction 是回放时间线屏障，不再触发职业分配、发钱、物品或公告。
                    GameRecordManager.recordRoleCorrection(world, id, current, previous);
                    dirty = true;
                }
                if (changes.containsKey(id)) active.put(id, changes.get(id));
                else active.remove(id);
            }
            if (dirty) game.sync();
        }
    }
}
