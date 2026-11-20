package org.agmas.noellesroles.packet.role.medium;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import java.util.UUID;

/** 选择包只交 UUID，能力键包只交会话号。服务端自行决定动作和有效目标。 */
public record MediumActionC2S(UUID selection, UUID session) implements CustomPayload {
    public static final Id<MediumActionC2S> ID = new Id<>(NoellesRolesCore.id("medium_action"));
    public static final PacketCodec<RegistryByteBuf, MediumActionC2S> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeNullable(value.selection, (out, id) -> out.writeUuid(id));
                buf.writeNullable(value.session, (out, id) -> out.writeUuid(id));
            }, buf -> new MediumActionC2S(buf.readNullable(in -> in.readUuid()), buf.readNullable(in -> in.readUuid())));
    @Override public Id<MediumActionC2S> getId() { return ID; }
}
