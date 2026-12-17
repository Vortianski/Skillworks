package xox.labvorty.skillworks.skill;

@FunctionalInterface
public interface RefundProvider {
    int refund(int purchasedFromRank, int upgradeCost);

    default int checkedRefund(int purchasedFromRank, CostProvider cost) {
        return Math.max(0, refund(purchasedFromRank, cost.checkedCost(purchasedFromRank)));
    }

    default int totalRefund(int rank, CostProvider cost) {
        long total = 0;
        for (int previousRank = 0; previousRank < rank; previousRank++) {
            total += checkedRefund(previousRank, cost);
            if (total >= Integer.MAX_VALUE) {
                return Integer.MAX_VALUE;
            }
        }
        return (int) total;
    }

    enum Standard implements RefundProvider {
        FULL,
        NONE;

        @Override
        public int refund(int purchasedFromRank, int upgradeCost) {
            return this == FULL ? upgradeCost : 0;
        }

        @Override
        public int totalRefund(int rank, CostProvider cost) {
            return this == FULL ? cost.totalCost(rank) : 0;
        }
    }
}
