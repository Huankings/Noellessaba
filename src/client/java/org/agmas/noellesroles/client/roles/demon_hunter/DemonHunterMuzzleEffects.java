package org.agmas.noellesroles.client.roles.demon_hunter;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.visibility.TargetVisibilityApi;
import dev.doctor4t.wathe.client.particle.HandParticle;
import dev.doctor4t.wathe.client.render.WatheRenderLayers;
import dev.doctor4t.wathe.index.WatheParticles;
import dev.doctor4t.wathe.util.HandParticleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.packet.role.demon_hunter.DemonHunterMuzzleS2C;
import org.agmas.noellesroles.roles.demon_hunter.DemonHunterGunHandler;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/** 按逻辑手分开显示枪口粒子，并用玩家的惯用手映射实际左右臂。 */
public final class DemonHunterMuzzleEffects {
    /** 复用 Wathe 左轮的火光纹理。 */
    private static final Identifier FLASH_TEXTURE = Wathe.id("textures/particle/gunshot.png");
    /** 第一人称火光持续的客户端 tick 数。 */
    private static final int FLASH_TICKS = 3;
    /** 第一人称火光宽高，沿用原版左轮视觉大小。 */
    private static final float FLASH_SIZE = 0.5F;
    /** 第一人称枪口相对手持矩阵的横向偏移量，左臂取反。 */
    private static final float FIRST_PERSON_X = 0.10F;
    /** 第一人称枪口相对手持矩阵的高度。 */
    private static final float FIRST_PERSON_Y = 0.275F;
    /** 第一人称火光沿枪身向前的偏移量。 */
    private static final float FIRST_PERSON_Z = -0.20F;
    /** 第一人称火光使用的亮度，与 Wathe 左轮一致。 */
    private static final int FLASH_LIGHT = 15;
    /** 火光初始不透明度。 */
    private static final float FLASH_ALPHA_START = 1.0F;
    /** 火光结束时的不透明度。 */
    private static final float FLASH_ALPHA_END = 0.1F;
    /** 第三人称枪口在手持矩阵中的高度。 */
    private static final float THIRD_PERSON_Y = 0.075F;
    /** 第三人称枪口沿枪身向前的偏移量。 */
    private static final float THIRD_PERSON_Z = -0.25F;
    /** 缓存的第三人称枪口坐标最多复用两个 tick。 */
    private static final int MAX_POSE_AGE_TICKS = 2;
    /** 无渲染矩阵时，枪口相对眼睛的下移量。 */
    private static final double FALLBACK_DOWN = 0.28;
    /** 无渲染矩阵时，枪口沿瞄准方向的前移量。 */
    private static final double FALLBACK_FORWARD = 0.52;
    /** 无渲染矩阵时，枪口偏向开火臂的距离。 */
    private static final double FALLBACK_SIDE = 0.30;

    private static final Map<Hand, HandParticleManager> FIRST_PERSON = new EnumMap<>(Hand.class);
    private static final Map<PlayerEntity, EnumMap<Hand, MuzzlePose>> WORLD_MUZZLES = new WeakHashMap<>();

    private DemonHunterMuzzleEffects() {
    }

    public static void receive(MinecraftClient client, DemonHunterMuzzleS2C payload) {
        if (client.world == null || client.player == null
                || !(client.world.getEntityById(payload.shooterId()) instanceof PlayerEntity shooter)) return;

        Hand hand = payload.hand();
        Arm arm = armFor(shooter, hand);
        if (shooter == client.player && client.options.getPerspective().isFirstPerson()) {
            firstPersonManager(hand).spawn(new HandParticle()
                    .setTexture(FLASH_TEXTURE)
                    .setPos(arm == Arm.LEFT ? -FIRST_PERSON_X : FIRST_PERSON_X, FIRST_PERSON_Y, FIRST_PERSON_Z)
                    .setMaxAge(FLASH_TICKS)
                    .setSize(FLASH_SIZE)
                    .setLight(FLASH_LIGHT, FLASH_LIGHT)
                    .setAlpha(FLASH_ALPHA_START, FLASH_ALPHA_END)
                    .setRenderLayer(WatheRenderLayers::additive));
            return;
        }

        if (shooter.isInvisibleTo(client.player) || !TargetVisibilityApi.canRenderEntity(client.player, shooter)) return;
        var poses = WORLD_MUZZLES.get(shooter);
        MuzzlePose pose = poses == null ? null : poses.get(hand);
        Vec3d position;
        if (pose != null && shooter.age - pose.tick() <= MAX_POSE_AGE_TICKS && pose.arm() == arm) {
            position = pose.position();
        } else {
            // 首次渲染或模型刚被遮住时，仍按发送的开火手给出近似枪口位置。
            Vec3d forward = Vec3d.fromPolar(0, shooter.getYaw());
            Vec3d lateral = new Vec3d(-forward.z, 0, forward.x);
            position = shooter.getEyePos().subtract(0, FALLBACK_DOWN, 0)
                    .add(shooter.getRotationVector().multiply(FALLBACK_FORWARD))
                    .add(lateral.multiply(arm == Arm.RIGHT ? FALLBACK_SIDE : -FALLBACK_SIDE));
        }
        client.world.addParticle(WatheParticles.GUNSHOT, position.x, position.y, position.z, 0, 0, 0);
    }

    public static void renderHeldGun(PlayerEntity player, ItemStack stack, ModelTransformationMode mode,
                                     boolean leftHanded, MatrixStack matrices, VertexConsumerProvider vertices, int light) {
        if (!DemonHunterGunHandler.isGun(stack)) return;
        MinecraftClient client = MinecraftClient.getInstance();
        Arm arm = leftHanded ? Arm.LEFT : Arm.RIGHT;
        Hand hand = arm == player.getMainArm() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        if (mode.isFirstPerson()) {
            HandParticleManager particles = FIRST_PERSON.get(hand);
            if (player == client.player && particles != null) particles.render(matrices, vertices, light);
            return;
        }

        if (mode != ModelTransformationMode.THIRD_PERSON_LEFT_HAND && mode != ModelTransformationMode.THIRD_PERSON_RIGHT_HAND) return;
        // Wathe 自己的缓存只有一个键。这里分手记录矩阵，并且不移动渲染用的原矩阵。
        Vector3f local = matrices.peek().getPositionMatrix().transformPosition(0, THIRD_PERSON_Y, THIRD_PERSON_Z, new Vector3f());
        Vec3d position = client.gameRenderer.getCamera().getPos().add(local.x(), local.y(), local.z());
        WORLD_MUZZLES.computeIfAbsent(player, ignored -> new EnumMap<>(Hand.class))
                .put(hand, new MuzzlePose(position, player.age, arm));
    }

    private static HandParticleManager firstPersonManager(Hand hand) {
        return FIRST_PERSON.computeIfAbsent(hand, ignored -> new HandParticleManager());
    }

    private static Arm armFor(PlayerEntity player, Hand hand) {
        return hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
    }

    public static void tick() {
        FIRST_PERSON.values().forEach(HandParticleManager::tick);
    }

    public static void reset() {
        FIRST_PERSON.clear();
        WORLD_MUZZLES.clear();
    }

    private record MuzzlePose(Vec3d position, int tick, Arm arm) {
    }
}
