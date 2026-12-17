package xox.labvorty.skillworks.data;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public record ProgressionData(Map<ResourceLocation, TreeData> trees) {
    public static final Codec<ProgressionData> CODEC = Codec.unboundedMap(ResourceLocation.CODEC, TreeData.CODEC).xmap(ProgressionData::new, ProgressionData::trees);
    public static final StreamCodec<RegistryFriendlyByteBuf, ProgressionData> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);
    public static final ProgressionData EMPTY = new ProgressionData(Map.of());

    public ProgressionData {
        trees = Map.copyOf(trees);
    }

    public TreeData tree(ResourceLocation id) {
        return trees.getOrDefault(id, TreeData.EMPTY);
    }

    public ProgressionData withTree(ResourceLocation id, TreeData tree) {
        Map<ResourceLocation, TreeData> copy = new HashMap<>(trees);
        copy.put(id, tree);
        return new ProgressionData(copy);
    }
}
