package xox.labvorty.skillworks.level;

@FunctionalInterface
public interface PointProvider {

    int points(int reachedLevel);

    default int grant(int previousLevel, int reachedLevel, int balance) {
        long total = balance;
        for (long level = (long) previousLevel + 1; level <= reachedLevel; level++) {
            total += Math.max(0, points((int) level));
            if (total >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }

        return (int) total;
    }

    static PointProvider constant(int amount) {
        return new Constant(amount);
    }

    record Constant(int amount) implements PointProvider {
        public Constant {
            if (amount < 0) {
                throw new IllegalArgumentException("Negative point grant");
            }
        }

        @Override
        public int points(int reachedLevel) {
            return amount;
        }

        @Override
        public int grant(int previousLevel, int reachedLevel, int balance) {
            return (int) Math.min(Integer.MAX_VALUE, balance + (long) amount * (reachedLevel - previousLevel));
        }
    }
}
