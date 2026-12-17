package xox.labvorty.skillworks.skill;

import net.minecraft.resources.ResourceLocation;
import xox.labvorty.skillworks.data.TreeData;

import java.util.Objects;

public record SkillConnection(ResourceLocation target, Type type, int level, ResourceLocation texture) {
    public SkillConnection {
        Objects.requireNonNull(target);
        Objects.requireNonNull(type);
        if (type == Type.REQUIRED_LEVEL && level < 1) {
            throw new IllegalArgumentException("Invalid required level");
        }
    }

    public SkillConnection(ResourceLocation target, Type type, int level) {
        this(target, type, level, null);
    }

    public SkillConnection texture(ResourceLocation texture) {
        return new SkillConnection(target, type, level, Objects.requireNonNull(texture));
    }

    public static SkillConnection unlocked(ResourceLocation id) {
        return new SkillConnection(id, Type.UNLOCKED, 1);
    }

    public static SkillConnection visual(ResourceLocation id) {
        return new SkillConnection(id, Type.VISUAL, 0);
    }

    public static SkillConnection requiredLevel(ResourceLocation id, int level) {
        return new SkillConnection(id, Type.REQUIRED_LEVEL, level);
    }

    public static SkillConnection notLeveled(ResourceLocation id) {
        return new SkillConnection(id, Type.NOT_LEVELED, 0);
    }

    public boolean test(TreeData data) {
        int current = data.skillLevel(target);
        return switch (type) {
            case VISUAL -> true;
            case UNLOCKED -> current > 0;
            case REQUIRED_LEVEL -> current >= level;
            case NOT_LEVELED -> current == 0;
        };
    }

    public enum Type {
        VISUAL, UNLOCKED, REQUIRED_LEVEL, NOT_LEVELED
    }
}
