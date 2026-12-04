package org.agmas.noellesroles.packet.role.pikachu;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 仅请求选择技能，费用、冷却和作用范围均由服务端读取。 */
public record PikachuSelectSkillC2S(int skill) implements CustomPayload {
    public static final Id<PikachuSelectSkillC2S> ID = new Id<>(NoellesRolesCore.id("pikachu_select_skill"));
    public static final PacketCodec<RegistryByteBuf, PikachuSelectSkillC2S> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, PikachuSelectSkillC2S::skill, PikachuSelectSkillC2S::new);

    @Override public Id<PikachuSelectSkillC2S> getId() { return ID; }
}
