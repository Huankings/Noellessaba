package org.agmas.noellesroles.packet.role.medium;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.medium.MediumPhase;
import java.util.UUID;

/** 公开同步仅包含已接受的配对，用于局内外观、目标过滤和权限解析。 */
public record MediumAppearanceS2C(UUID session, UUID medium, UUID soul, MediumPhase phase) implements CustomPayload {
    public static final Id<MediumAppearanceS2C> ID = new Id<>(NoellesRolesCore.id("medium_appearance"));
    public static final PacketCodec<RegistryByteBuf, MediumAppearanceS2C> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeUuid(value.session);
                buf.writeUuid(value.medium);
                buf.writeUuid(value.soul);
                buf.writeEnumConstant(value.phase);
            }, buf -> new MediumAppearanceS2C(buf.readUuid(), buf.readUuid(), buf.readUuid(), buf.readEnumConstant(MediumPhase.class)));
    @Override public Id<MediumAppearanceS2C> getId() { return ID; }
}
