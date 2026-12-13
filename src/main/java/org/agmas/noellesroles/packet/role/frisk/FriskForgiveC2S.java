package org.agmas.noellesroles.packet.role.frisk;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import java.util.UUID;

/** 客户端仅指定目标，由服务端根据当局名单、真实身份和冷却裁决。 */
public record FriskForgiveC2S(UUID target) implements CustomPayload {
    public static final Id<FriskForgiveC2S> ID = new Id<>(NoellesRolesCore.id("frisk_forgive"));
    public static final PacketCodec<RegistryByteBuf, FriskForgiveC2S> CODEC = PacketCodec.of(
            (request, buf) -> buf.writeUuid(request.target()), buf -> new FriskForgiveC2S(buf.readUuid()));
    @Override public Id<FriskForgiveC2S> getId() { return ID; }
}
