package xox.labvorty.skillworks.level;

public final class LevelProgression {
    private static final int MAX_STEPS = 10_000;

    public static Result advance(LevelingProvider definition, int level, long experience, int maxLevel) {
        if (level < 1 || maxLevel < 1 || experience < 0) {
            throw new IllegalArgumentException("Invalid progression");
        }

        if (level >= maxLevel) {
            return new Result(level, 0, false);
        }

        if (definition instanceof LevelingDefinition curve
                && ((curve.type() == LevelingDefinition.Type.EXPONENTIAL && curve.growth() == 1)
                || (curve.type() != LevelingDefinition.Type.EXPONENTIAL && curve.growth() == 0))
        ) {
            long cost = definition.checkedExperience(level);
            int gained = (int) Math.min((long) maxLevel - level, experience / cost);
            level += gained;
            experience -= cost * gained;
            return new Result(level, level >= maxLevel ? 0 : experience, false);
        }

        int steps = 0;
        while (level < maxLevel && steps < MAX_STEPS) {
            long required = definition.checkedExperience(level);
            if (experience < required) {
                break;
            }

            experience -= required;
            level++;
            steps++;
        }

        if (level >= maxLevel) {
            return new Result(level, 0, false);
        }

        return new Result(level, experience, experience >= definition.checkedExperience(level));
    }

    public record Result(int level, long experience, boolean pending) {}
}
