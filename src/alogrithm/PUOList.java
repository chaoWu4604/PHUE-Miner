package alogrithm;

import java.util.ArrayList;
import java.util.List;

/**
 * Maintains the occurrence-level utility and periodicity information for a candidate episode.
 */
public class PUOList {
    private List<Integer> startPoints;
    private List<Integer> endPoints;
    private List<Integer> utilityList;
    private int minPeriod;
    private int maxPeriod;
    private double avgPeriod;

    public PUOList() {
        this.startPoints = new ArrayList<>();
        this.endPoints = new ArrayList<>();
        this.utilityList = new ArrayList<>();
        this.minPeriod = Integer.MAX_VALUE;
        this.maxPeriod = 0;
        this.avgPeriod = 0.0;
    }

    public PUOList(List<Integer> startPoints, List<Integer> endPoints, List<Integer> utilityList) {
        this.startPoints = new ArrayList<>(startPoints);
        this.endPoints = new ArrayList<>(endPoints);
        this.utilityList = new ArrayList<>(utilityList);
        this.minPeriod = Integer.MAX_VALUE;
        this.maxPeriod = 0;
        this.avgPeriod = 0.0;
    }

    public void add(int tid, int utility) {
        startPoints.add(tid);
        endPoints.add(tid);
        utilityList.add(utility);
    }

    public void addSimult(int startPoint, int endPoint, int utility) {
        startPoints.add(startPoint);
        endPoints.add(endPoint);
        utilityList.add(utility);
    }

    public void addSerial(int startPoint, int endPoint, int utility) {
        startPoints.add(startPoint);
        endPoints.add(endPoint);
        utilityList.add(utility);
    }

    public List<Integer> getStartPoints() { return startPoints; }
    public List<Integer> getEndPoints() { return endPoints; }
    public List<Integer> getUtilityList() { return utilityList; }
    public int size() { return startPoints.size(); }

    public int getMinPeriod() { return minPeriod; }
    public int getMaxPeriod() { return maxPeriod; }
    public double getAvgPeriod() { return avgPeriod; }

    /**
     * Updates the periodicity statistics based on the current minimal occurrences.
     * Should be called after the occurrence list is finalized for a candidate.
     */
    public void updatePeriodicity(int largestTID) {
        if (startPoints.isEmpty()) {
            this.minPeriod = Integer.MAX_VALUE;
            this.maxPeriod = 0;
            this.avgPeriod = 0.0;
            return;
        }
        // Use minimal occurrences (deduplicated by start time)
        List<Integer> moStarts = new ArrayList<>();
        int lastStart = -1;
        for (int i = 0; i < startPoints.size(); i++) {
            int s = startPoints.get(i);
            if (s != lastStart) {
                moStarts.add(s);
                lastStart = s;
            }
        }
        int n = moStarts.size();
        int[] periods = new int[n + 1];
        periods[0] = moStarts.get(0);
        for (int i = 1; i < n; i++) {
            periods[i] = moStarts.get(i) - moStarts.get(i - 1);
        }
        periods[n] = largestTID - moStarts.get(n - 1);

        int minP = Integer.MAX_VALUE;
        for (int i = 1; i < n; i++) {
            if (periods[i] < minP) minP = periods[i];
        }
        int maxP = 0;
        for (int p : periods) if (p > maxP) maxP = p;
        double sumP = 0;
        for (int p : periods) sumP += p;

        this.minPeriod = (n > 1) ? minP : Integer.MAX_VALUE;
        this.maxPeriod = maxP;
        this.avgPeriod = sumP / periods.length;
    }

    @Override
    public String toString() {
        return String.format("PUMoList{size=%d, minPer=%d, maxPer=%d, avgPer=%.2f}",
                size(), minPeriod, maxPeriod, avgPeriod);
    }
}