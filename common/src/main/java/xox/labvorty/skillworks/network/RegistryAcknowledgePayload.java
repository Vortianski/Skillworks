package xox.labvorty.skillworks.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import xox.labvorty.skillworks.SkillworksMod;

public record RegistryAcknowledgePayload(String fingerprint) implements CustomPacketPayload {
    public static final Type<RegistryAcknowledgePayload> TYPE = new Type<>(SkillworksMod.id("registry_ack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RegistryAcknowledgePayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeUtf(payload.fingerprint(), 64),
            buffer -> new RegistryAcknowledgePayload(buffer.readUtf(64)));

    @Override
    public Type<RegistryAcknowledgePayload> type() {
        return TYPE;
    }
}
