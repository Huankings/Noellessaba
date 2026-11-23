package org.agmas.noellesroles.packet.role.demon_hunter;

import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Hand;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 客户端报告点击瞬间选中的实体、开火手及当时持有的武器。 */
public record DemonHunterShotC2S(int targetId, Hand hand, Item weapon) implements CustomPayload {
    public static final Id<DemonHunterShotC2S> ID = new Id<>(NoellesRolesCore.id("demon_hunter_shot"));
    private static final PacketCodec<RegistryByteBuf, Item> ITEM_CODEC = PacketCodecs.registryValue(RegistryKeys.ITEM);
    public static final PacketCodec<RegistryByteBuf, DemonHunterShotC2S> CODEC = PacketCodec.of(
            (value, buf) -> {
                PacketCodecs.VAR_INT.encode(buf, value.targetId());
                buf.writeBoolean(value.hand() == Hand.OFF_HAND);
                ITEM_CODEC.encode(buf, value.weapon());
            },
            buf -> new DemonHunterShotC2S(PacketCodecs.VAR_INT.decode(buf),
                    buf.readBoolean() ? Hand.OFF_HAND : Hand.MAIN_HAND, ITEM_CODEC.decode(buf)));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
