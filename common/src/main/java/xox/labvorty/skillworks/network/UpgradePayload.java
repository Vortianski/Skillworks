package xox.labvorty.skillworks.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.data.SkillManager;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillRegistry;

public record UpgradePayload(ResourceLocation skillId, boolean downgrade) implements CustomPacketPayload {
    public static final Type<UpgradePayload> TYPE = new Type<>(SkillworksMod.id("upgrade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, UpgradePayload> CODEC = StreamCodec.of(
            (buf, payload) -> {
        buf.writeResourceLocation(payload.skillId());
        buf.writeBoolean(payload.downgrade());
    },
            buf -> new UpgradePayload(buf.readResourceLocation(), buf.readBoolean()));

    @Override
    public Type<UpgradePayload> type() {
        return TYPE;
    }

    public boolean handle(ServerPlayer player) {
        Skill skill = SkillRegistry.skill(skillId);
        if (skill == null || player.isSpectator() || !SkillworksSession.ready(player)) {
            return false;
        }
        return downgrade ? SkillManager.downgrade(player, skill) : SkillManager.upgrade(player, skill);
    }
}
