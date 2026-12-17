package xox.labvorty.skillworks.level;

public record LevelingDefinition(Type type, long baseExperience, double growth, double power) implements LevelingProvider {
    public LevelingDefinition {
        if (type == null || baseExperience < 1 || !Double.isFinite(growth)
                || !Double.isFinite(power) || power <= 0 || growth < 0
                || (type == Type.EXPONENTIAL && growth < 1)) {
            throw new IllegalArgumentException("Invalid leveling definition");
        }
    }

    public static LevelingDefinition linear(long base, double growth) {
        return new LevelingDefinition(Type.LINEAR, base, growth, 1);
    }

    public static LevelingDefinition polynomial(long base, double growth, double power) {
        return new LevelingDefinition(Type.POLYNOMIAL, base, growth, power);
    }

    public static LevelingDefinition exponential(long base, double multiplier) {
        return new LevelingDefinition(Type.EXPONENTIAL, base, multiplier, 1);
    }

    @Override
    public long requiredExperience(int level) {
        int n = Math.max(1, level) - 1;
        if (n == 0 || (type == Type.EXPONENTIAL && growth == 1) || (type != Type.EXPONENTIAL && growth == 0)) {
            return baseExperience;
        }

        double value = switch (type) {
            case LINEAR -> baseExperience + growth * n;
            case POLYNOMIAL -> baseExperience + growth * Math.pow(n, power);
            case EXPONENTIAL -> baseExperience * Math.pow(growth, n);
        };

        return Math.max(1L, (long) Math.ceil(value));
    }

    public enum Type {
        LINEAR, POLYNOMIAL, EXPONENTIAL
    }
}
