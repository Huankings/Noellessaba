package org.agmas.noellesroles.roles.medium;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.entity.PlayerBodyEntity;
import dev.doctor4t.wathe.index.WatheEntities;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import java.util.UUID;

/** 只在接受召唤及回溯收束边界更新尸体显示数据，正常 tick 直接读取已有组件。 */
final class MediumBodyColorHandler {
    private MediumBodyColorHandler() {}

    static Integer captureBeforeSummon(ServerPlayerEntity soul) {
        if (!MediumConstants.PRESERVE_SOUL_BODY_ROLE_COLOR) return null;
        var role = GameWorldComponent.KEY.get(soul.getWorld()).getAssignedRole(soul.getUuid());
        if (role == null) return null;
        // 同时存入会话，受回溯保护的配对可在尸体全局历史恢复后保留当前保存色。
        int color = role.color() & 0x00FFFFFF;
        restoreColor(soul.getServerWorld(), soul.getUuid(), color, true);
        return color;
    }

    /** 接受时同步变化，回溯保护收束时先恢复，再由最终帧统一补包。 */
    static void restoreColor(ServerWorld world, UUID soul, int color, boolean sync) {
        for (PlayerBodyEntity body : world.getEntitiesByType(WatheEntities.PLAYER_BODY,
                body -> !body.isSynthetic() && soul.equals(body.getPlayerUuid()))) {
            boolean changed = MediumBodyColorComponent.KEY.get(body).setSavedColor(color);
            if (changed && sync) MediumBodyColorComponent.KEY.sync(body);
        }
    }

    static void syncAfterRewind(ServerWorld world) {
        for (PlayerBodyEntity body : world.getEntitiesByType(WatheEntities.PLAYER_BODY, body -> !body.isRemoved())) {
            // 尸体 NBT 已由 TimekeeperSnapshots 恢复，最终帧补发一次，也覆盖显式未保存标记。
            MediumBodyColorComponent.KEY.sync(body);
        }
    }
}
