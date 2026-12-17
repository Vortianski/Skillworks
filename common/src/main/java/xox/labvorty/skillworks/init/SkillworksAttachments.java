package xox.labvorty.skillworks.init;

import xox.labvorty.skillworks.SkillworksMod;
import xox.labvorty.skillworks.data.ProgressionData;
import xox.labvorty.vortylib.platform.AttachmentRegistrar;
import xox.labvorty.vortylib.platform.DataAttachment;

public final class SkillworksAttachments {
    public static final DataAttachment<ProgressionData> PROGRESSION = AttachmentRegistrar.register(
            SkillworksMod.id("progression"),
            () -> ProgressionData.EMPTY,
            ProgressionData.CODEC,
            ProgressionData.STREAM_CODEC,
            true
    );

    public static void register() {}
}
