package xox.labvorty.skillworks.level;

@FunctionalInterface
public interface LevelingProvider {
    long requiredExperience(int level);

    default long checkedExperience(int level) {
        return Math.max(1L, requiredExperience(level));
    }

    static LevelingProvider linear(long base, double growth) {
        return LevelingDefinition.linear(base, growth);
    }

    static LevelingProvider polynomial(long base, double growth, double power) {
        return LevelingDefinition.polynomial(base, growth, power);
    }

    static LevelingProvider exponential(long base, double multiplier) {
        return LevelingDefinition.exponential(base, multiplier);
    }
}
