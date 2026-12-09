package alogrithm;

import java.util.List;

/**
 * Represents a periodic high-utility episode (PHUE).
 * Stores the episode structure, its total utility, and its periodicity information.
 */
public class PeriodicHighUtilityEpisode {
    // The episode, represented as a list of simultaneous event sets (itemsets)
    private final List<int[]> events;

    // The total utility of the episode
    private final int utility;

    // The minimum period of the episode
    private final int minPeriod;

    // The maximum period of the episode
    private final int maxPeriod;

    // The average period of the episode
    private final double avgPeriod;

    /**
     * Constructor.
     *
     * @param events    the episode (list of itemsets)
     * @param utility   the utility of the episode
     * @param minPeriod the minimum period
     * @param maxPeriod the maximum period
     * @param avgPeriod the average period
     */
    public PeriodicHighUtilityEpisode(List<int[]> events, int utility,
                                      int minPeriod, int maxPeriod, double avgPeriod) {
        this.events = events;
        this.utility = utility;
        this.minPeriod = minPeriod;
        this.maxPeriod = maxPeriod;
        this.avgPeriod = avgPeriod;
    }

    /**
     * Get the episode (list of itemsets)
     */
    public List<int[]> getEvents() {
        return this.events;
    }

    /**
     * Get the total utility of the episode
     */
    public int getUtility() {
        return this.utility;
    }

    /**
     * Get the minimum period
     */
    public int getMinPeriod() {
        return this.minPeriod;
    }

    /**
     * Get the maximum period
     */
    public int getMaxPeriod() {
        return this.maxPeriod;
    }

    /**
     * Get the average period
     */
    public double getAvgPeriod() {
        return this.avgPeriod;
    }

    /**
     * Get the size of the episode (number of itemsets)
     */
    public int getSize() {
        return this.events.size();
    }

    /**
     * Format the episode as a string for output.
     * Format: each itemset is followed by "-1", then "#UTIL", "#MIN_PER", "#MAX_PER", "#AVG_PER".
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int[] itemset : this.events) {
            for (int e : itemset) {
                sb.append(e).append(' ');
            }
            sb.append("-1 ");
        }
        sb.append("#UTIL: ").append(this.utility);
        sb.append(" #MIN_PER: ").append(this.minPeriod);
        sb.append(" #MAX_PER: ").append(this.maxPeriod);
        sb.append(" #AVG_PER: ").append(String.format("%.2f", this.avgPeriod));
        return sb.toString();
    }
}