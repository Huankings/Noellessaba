package org.agmas.noellesroles.roles.pikachu;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.packet.role.pikachu.PikachuLightningS2C;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class PikachuEffects {
    private PikachuEffects() {}

    /** 避雷针和铜块会响应服务端装饰雷。只向能够追踪相应区块的客户端发送表现，并按收件人合包。 */
    static void lightning(ServerWorld world, List<Vec3d> positions) {
        Map<ServerPlayerEntity, List<Vec3d>> visible = new LinkedHashMap<>();
        for (Vec3d position : positions) {
            for (ServerPlayerEntity viewer : PlayerLookup.tracking(world, BlockPos.ofFloored(position))) {
                visible.computeIfAbsent(viewer, key -> new ArrayList<>()).add(position);
            }
        }
        int packetLimit = PikachuConstants.MAX_LIGHTNING_POINTS_PER_PACKET;
        visible.forEach((viewer, points) -> {
            for (int start = 0; start < points.size(); start += packetLimit) {
                var batch = points.subList(start, Math.min(start + packetLimit, points.size()));
                ServerPlayNetworking.send(viewer, new PikachuLightningS2C(batch));
            }
        });
    }

    static void stun(ServerPlayerEntity caster, ServerPlayerEntity target) {
        Vec3d between = target.getPos().subtract(caster.getPos());
        Vec3d direction = new Vec3d(between.x, 0.0, between.z).normalize();
        if (direction.equals(Vec3d.ZERO)) {
            // 两名玩家完全重叠时取施法者水平朝向，保证仍能产生离开当前位置的动量。
            double yaw = Math.toRadians(caster.getYaw());
            direction = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
        }
        target.addVelocity(direction.x * PikachuConstants.KNOCKBACK_HORIZONTAL, PikachuConstants.KNOCKBACK_VERTICAL,
                direction.z * PikachuConstants.KNOCKBACK_HORIZONTAL);
        target.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(target));

        Potion.NAUSEA.apply(target, PikachuConstants.NAUSEA_DURATION);
        Potion.SLOWNESS.apply(target, PikachuConstants.SLOWNESS_DURATION);
        PikachuPlayerComponent.KEY.get(target).receive(caster, PikachuSkill.STUN, PikachuConstants.STUN_DURATION);
        PikachuReplay.effect(target, caster.getUuid(), PikachuSkill.STUN, false);
    }

    static void seek(ServerPlayerEntity caster, ServerPlayerEntity target) {
        // 原版入口延长目标的着火时间；附近玩家和方块不承受任何原版落雷效果。
        target.setOnFireForTicks(PikachuConstants.SEEK_FIRE_DURATION);
        Potion.GLOW.apply(target, PikachuConstants.SEEK_GLOW_DURATION);
        PikachuPlayerComponent.KEY.get(target).receive(caster, PikachuSkill.SEEK, PikachuConstants.SEEK_GLOW_DURATION);
        PikachuReplay.effect(target, caster.getUuid(), PikachuSkill.SEEK, false);
    }

    static void charge(ServerPlayerEntity caster, ServerPlayerEntity target) {
        Potion.GLOW.apply(target, PikachuConstants.CHARGE_GLOW_DURATION);
        PikachuPlayerComponent.KEY.get(target).receive(caster, PikachuSkill.CHARGE, PikachuConstants.CHARGE_GLOW_DURATION);
    }

    /** 用带环境标记、无粒子、保留图标的原版状态表示职业效果，回溯复制实例后也能识别。 */
    enum Potion {
        NAUSEA(StatusEffects.NAUSEA, PikachuConstants.NAUSEA_AMPLIFIER),
        SLOWNESS(StatusEffects.SLOWNESS, PikachuConstants.SLOWNESS_AMPLIFIER),
        GLOW(StatusEffects.GLOWING, PikachuConstants.GLOW_AMPLIFIER);

        private final RegistryEntry<StatusEffect> effect;
        private final int amplifier;

        Potion(RegistryEntry<StatusEffect> effect, int amplifier) {
            this.effect = effect;
            this.amplifier = amplifier;
        }

        void apply(ServerPlayerEntity target, int ticks) {
            StatusEffectInstance current = target.getStatusEffect(effect);
            if (current != null && (current.isInfinite()
                    || (current.getAmplifier() >= amplifier && current.getDuration() >= ticks))) return;
            target.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier, true, false, true));
        }

        void clear(PlayerEntity target) {
            StatusEffectInstance current = target.getStatusEffect(effect);
            if (current != null && current.getAmplifier() == amplifier && current.isAmbient()
                    && !current.shouldShowParticles() && current.shouldShowIcon()) {
                target.removeStatusEffect(effect);
            }
        }
    }
}
