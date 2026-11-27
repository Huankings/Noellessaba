package org.agmas.noellesroles.roles.medium;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 申请、过渡与接管共享一次会话号，过期的按键包不能接受下一次申请。 */
final class MediumSession {
    final UUID id;
    final UUID medium;
    final UUID soul;
    MediumPhase phase;
    long deadline;
    NbtCompound originalSoul;
    List<Identifier> suspendedModifiers = new ArrayList<>();
    NbtCompound lastMood;
    long lastMoodSync;
    /** 最近的真实操作者姿态，用于致死前捕获、掉线回归和成对回溯。 */
    MediumBodyPose lastBodyPose;
    /** 接受召唤前冻结的真实职业色，供成对回溯保护保留原尸体显示状态。 */
    Integer soulBodyColor;

    MediumSession(UUID id, UUID medium, UUID soul, MediumPhase phase, long deadline) {
        this.id = id;
        this.medium = medium;
        this.soul = soul;
        this.phase = phase;
        this.deadline = deadline;
    }
}
