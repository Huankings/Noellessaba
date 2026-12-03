package org.agmas.noellesroles.client.roles.professor;

import dev.doctor4t.wathe.api.tray.TrayParticleRegistry;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.particle.ParticleTypes;
import org.agmas.noellesroles.registry.NoellesEventIds;
import org.agmas.noellesroles.registry.NoellesRoleRegistry;
import org.agmas.noellesroles.roles.professor.ProfessorConstants;
import org.agmas.noellesroles.roles.professor.ProfessorFeeding;

/** 教授单独读托盘效果 ID；独立 provider ID 允许同房间的酒保继续显示自己的粒子。 */
public final class ProfessorTrayParticleHandler {
    private ProfessorTrayParticleHandler() {}

    public static void init() {
        TrayParticleRegistry.registerProvider("noellesroles:professor_defense_vial", ProfessorConstants.TRAY_PARTICLE_PRIORITY, context -> {
            if (!NoellesEventIds.DEFENSE_TRAY_EFFECT.toString().equals(context.plate().getTrayEffect())
                    || !ProfessorFeeding.canUseRemote(context.viewer())) return false;

            if (context.world().getRandom().nextBetween(0, ProfessorConstants.TRAY_PARTICLE_ROLL_MAX)
                    >= ProfessorConstants.TRAY_PARTICLE_ROLL_THRESHOLD) {
                double center = ProfessorConstants.TRAY_PARTICLE_CENTER;
                context.world().addParticle(ParticleTypes.HAPPY_VILLAGER, context.pos().getX() + center,
                        context.pos().getY() + center, context.pos().getZ() + center,
                        0.0, ProfessorConstants.TRAY_PARTICLE_SPEED, 0.0);
            }
            return true;
        });
    }
}
