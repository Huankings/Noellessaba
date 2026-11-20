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

    MediumSession(UUID id, UUID medium, UUID soul, MediumPhase phase, long deadline) {
        this.id = id;
        this.medium = medium;
        this.soul = soul;
        this.phase = phase;
        this.deadline = deadline;
    }
}
