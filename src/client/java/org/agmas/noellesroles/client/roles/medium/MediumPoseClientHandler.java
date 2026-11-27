package org.agmas.noellesroles.client.roles.medium;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import org.agmas.noellesroles.packet.role.medium.MediumPoseS2C;
import org.agmas.noellesroles.roles.medium.MediumBodyPose;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import org.agmas.noellesroles.roles.medium.MediumPhase;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 交接帧立即恢复姿态，实体尚未追踪时短暂等待，普通 tick 只镜像锁定观察者方向。 */
public final class MediumPoseClientHandler {
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private MediumPoseClientHandler() {}

    static void receive(MinecraftClient client, MediumPoseS2C packet) {
        MediumClient.ensureWorld(client);
        if (client.world == null || !MediumClient.matchesSession(packet.target(), packet.session())) return;
        // 同一会话再次校准时使用最新姿态，清除此前尚在等待目标实体的旧快照。
        PENDING.remove(packet.target());
        if (!apply(client, packet)) PENDING.put(packet.target(), new Pending(client.world, packet));
    }

    /** 阶段变化使此前等待中的姿态作废，接下来的交接包会重新关联当前会话。 */
    static void forget(UUID medium, UUID soul) {
        PENDING.remove(medium);
        PENDING.remove(soul);
    }

    public static void tick(MinecraftClient client) {
        MediumClient.ensureWorld(client);
        var iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next().getValue();
            if (client.world != pending.world
                    || !MediumClient.matchesSession(pending.packet.target(), pending.packet.session())
                    || apply(client, pending.packet) || --pending.remaining <= 0) {
                iterator.remove();
            }
        }
        if (client.world == null) return;
        for (var appearance : MediumClient.appearances()) {
            UUID controllerId = appearance.phase() == MediumPhase.TRANSITION ? appearance.medium() : appearance.soul();
            UUID watcherId = appearance.phase() == MediumPhase.TRANSITION ? appearance.soul() : appearance.medium();
            PlayerEntity controller = client.world.getPlayerByUuid(controllerId);
            PlayerEntity watcher = client.world.getPlayerByUuid(watcherId);
            if (controller != null && watcher != null) {
                // 观察者自身也保留当前视线，交回自身相机时承接这一帧方向。
                MediumBodyPose.capture(controller).applyLook(watcher);
            }
        }
    }

    private static boolean apply(MinecraftClient client, MediumPoseS2C packet) {
        PlayerEntity target = client.world.getPlayerByUuid(packet.target());
        if (target == null) return false;
        if (MediumClient.watching(target)) packet.pose().applyLook(target);
        else packet.pose().applyClient(target);
        PlayerEntity source = client.world.getPlayerByUuid(packet.source());
        if (source != null && source != target) {
            // 承接本客户端刚看见的头部/身体相对角度，未追踪来源时使用网络快照。
            // 身体位置、速度和潜行姿态使用服务端交接快照。
            target.updateTrackedHeadRotation(source.headYaw, 0);
            MediumBodyPose.capture(source).applyLook(target);
        }
        return true;
    }

    static void reset() {
        PENDING.clear();
    }

    private static final class Pending {
        private final ClientWorld world;
        private final MediumPoseS2C packet;
        private int remaining = MediumConstants.POSE_PACKET_WAIT_TICKS;

        private Pending(ClientWorld world, MediumPoseS2C packet) {
            this.world = world;
            this.packet = packet;
        }
    }
}
