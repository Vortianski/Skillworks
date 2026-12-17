package xox.labvorty.skillworks;

import net.minecraft.resources.ResourceLocation;
import xox.labvorty.skillworks.init.SkillworksAttachments;

public final class SkillworksMod {
    public static final String MOD_ID = "skillworks";

    public static void init() {
        SkillworksAttachments.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
