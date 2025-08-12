package algorithms;

import java.util.Arrays;

public class VogelApproximationMethod {

    private final int m; // number of suppliers (rows)
    private final int n; // number of consumers (columns)

    private final int[] supply;
    private final int[] demand;
    private final int[][] cost;

    private final int[][] allocation;

    public VogelApproximationMethod(int[][] cost, int[] supply, int[] demand) {
        this.m = supply.length;
        this.n = demand.length;
        this.cost = cost;
        this.supply = Arrays.copyOf(supply, m);
        this.demand = Arrays.copyOf(demand, n);
        this.allocation = new int[m][n];
    }

    public void solve() {
        boolean[] rowDone = new boolean[m];
        boolean[] colDone = new boolean[n];
        int remainingRows = m;
        int remainingCols = n;

        while (remainingRows > 0 && remainingCols > 0) {
            // Step 1: Calculate penalties for rows and columns
            int[] rowPenalty = calculatePenalties(cost, rowDone, colDone, true);
            int[] colPenalty = calculatePenalties(cost, rowDone, colDone, false);

            // Step 2: Find max penalty
            int maxRowPenalty = maxPenalty(rowPenalty, rowDone);
            int maxColPenalty = maxPenalty(colPenalty, colDone);

            boolean isRow = maxRowPenalty >= maxColPenalty;

            int index = isRow ? indexOfMaxPenalty(rowPenalty, rowDone) : indexOfMaxPenalty(colPenalty, colDone);

            // Step 3: Find minimum cost in the selected row or column
            int minCostIndex = -1;
            int minCost = Integer.MAX_VALUE;

            if (isRow) {
                int r = index;
                for (int c = 0; c < n; c++) {
                    if (!colDone[c] && cost[r][c] < minCost) {
                        minCost = cost[r][c];
                        minCostIndex = c;
                    }
                }
            } else {
                int c = index;
                for (int r = 0; r < m; r++) {
                    if (!rowDone[r] && cost[r][c] < minCost) {
                        minCost = cost[r][c];
                        minCostIndex = r;
                    }
                }
            }

            // Step 4: Allocate as much as possible
            int allocationAmount;
            if (isRow) {
                int r = index;
                int c = minCostIndex;
                allocationAmount = Math.min(supply[r], demand[c]);
                allocation[r][c] = allocationAmount;
                supply[r] -= allocationAmount;
                demand[c] -= allocationAmount;

                if (supply[r] == 0) {
                    rowDone[r] = true;
                    remainingRows--;
                }
                if (demand[c] == 0) {
                    colDone[c] = true;
                    remainingCols--;
                }
            } else {
                int c = index;
                int r = minCostIndex;
                allocationAmount = Math.min(supply[r], demand[c]);
                allocation[r][c] = allocationAmount;
                supply[r] -= allocationAmount;
                demand[c] -= allocationAmount;

                if (supply[r] == 0) {
                    rowDone[r] = true;
                    remainingRows--;
                }
                if (demand[c] == 0) {
                    colDone[c] = true;
                    remainingCols--;
                }
            }
        }
    }

    private int[] calculatePenalties(int[][] cost, boolean[] rowDone, boolean[] colDone, boolean isRow) {
        int size = isRow ? m : n;
        int[] penalties = new int[size];

        for (int i = 0; i < size; i++) {
            if ((isRow && rowDone[i]) || (!isRow && colDone[i])) {
                penalties[i] = -1; // done, skip
                continue;
            }
            int firstMin = Integer.MAX_VALUE;
            int secondMin = Integer.MAX_VALUE;

            for (int j = 0; j < (isRow ? n : m); j++) {
                int costVal = isRow ? cost[i][j] : cost[j][i];
                if ((!isRow && rowDone[j]) || (isRow && colDone[j])) continue;

                if (costVal < firstMin) {
                    secondMin = firstMin;
                    firstMin = costVal;
                } else if (costVal < secondMin) {
                    secondMin = costVal;
                }
            }

            penalties[i] = secondMin == Integer.MAX_VALUE ? firstMin : secondMin - firstMin;
        }
        return penalties;
    }

    private int maxPenalty(int[] penalties, boolean[] done) {
        int max = -1;
        for (int i = 0; i < penalties.length; i++) {
            if (!done[i] && penalties[i] > max) max = penalties[i];
        }
        return max;
    }

    private int indexOfMaxPenalty(int[] penalties, boolean[] done) {
        int max = -1;
        int index = -1;
        for (int i = 0; i < penalties.length; i++) {
            if (!done[i] && penalties[i] > max) {
                max = penalties[i];
                index = i;
            }
        }
        return index;
    }

    public int[][] getAllocation() {
        return allocation;
    }

    public int getTotalCost() {
        int total = 0;
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                total += allocation[i][j] * cost[i][j];
            }
        }
        return total;
    }
}
