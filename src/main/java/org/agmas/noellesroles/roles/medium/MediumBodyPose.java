package org.agmas.noellesroles.roles.medium;

import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * 一次身体交接的服务端姿态快照，也用于客户端消除旧实体的转头插值。
 *
 * <p>视线、头部和身体分别保存，保留侧头观察时的相对角度。
 * 上一帧位置与角度用于承接已有动画，flags 合并传输潜行、冲刺、游泳和着地状态。</p>
 */
public record MediumBodyPose(Vec3d position, Vec3d previousPosition, Vec3d velocity,
                             float yaw, float pitch, float headYaw, float bodyYaw,
                             float previousYaw, float previousPitch, float previousHeadYaw, float previousBodyYaw,
                             EntityPose pose, int flags) {
    public static MediumBodyPose capture(PlayerEntity player) {
        int flags = 0;
        if (player.isSneaking()) flags |= MediumConstants.POSE_SNEAKING_FLAG;
        if (player.isSprinting()) flags |= MediumConstants.POSE_SPRINTING_FLAG;
        if (player.isSwimming()) flags |= MediumConstants.POSE_SWIMMING_FLAG;
        if (player.isOnGround()) flags |= MediumConstants.POSE_ON_GROUND_FLAG;
        return new MediumBodyPose(player.getPos(), new Vec3d(player.prevX, player.prevY, player.prevZ),
                player.getVelocity(), player.getYaw(), player.getPitch(), player.headYaw, player.bodyYaw,
                player.prevYaw, player.prevPitch, player.prevHeadYaw, player.prevBodyYaw, player.getPose(), flags);
    }

    /** 先摆正玩家自身方向，再切换相机，原版相机传送才能使用本次交接方向。 */
    void moveTo(ServerPlayerEntity player) {
        player.teleport(player.getServerWorld(), position.x, position.y, position.z, yaw, pitch);
        apply(player);
        player.velocityModified = true;
    }

    /** 锁定观察者只镜像方向，身体的物理姿态在真正交接时才应用。 */
    public void applyLook(PlayerEntity player) {
        player.setYaw(yaw);
        player.setPitch(pitch);
        player.setHeadYaw(headYaw);
        player.setBodyYaw(bodyYaw);
        player.prevYaw = yaw + MathHelper.wrapDegrees(previousYaw - yaw);
        player.prevPitch = previousPitch;
        player.prevHeadYaw = headYaw + MathHelper.wrapDegrees(previousHeadYaw - headYaw);
        player.prevBodyYaw = bodyYaw + MathHelper.wrapDegrees(previousBodyYaw - bodyYaw);
    }

    public void apply(PlayerEntity player) {
        applyLook(player);
        player.setVelocity(velocity);
        player.setSneaking((flags & MediumConstants.POSE_SNEAKING_FLAG) != 0);
        player.setSprinting((flags & MediumConstants.POSE_SPRINTING_FLAG) != 0);
        player.setSwimming((flags & MediumConstants.POSE_SWIMMING_FLAG) != 0);
        player.setOnGround((flags & MediumConstants.POSE_ON_GROUND_FLAG) != 0);
        player.setPose(pose);
    }

    /** 清掉接管实体之前的网络插值目标，再恢复交接帧的历史位置与头部方向。 */
    public void applyClient(PlayerEntity player) {
        player.updateTrackedPositionAndAngles(position.x, position.y, position.z, yaw, pitch, 0);
        player.updateTrackedHeadRotation(headYaw, 0);
        player.setPosition(position);
        player.prevX = previousPosition.x;
        player.prevY = previousPosition.y;
        player.prevZ = previousPosition.z;
        player.lastRenderX = previousPosition.x;
        player.lastRenderY = previousPosition.y;
        player.lastRenderZ = previousPosition.z;
        apply(player);
    }

    public void write(RegistryByteBuf buf) {
        writeVector(buf, position);
        writeVector(buf, previousPosition);
        writeVector(buf, velocity);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeFloat(headYaw);
        buf.writeFloat(bodyYaw);
        buf.writeFloat(previousYaw);
        buf.writeFloat(previousPitch);
        buf.writeFloat(previousHeadYaw);
        buf.writeFloat(previousBodyYaw);
        buf.writeEnumConstant(pose);
        buf.writeByte(flags);
    }

    public static MediumBodyPose read(RegistryByteBuf buf) {
        return new MediumBodyPose(readVector(buf), readVector(buf), readVector(buf),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readEnumConstant(EntityPose.class), buf.readUnsignedByte());
    }

    public NbtCompound toNbt() {
        NbtCompound tag = new NbtCompound();
        tag.put("position", vectorToNbt(position));
        tag.put("previous_position", vectorToNbt(previousPosition));
        tag.put("velocity", vectorToNbt(velocity));
        tag.putFloat("yaw", yaw);
        tag.putFloat("pitch", pitch);
        tag.putFloat("head_yaw", headYaw);
        tag.putFloat("body_yaw", bodyYaw);
        tag.putFloat("previous_yaw", previousYaw);
        tag.putFloat("previous_pitch", previousPitch);
        tag.putFloat("previous_head_yaw", previousHeadYaw);
        tag.putFloat("previous_body_yaw", previousBodyYaw);
        tag.putString("pose", pose.name());
        tag.putInt("flags", flags);
        return tag;
    }

    static MediumBodyPose fromNbt(NbtCompound tag) {
        return new MediumBodyPose(vectorFromNbt(tag.getCompound("position")),
                vectorFromNbt(tag.getCompound("previous_position")), vectorFromNbt(tag.getCompound("velocity")),
                tag.getFloat("yaw"), tag.getFloat("pitch"), tag.getFloat("head_yaw"), tag.getFloat("body_yaw"),
                tag.getFloat("previous_yaw"), tag.getFloat("previous_pitch"), tag.getFloat("previous_head_yaw"),
                tag.getFloat("previous_body_yaw"), EntityPose.valueOf(tag.getString("pose")), tag.getInt("flags"));
    }

    private static void writeVector(RegistryByteBuf buf, Vec3d vector) {
        buf.writeDouble(vector.x);
        buf.writeDouble(vector.y);
        buf.writeDouble(vector.z);
    }

    private static Vec3d readVector(RegistryByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static NbtCompound vectorToNbt(Vec3d vector) {
        NbtCompound tag = new NbtCompound();
        tag.putDouble("x", vector.x);
        tag.putDouble("y", vector.y);
        tag.putDouble("z", vector.z);
        return tag;
    }

    private static Vec3d vectorFromNbt(NbtCompound tag) {
        return new Vec3d(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }
}
