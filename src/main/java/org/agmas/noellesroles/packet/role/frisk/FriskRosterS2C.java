package org.agmas.noellesroles.packet.role.frisk;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.frisk.FriskConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 名单只发给Frisk，保留离线参局者的资料，且不发送死活或职业信息。 */
public record FriskRosterS2C(List<Entry> players) implements CustomPayload {
    public record Entry(UUID id, String name) {}
    public static final Id<FriskRosterS2C> ID = new Id<>(NoellesRolesCore.id("frisk_roster"));
    public static final PacketCodec<RegistryByteBuf, FriskRosterS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeVarInt(value.players.size());
                for (Entry entry : value.players) {
                    buf.writeUuid(entry.id);
                    buf.writeString(entry.name, FriskConstants.MAX_NAME_LENGTH);
                }
            }, buf -> {
                int size = buf.readVarInt();
                if (size < 0 || size > FriskConstants.MAX_ROSTER_SIZE) throw new IllegalArgumentException("Invalid frisk roster size");
                List<Entry> players = new ArrayList<>(size);
                for (int i = 0; i < size; i++) players.add(new Entry(buf.readUuid(), buf.readString(FriskConstants.MAX_NAME_LENGTH)));
                return new FriskRosterS2C(List.copyOf(players));
            });
    @Override public Id<FriskRosterS2C> getId() { return ID; }
}
