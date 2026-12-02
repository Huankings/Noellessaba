package org.agmas.noellesroles.packet.role.wizard;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 左键只请求下一模式，背包按钮只传期望模式。两种入口均由服务端选择实际魔杖。 */
public record WizardModePayload(boolean cycle, int mode) implements CustomPayload {
    public static final Id<WizardModePayload> ID = new Id<>(NoellesRolesCore.id("wizard_mode"));
    public static final PacketCodec<RegistryByteBuf, WizardModePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, WizardModePayload::cycle, PacketCodecs.VAR_INT, WizardModePayload::mode, WizardModePayload::new);

    @Override public Id<WizardModePayload> getId() { return ID; }
}
