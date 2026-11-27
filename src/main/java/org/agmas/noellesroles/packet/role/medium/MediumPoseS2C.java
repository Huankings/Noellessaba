package org.agmas.noellesroles.packet.role.medium;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumBodyPose;
import java.util.UUID;

/** 仅在进入过渡、接管、解除或重连边界发送，用会话号隔离已结束会话的延迟数据。 */
public record MediumPoseS2C(UUID session, UUID source, UUID target, MediumBodyPose pose) implements CustomPayload {
    public static final Id<MediumPoseS2C> ID = new Id<>(NoellesRolesCore.id("medium_pose"));
    public static final PacketCodec<RegistryByteBuf, MediumPoseS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeUuid(value.session);
                buf.writeUuid(value.source);
                buf.writeUuid(value.target);
                value.pose.write(buf);
            }, buf -> new MediumPoseS2C(buf.readUuid(), buf.readUuid(), buf.readUuid(), MediumBodyPose.read(buf)));

    @Override public Id<MediumPoseS2C> getId() { return ID; }
}
