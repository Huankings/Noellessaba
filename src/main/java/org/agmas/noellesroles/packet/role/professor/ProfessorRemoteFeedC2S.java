package org.agmas.noellesroles.packet.role.professor;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;

import java.util.UUID;

/** 只传选中的目标和试剂稳定 ID，服务端自行读取库存与冷却。 */
public record ProfessorRemoteFeedC2S(UUID target, String reagent) implements CustomPayload {
    public static final Id<ProfessorRemoteFeedC2S> ID = new Id<>(NoellesRolesCore.id("professor_remote_feed"));
    public static final PacketCodec<RegistryByteBuf, ProfessorRemoteFeedC2S> CODEC =
            CustomPayload.codecOf(ProfessorRemoteFeedC2S::write, ProfessorRemoteFeedC2S::read);

    private static ProfessorRemoteFeedC2S read(RegistryByteBuf buffer) {
        return new ProfessorRemoteFeedC2S(buffer.readUuid(), buffer.readString(64));
    }

    private void write(RegistryByteBuf buffer) {
        buffer.writeUuid(target);
        buffer.writeString(reagent, 64);
    }

    @Override
    public Id<ProfessorRemoteFeedC2S> getId() {
        return ID;
    }
}
