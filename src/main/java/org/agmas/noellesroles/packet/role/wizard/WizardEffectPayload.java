package org.agmas.noellesroles.packet.role.wizard;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.Vec3d;
import org.agmas.noellesroles.registry.NoellesRolesCore;

/** 只同步客户端粒子所需的位置、实体追踪 ID 与剩余时间。 */
public record WizardEffectPayload(Kind kind, int caster, int target, int elapsed, int duration,
                                  Vec3d start, Vec3d end) implements CustomPayload {
    public static final Id<WizardEffectPayload> ID = new Id<>(NoellesRolesCore.id("wizard_effect"));
    public static final PacketCodec<RegistryByteBuf, WizardEffectPayload> CODEC =
            PacketCodec.of(WizardEffectPayload::encode, WizardEffectPayload::decode);

    public enum Kind { BEAM, HEAL, FLOAT, DISARM, EXORCISE, RESET }

    private static WizardEffectPayload decode(RegistryByteBuf buf) {
        return new WizardEffectPayload(buf.readEnumConstant(Kind.class), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), readVec(buf), readVec(buf));
    }

    private void encode(RegistryByteBuf buf) {
        buf.writeEnumConstant(kind);
        buf.writeVarInt(caster);
        buf.writeVarInt(target);
        buf.writeVarInt(elapsed);
        buf.writeVarInt(duration);
        writeVec(buf, start);
        writeVec(buf, end);
    }

    private static Vec3d readVec(RegistryByteBuf buf) {
        return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private static void writeVec(RegistryByteBuf buf, Vec3d point) {
        buf.writeDouble(point.x);
        buf.writeDouble(point.y);
        buf.writeDouble(point.z);
    }

    @Override public Id<WizardEffectPayload> getId() { return ID; }
}
