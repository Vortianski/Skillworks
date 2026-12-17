package xox.labvorty.skillworks.data;

import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.vortylib.platform.AttachmentRegistrar;
import xox.labvorty.vortylib.platform.DataAttachment;

public final class Progression {
    private static DataAttachment<ProgressionData> attachment;

    public static void register() {
        attachment = AttachmentRegistrar.register(SkillworksMod.id("progression"), () -> ProgressionData.EMPTY,
                ProgressionData.CODEC, ProgressionData.STREAM_CODEC, true);
    }

    public static ProgressionData get(LivingEntity entity) {
        return attachment.has(entity) ? attachment.get(entity) : ProgressionData.EMPTY;
    }

    public static void set(LivingEntity entity, ProgressionData data) {
        if (entity.level().isClientSide) throw new IllegalStateException("Server only");
        attachment.set(entity, data);
    }
}
