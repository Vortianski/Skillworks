package xox.labvorty.skillworks.skill;

@FunctionalInterface
public interface CostProvider {

    int cost(int currentRank);

    default int checkedCost(int currentRank) {
        return Math.max(1, cost(currentRank));
    }

    default int totalCost(int rank) {
        long total = 0;
        for (int currentRank = 0; currentRank < rank; currentRank++) {
            total += checkedCost(currentRank);
            if (total >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }
        return (int) total;
    }

    static CostProvider constant(int amount) {
        return new Constant(amount);
    }

    record Constant(int amount) implements CostProvider {
        public Constant {
            if (amount < 1) {
                throw new IllegalArgumentException("Cost must be positive");
            }
        }

        @Override
        public int cost(int currentRank) {
            return amount;
        }

        @Override
        public int totalCost(int rank) {
            return (int) Math.min(Integer.MAX_VALUE, (long) amount * rank);
        }
    }
}
