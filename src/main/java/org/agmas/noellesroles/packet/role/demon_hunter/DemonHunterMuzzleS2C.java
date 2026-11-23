package org.agmas.noellesroles.packet.role.demon_hunter;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Hand;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 服务器确认开火后同步射手的实体编号与实际开火手。 */
public record DemonHunterMuzzleS2C(int shooterId, Hand hand) implements CustomPayload {
    public static final Id<DemonHunterMuzzleS2C> ID = new Id<>(NoellesRolesCore.id("demon_hunter_muzzle"));
    public static final PacketCodec<RegistryByteBuf, DemonHunterMuzzleS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                PacketCodecs.VAR_INT.encode(buf, value.shooterId());
                buf.writeBoolean(value.hand() == Hand.OFF_HAND);
            },
            buf -> new DemonHunterMuzzleS2C(PacketCodecs.VAR_INT.decode(buf),
                    buf.readBoolean() ? Hand.OFF_HAND : Hand.MAIN_HAND));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
