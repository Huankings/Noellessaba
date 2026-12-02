package org.agmas.noellesroles.client.roles.wizard;

import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.agmas.noellesroles.packet.role.wizard.WizardEffectPayload;
import org.agmas.noellesroles.roles.wizard.WizardConstants;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** 客户端自行采样粒子。服务端只同步起止、各射线段和低频球体校准。 */
public final class WizardVisuals {
    private static final DustParticleEffect ATTACK = dust(WizardConstants.ATTACK_COLOR);
    private static final DustParticleEffect HEAL = dust(WizardConstants.HEAL_COLOR);
    private static final DustParticleEffect LINK = dust(WizardConstants.FLOAT_COLOR);
    private static final DustParticleEffect DISARM = dust(WizardConstants.DISARM_COLOR);
    private static final DustParticleEffect EXORCISE = dust(WizardConstants.EXORCISE_COLOR);
    private static final List<VisibleEffect> HEALS = new ArrayList<>();
    private static final Map<Integer, VisibleEffect> SPHERES = new HashMap<>();
    private static ClientWorld world;
    private static VisibleEffect floatLink;

    private WizardVisuals() {}

    public static void receive(MinecraftClient client, WizardEffectPayload payload) {
        if (client.world == null) return;
        changeWorld(client.world);
        switch (payload.kind()) {
            case RESET -> reset();
            case BEAM -> drawLine(client.world, ATTACK, payload.start(), payload.end());
            case HEAL -> HEALS.add(new VisibleEffect(payload));
            case FLOAT -> floatLink = payload.duration() > 0 ? new VisibleEffect(payload) : null;
            case DISARM -> drawFan(client.world, payload.start(), payload.end());
            case EXORCISE -> {
                if (payload.duration() > 0) SPHERES.put(payload.caster(), new VisibleEffect(payload));
                else SPHERES.remove(payload.caster());
            }
        }
    }

    public static void tick(MinecraftClient client) {
        changeWorld(client.world);
        if (world == null) return;
        if (GameWorldComponent.KEY.get(world).getGameStatus() != GameWorldComponent.GameStatus.ACTIVE) {
            reset();
            return;
        }
        for (Iterator<VisibleEffect> it = HEALS.iterator(); it.hasNext(); ) {
            VisibleEffect effect = it.next();
            heal(world, effect.payload.start());
            if (++effect.elapsed >= effect.payload.duration()) it.remove();
        }
        for (Iterator<VisibleEffect> it = SPHERES.values().iterator(); it.hasNext(); ) {
            VisibleEffect effect = it.next();
            Entity caster = world.getEntityById(effect.payload.caster());
            if (caster != null) sphere(world, caster.getBoundingBox().getCenter(), effect.payload.elapsed() + effect.elapsed);
            if (++effect.elapsed >= effect.payload.duration()) it.remove();
        }
        if (floatLink != null && client.player != null) {
            Entity target = world.getEntityById(floatLink.payload.target());
            if (target != null) drawLine(world, LINK, client.player.getEyePos(), target.getBoundingBox().getCenter());
            if (++floatLink.elapsed >= floatLink.payload.duration()) floatLink = null;
        }
    }

    private static void changeWorld(ClientWorld currentWorld) {
        if (world != currentWorld) {
            reset();
            world = currentWorld;
        }
    }

    public static void reset() {
        HEALS.clear();
        SPHERES.clear();
        floatLink = null;
    }

    private static void drawLine(ClientWorld world, DustParticleEffect dust, Vec3d start, Vec3d end) {
        int count = Math.max(1, (int) Math.ceil(start.distanceTo(end) / WizardConstants.PARTICLE_STEP));
        for (int i = 0; i <= count; i++) particle(world, dust, start.lerp(end, i / (double) count));
    }

    private static void drawFan(ClientWorld world, Vec3d start, Vec3d direction) {
        double half = Math.toRadians(WizardConstants.DISARM_ANGLE / 2);
        int rays = WizardConstants.DISARM_PARTICLE_SIDE_RAYS;
        for (int i = -rays; i <= rays; i++) {
            Vec3d aim = direction.rotateY((float) (half * i / rays));
            Vec3d end = start.add(aim.multiply(WizardConstants.DISARM_RANGE));
            var hit = world.raycast(new net.minecraft.world.RaycastContext(start, end,
                    net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE,
                    MinecraftClient.getInstance().player));
            drawLine(world, DISARM, start, hit.getPos());
        }
    }

    private static void heal(ClientWorld world, Vec3d center) {
        Random random = world.getRandom();
        for (int i = 0; i < WizardConstants.HEAL_PARTICLES; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double radius = Math.sqrt(random.nextDouble()) * WizardConstants.HEAL_RADIUS;
            particle(world, HEAL, center.add(Math.cos(angle) * radius, random.nextDouble(), Math.sin(angle) * radius));
        }
    }

    private static void sphere(ClientWorld world, Vec3d center, int elapsed) {
        double radius = WizardConstants.EXORCISE_RADIUS * Math.min(1.0, elapsed / (double) WizardConstants.EXORCISE_EXPAND);
        Random random = world.getRandom();
        for (int i = 0; i < WizardConstants.SPHERE_PARTICLES; i++) {
            double y = random.nextDouble() * 2.0 - 1.0;
            double angle = random.nextDouble() * Math.TAU;
            double horizontal = Math.sqrt(1.0 - y * y);
            particle(world, EXORCISE, center.add(Math.cos(angle) * horizontal * radius, y * radius, Math.sin(angle) * horizontal * radius));
        }
    }

    private static DustParticleEffect dust(int rgb) {
        return new DustParticleEffect(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 1.0F);
    }

    private static void particle(ClientWorld world, DustParticleEffect dust, Vec3d pos) {
        world.addParticle(dust, pos.x, pos.y, pos.z, 0.0, 0.0, 0.0);
    }

    private static final class VisibleEffect {
        final WizardEffectPayload payload;
        int elapsed;

        VisibleEffect(WizardEffectPayload payload) { this.payload = payload; }
    }
}
