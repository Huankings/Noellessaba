package org.agmas.noellesroles.packet.role.medium;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import org.agmas.noellesroles.roles.medium.MediumPhase;
import java.util.UUID;

/** 只给当事人发送阶段、倒计时和名字。接管提示由客户端拼入自己实际绑定的键名。 */
public record MediumStateS2C(MediumPhase phase, UUID session, boolean medium, UUID selection,
                             String selectedName, String otherName, int ticks) implements CustomPayload {
    public static final Id<MediumStateS2C> ID = new Id<>(NoellesRolesCore.id("medium_state"));
    public static final PacketCodec<RegistryByteBuf, MediumStateS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeEnumConstant(value.phase);
                buf.writeNullable(value.session, (out, id) -> out.writeUuid(id));
                buf.writeBoolean(value.medium);
                buf.writeNullable(value.selection, (out, id) -> out.writeUuid(id));
                buf.writeString(value.selectedName, MediumConstants.MAX_NAME_LENGTH);
                buf.writeString(value.otherName, MediumConstants.MAX_NAME_LENGTH);
                buf.writeVarInt(value.ticks);
            }, buf -> new MediumStateS2C(buf.readEnumConstant(MediumPhase.class), buf.readNullable(in -> in.readUuid()),
                    buf.readBoolean(), buf.readNullable(in -> in.readUuid()), buf.readString(MediumConstants.MAX_NAME_LENGTH),
                    buf.readString(MediumConstants.MAX_NAME_LENGTH), buf.readVarInt()));
    @Override public Id<MediumStateS2C> getId() { return ID; }
}
