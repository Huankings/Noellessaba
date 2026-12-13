package org.agmas.noellesroles.roles.frisk;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;
import org.ladysnake.cca.api.v3.component.tick.ClientTickingComponent;
import java.util.UUID;

/** 只向本人同步选择与受击提示。服务器的名单、回溯身份记录不进入网络包。 */
public final class FriskPlayerComponent implements AutoSyncedComponent, ClientTickingComponent {
    public static final ComponentKey<FriskPlayerComponent> KEY =
            ComponentRegistry.getOrCreate(NoellesRolesCore.id("frisk"), FriskPlayerComponent.class);
    private final PlayerEntity player;
    net.minecraft.util.math.Vec3d safe;
    private UUID target;
    private int remaining;
    private int hit;
    // 夜视只在自己成功施加时登记，已有更强或更长夜视不能在退出时被误删。
    int nightVisionTicks;
    int previousVisionTicks;

    public FriskPlayerComponent(PlayerEntity player) { this.player = player; }
    public UUID target() { return target; }
    public int remaining() { return remaining; }
    public boolean hitVisible() { return hit > 0; }

    void mark(UUID id) {
        target = id;
        remaining = FriskConstants.MARK_DURATION;
        KEY.sync(player);
    }

    UUID clearMark() {
        UUID old = target;
        safe = null;
        target = null;
        remaining = 0;
        if (old != null) KEY.sync(player);
        return old;
    }

    void flash() {
        hit = FriskConstants.HIT_TICKS;
        KEY.sync(player);
    }

    void serverStep() {
        advance();
        if (target != null && remaining > 0 && remaining % FriskConstants.TICKS_PER_SECOND == 0) KEY.sync(player);
    }

    @Override public void clientTick() { advance(); }

    private void advance() {
        if (remaining > 0) remaining--;
        if (hit > 0) hit--;
    }

    void reset() {
        safe = null;
        target = null;
        hit = remaining = nightVisionTicks = previousVisionTicks = 0;
        KEY.sync(player);
    }

    @Override public boolean shouldSyncWith(ServerPlayerEntity recipient) { return player == recipient; }

    @Override public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        if (safe != null) {
            tag.putDouble("x", safe.x);
            tag.putDouble("y", safe.y);
            tag.putDouble("z", safe.z);
        }
        if (target != null) tag.putUuid("target", target);
        tag.putInt("remaining", remaining);
        tag.putInt("hit", hit);
        tag.putInt("vision", nightVisionTicks);
        tag.putInt("previousVision", previousVisionTicks);
    }

    @Override public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup lookup) {
        safe = tag.contains("x") ? new net.minecraft.util.math.Vec3d(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")) : null;
        target = tag.containsUuid("target") ? tag.getUuid("target") : null;
        remaining = tag.getInt("remaining");
        hit = tag.getInt("hit");
        nightVisionTicks = tag.getInt("vision");
        previousVisionTicks = tag.getInt("previousVision");
    }
}
