package org.agmas.noellesroles.packet.role.medium;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 名单只发给灵媒，保留离线参局者的资料，且不发送死活或职业信息。 */
public record MediumRosterS2C(List<Entry> players) implements CustomPayload {
    public record Entry(UUID id, String name) {}
    public static final Id<MediumRosterS2C> ID = new Id<>(NoellesRolesCore.id("medium_roster"));
    public static final PacketCodec<RegistryByteBuf, MediumRosterS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeVarInt(value.players.size());
                for (Entry entry : value.players) {
                    buf.writeUuid(entry.id);
                    buf.writeString(entry.name, MediumConstants.MAX_NAME_LENGTH);
                }
            }, buf -> {
                int size = buf.readVarInt();
                if (size < 0 || size > MediumConstants.MAX_ROSTER_SIZE) throw new IllegalArgumentException("Invalid medium roster size");
                List<Entry> players = new ArrayList<>(size);
                for (int i = 0; i < size; i++) players.add(new Entry(buf.readUuid(), buf.readString(MediumConstants.MAX_NAME_LENGTH)));
                return new MediumRosterS2C(List.copyOf(players));
            });
    @Override public Id<MediumRosterS2C> getId() { return ID; }
}
