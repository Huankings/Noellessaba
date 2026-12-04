package org.agmas.noellesroles.packet.role.pikachu;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.registry.NoellesRolesCore;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;

import java.util.List;

/** 同一次施法的雷电表现按观察者合包，击杀、着火和药水仍由服务端分别应用。 */
public record PikachuLightningS2C(List<Vec3d> positions) implements CustomPayload {
    public static final Id<PikachuLightningS2C> ID = new Id<>(NoellesRolesCore.id("pikachu_lightning"));
    private static final PacketCodec<RegistryByteBuf, Vec3d> POINT_CODEC = PacketCodec.tuple(
            PacketCodecs.DOUBLE, point -> point.x,
            PacketCodecs.DOUBLE, point -> point.y,
            PacketCodecs.DOUBLE, point -> point.z,
            Vec3d::new);
    public static final PacketCodec<RegistryByteBuf, PikachuLightningS2C> CODEC = POINT_CODEC
            .collect(PacketCodecs.toList(PikachuConstants.MAX_LIGHTNING_POINTS_PER_PACKET))
            .xmap(PikachuLightningS2C::new, PikachuLightningS2C::positions);

    @Override public Id<PikachuLightningS2C> getId() { return ID; }
}
