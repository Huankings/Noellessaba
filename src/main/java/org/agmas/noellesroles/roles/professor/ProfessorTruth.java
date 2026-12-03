package org.agmas.noellesroles.roles.professor;

import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.agmas.noellesroles.roles.timekeeper.TimekeeperPlayerComponent;

/** 吐真读取真实分配的职业，包括中途转职；不把临时控制或伪装当成真实身份。 */
final class ProfessorTruth {
    private ProfessorTruth() {}

    static void reveal(ServerPlayerEntity actor, ServerPlayerEntity target, boolean professor) {
        Role role = GameWorldComponent.KEY.get(target.getWorld()).getAssignedRole(target.getUuid());
        Text roleName = role == null ? Text.translatable("replay.role.unknown") : roleName(role);
        Text announcement = Text.translatable("message.noellesroles.professor.truth", Text.literal(target.getDisplayName().getString()), roleName)
                .withColor(ProfessorConstants.ROLE_COLOR);
        for (ServerPlayerEntity viewer : target.getServerWorld().getPlayers()) {
            if (!TimekeeperPlayerComponent.KEY.get(viewer).isInTimeRift()) viewer.sendMessage(announcement, true);
        }
        if (professor) ProfessorReplay.log(ProfessorReplay.Kind.TRUTH, actor, target.getUuid(), ProfessorReagent.TRUTH);
    }

    private static Text roleName(Role role) {
        Identifier id = role.identifier();
        String key = id.getNamespace().equals("wathe") ? "announcement.title." + id.getPath()
                : "announcement.role." + id.getNamespace() + "." + id.getPath();
        return Text.translatable(key).withColor(role.color() & 0xFFFFFF);
    }
}
