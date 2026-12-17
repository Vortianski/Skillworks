package xox.labvorty.skillworks.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import xox.labvorty.skillworks.skill.PointType;

import java.util.HashMap;
import java.util.Map;

public record TreeData(int level, long experience, int skillPoints, int perkPoints, Map<ResourceLocation, Integer> skills) {
    public static final Codec<TreeData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("level").forGetter(TreeData::level),
            Codec.LONG.validate(value -> value >= 0 ? DataResult.success(value) : DataResult.error(() -> "Negative experience")).fieldOf("experience").forGetter(TreeData::experience),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("skill_points").forGetter(TreeData::skillPoints),
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("perk_points").forGetter(TreeData::perkPoints),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.intRange(0, Integer.MAX_VALUE)).fieldOf("skills").forGetter(TreeData::skills)
    ).apply(i, TreeData::new));
    public static final TreeData EMPTY = new TreeData(1, 0, 0, 0, Map.of());

    public TreeData {
        if (level < 1 || experience < 0 || skillPoints < 0 || perkPoints < 0) {
            throw new IllegalArgumentException("Invalid progression data");
        }

        skills = Map.copyOf(skills);
        if (skills.values().stream().anyMatch(rank -> rank < 0)) {
            throw new IllegalArgumentException("Negative skill rank");
        }
    }

    public int skillLevel(ResourceLocation id) {
        return skills.getOrDefault(id, 0);
    }

    public int points(PointType type) {
        return type == PointType.SKILL ? skillPoints : perkPoints;
    }

    public TreeData withPoints(PointType type, int points) {
        return new TreeData(level, experience, type == PointType.SKILL ? points : skillPoints, type == PointType.PERK ? points : perkPoints, skills);
    }

    public TreeData withSkill(ResourceLocation id, int rank) {
        Map<ResourceLocation, Integer> copy = new HashMap<>(skills);
        if (rank == 0) {
            copy.remove(id);
        } else {
            copy.put(id, rank);
        }

        return new TreeData(level, experience, skillPoints, perkPoints, copy);
    }
}
