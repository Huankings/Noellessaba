package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.door.DoorCollisionApi;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import org.agmas.noellesroles.registry.NoellesRolesCore;

public final class ProfessorDoorHandler {
    private ProfessorDoorHandler() {}

    public static void init() {
        DoorCollisionApi.registerRule(NoellesRolesCore.id("professor_door_passing"), DoorCollisionApi.DEFAULT_PRIORITY,
                context -> context.type() == DoorCollisionApi.DoorType.WATHE
                        && ProfessorFeeding.isLivingTarget(context.player())
                        && ProfessorEffectComponent.KEY.get(context.player()).has(ProfessorReagent.DOOR)
                        ? DoorCollisionApi.Decision.ALLOW : DoorCollisionApi.Decision.DEFAULT);
    }

    /** 恰在关门碰撞体内到期时向最近的空位移出，不改变任何门的状态。 */
    static void moveOutOfDoor(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var box = player.getBoundingBox();
        boolean insideDoor = BlockPos.stream(BlockPos.ofFloored(box.minX, box.minY, box.minZ),
                BlockPos.ofFloored(box.maxX, box.maxY, box.maxZ)).anyMatch(pos -> {
            var state = world.getBlockState(pos);
            return DoorCollisionApi.getDoorType(state) == DoorCollisionApi.DoorType.WATHE
                    && state.getCollisionShape(world, pos).getBoundingBoxes().stream()
                    .anyMatch(shape -> shape.offset(pos).intersects(box));
        });
        if (!insideDoor) return;
        Vec3d center = box.getCenter();
        double range = ProfessorConstants.DOOR_EXIT_SEARCH_RANGE;
        double margin = ProfessorConstants.DOOR_EXIT_MARGIN;
        world.findClosestCollision(player, VoxelShapes.cuboid(Box.of(center, range * 2, margin, range * 2)),
                        center, box.getLengthX() + margin, box.getLengthY() + margin, box.getLengthZ() + margin)
                .ifPresent(free -> player.requestTeleport(free.x, free.y - box.getLengthY() / 2, free.z));
    }
}
