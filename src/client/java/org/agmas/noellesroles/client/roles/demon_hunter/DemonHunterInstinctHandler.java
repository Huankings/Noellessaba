package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.api.instinct.InstinctApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.client.WatheClient;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.Frustum;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.registry.RegistryKeys;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterConstants;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterPlayerComponent;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterRules;

/** 疯魔与猎魔人互相可见，金色标记额外遵守实际视锥和遮挡。 */
public final class DemonHunterInstinctHandler {
    private static final TagKey<net.minecraft.block.Block> MARK_TRANSPARENT = TagKey.of(
            RegistryKeys.BLOCK, NoellesRolesCore.id("demon_hunter_mark_transparent"));
    private static Frustum frameFrustum;

    private DemonHunterInstinctHandler() {
    }

    public static void register() {
        WorldRenderEvents.AFTER_SETUP.register(context -> frameFrustum = context.frustum());
        WorldRenderEvents.END.register(context -> frameFrustum = null);
        InstinctApi.registerHighlight(NoellesRolesCore.id("demon_hunter/active"), DemonHunterConstants.ACTIVE_INSTINCT_PRIORITY,
                (viewer, entity) -> {
                    if (entity instanceof PlayerEntity target && valid(viewer, target) && isPsychoSeeingHunter(viewer, target)
                            && WatheClient.isInstinctInputActive()
                            && InstinctApi.resolveAvailability(viewer) != InstinctApi.AvailabilityResult.DISABLE) {
                        // 只为猎魔人提供主动颜色，不打开其它角色的原生主动透视。
                        return InstinctApi.HighlightResult.color(DemonHunterConstants.ROLE_COLOR);
                    }
                    return InstinctApi.HighlightResult.pass();
                });
        InstinctApi.registerHighlight(NoellesRolesCore.id("demon_hunter/passive"), DemonHunterConstants.PASSIVE_INSTINCT_PRIORITY,
                (viewer, entity) -> {
                    if (!(entity instanceof PlayerEntity target) || !valid(viewer, target)) return InstinctApi.HighlightResult.pass();
                    if (isPsychoSeeingHunter(viewer, target)) return InstinctApi.HighlightResult.color(DemonHunterConstants.ROLE_COLOR);
                    if (!DemonHunterRules.isHunter(viewer)) return InstinctApi.HighlightResult.pass();
                    if (PsychoModeApi.isActive(target)) {
                        var faction = DemonHunterRules.faction(target);
                        if (faction != null) return InstinctApi.HighlightResult.color(faction.displayColor());
                    }
                    if (DemonHunterPlayerComponent.KEY.get(target).isMarkedBy(viewer.getUuid()) && canSeeMark(viewer, target)) {
                        return InstinctApi.HighlightResult.color(DemonHunterConstants.MARK_COLOR);
                    }
                    return InstinctApi.HighlightResult.pass();
                });
    }

    private static boolean valid(PlayerEntity viewer, PlayerEntity target) {
        return viewer != target && DemonHunterRules.isPlaying(viewer) && DemonHunterRules.isPlaying(target);
    }

    private static boolean isPsychoSeeingHunter(PlayerEntity viewer, PlayerEntity target) {
        return PsychoModeApi.isActive(viewer) && DemonHunterRules.isHunter(target);
    }

    private static boolean canSeeMark(PlayerEntity viewer, PlayerEntity target) {
        if (frameFrustum == null || !frameFrustum.isVisible(target.getBoundingBox())) return false;
        // 视线可穿过玻璃；用两条射线允许头部或躯干露出时显示，实体外框仍需在实际镜头视锥里。
        return clearRay(viewer, target.getEyePos()) || clearRay(viewer, target.getBoundingBox().getCenter());
    }

    private static boolean clearRay(PlayerEntity viewer, net.minecraft.util.math.Vec3d end) {
        var ray = new RaycastContext(viewer.getEyePos(), end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, viewer) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockView world, BlockPos pos) {
                return state.isIn(MARK_TRANSPARENT) ? VoxelShapes.empty() : super.getBlockShape(state, world, pos);
            }
        };
        return viewer.getWorld().raycast(ray).getType() == HitResult.Type.MISS;
    }
}
