package xox.labvorty.skillworks.requirement;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import xox.labvorty.skillworks.data.TreeData;

import java.util.List;
import java.util.function.BiPredicate;

public record SkillRequirement(Component description, BiPredicate<LivingEntity, TreeData> predicate) {
    public boolean test(LivingEntity entity, TreeData data) {
        return predicate.test(entity, data);
    }

    public static SkillRequirement all(Component description, SkillRequirement... requirements) {
        List<SkillRequirement> entries = List.of(requirements);
        return new SkillRequirement(description, (entity, data) -> entries.stream().allMatch(r -> r.test(entity, data)));
    }

    public static SkillRequirement any(Component description, SkillRequirement... requirements) {
        List<SkillRequirement> entries = List.of(requirements);
        return new SkillRequirement(description, (entity, data) -> entries.stream().anyMatch(r -> r.test(entity, data)));
    }
}
