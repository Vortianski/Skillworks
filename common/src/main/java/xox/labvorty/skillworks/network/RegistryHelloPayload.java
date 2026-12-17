package xox.labvorty.skillworks.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.skill.SkillRegistry;

public record RegistryHelloPayload(String fingerprint) implements CustomPacketPayload {
    public static final Type<RegistryHelloPayload> TYPE = new Type<>(SkillworksMod.id("registry_hello"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RegistryHelloPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeUtf(payload.fingerprint(), 64),
            buffer -> new RegistryHelloPayload(buffer.readUtf(64))
    );

    public boolean accept() {
        return SkillRegistry.fingerprint().equals(fingerprint);
    }

    @Override
    public Type<RegistryHelloPayload> type() {
        return TYPE;
    }
}
