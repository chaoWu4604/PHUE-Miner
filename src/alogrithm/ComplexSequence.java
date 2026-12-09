package alogrithm;

import java.util.*;

/**
 * Represents a complex event sequence where each time point may contain multiple
 * simultaneous events. Supports EPP by implicitly excluding non-periodic events.
 */
public class ComplexSequence {
    // Map from TID to the corresponding time-point data (events, utilities, total utility)
    private Map<Integer, EventsEventsUtilityTotalUtility> mapItemEET;

    // The largest time point (TID) in the sequence
    private int largestTID;

    // Set of events that fail the periodicity constraints (EPP strategy)
    private Set<Integer> nonPeriodicEvents;

    // Whether the EPP implicit exclusion is enabled
    private boolean nonPeriodicEventsEnabled;

    public ComplexSequence() {
        this.mapItemEET = new HashMap<>();
        this.largestTID = 0;
        this.nonPeriodicEvents = new HashSet<>();
        this.nonPeriodicEventsEnabled = false;
    }

    /**
     * Set the set of non-periodic events (EPP strategy)
     */
    public void setNonPeriodicEvents(Set<Integer> events) {
        this.nonPeriodicEvents = (events != null) ? events : new HashSet<>();
    }

    /**
     * Enable or disable the EPP implicit exclusion
     */
    public void setNonPeriodicEventsEnabled(boolean enabled) {
        this.nonPeriodicEventsEnabled = enabled;
    }

    /**
     * Check whether an event is implicitly excluded by EPP (i.e., non-periodic)
     */
    private boolean isNonPeriodic(int event) {
        return this.nonPeriodicEventsEnabled && this.nonPeriodicEvents.contains(event);
    }

    /**
     * Physically delete non-periodic events from every time point.
     * If a time point becomes empty, remove the whole time point.
     *
     * @param nonPeriodicEvents set of non-periodic events
     * @return number of deleted events
     */
    public int physicallyDeleteNonPeriodicEvents(Set<Integer> nonPeriodicEvents) {
        if (nonPeriodicEvents == null || nonPeriodicEvents.isEmpty()) {
            return 0;
        }
        int deletedEventCount = 0;
        int deletedTIDCount = 0;
        Iterator<Map.Entry<Integer, EventsEventsUtilityTotalUtility>> iter =
                this.mapItemEET.entrySet().iterator();
        while (iter.hasNext()) {
            Map.Entry<Integer, EventsEventsUtilityTotalUtility> entry = iter.next();
            int TID = entry.getKey();
            EventsEventsUtilityTotalUtility eet = entry.getValue();
            List<int[]> pairs = eet.getPairs();
            Iterator<int[]> pairIter = pairs.iterator();
            int removedUtility = 0;
            while (pairIter.hasNext()) {
                int[] pair = pairIter.next();
                int event = pair[0];
                if (nonPeriodicEvents.contains(event)) {
                    pairIter.remove();
                    deletedEventCount++;
                    removedUtility += pair[1];
                }
            }
            if (pairs.isEmpty()) {
                iter.remove();
                deletedTIDCount++;
            } else {
                eet.setTotalUtility(eet.getTotalUtility() - removedUtility);
            }
        }
        System.out.println("Physically deleted " + deletedEventCount + " events, "
                + deletedTIDCount + " empty time points");
        return deletedEventCount;
    }

    /**
     * Get the number of remaining (active) time points after deletion
     */
    public int getActiveTIDCount() {
        return mapItemEET.size();
    }

    /**
     * Sort the events within each time point by their periodicity (maxPer desc, avgPer desc)
     *
     * @param mapEventPeriod map from event to periodicity info [minPer, maxPer, avgPer]
     */
    public void sortEventsByPeriod(Map<Integer, double[]> mapEventPeriod) {
        for (int TID : this.mapItemEET.keySet()) {
            List<int[]> pairs = this.mapItemEET.get(TID).getPairs();
            Collections.sort(pairs, (a, b) -> {
                double[] periodA = mapEventPeriod.get(a[0]);
                double[] periodB = mapEventPeriod.get(b[0]);
                if (periodA == null || periodB == null) {
                    return 0;
                }
                double maxPerA = periodA[2];
                double maxPerB = periodB[2];
                double avgPerA = periodA[3];
                double avgPerB = periodB[3];
                if (maxPerA != maxPerB) {
                    return Double.compare(maxPerB, maxPerA);
                }
                return Double.compare(avgPerB, avgPerA);
            });
        }
    }

    /**
     * Get the remaining utility of the current time point, excluding the specified event
     * (used for simultaneous extension's currentRemain)
     */
    public int getCurrentRemainUtility(int timePoint, int excludeEvent) {
        if (!this.mapItemEET.containsKey(timePoint)) {
            return 0;
        }
        int totalUtility = 0;
        List<int[]> pairs = this.mapItemEET.get(timePoint).getPairs();
        for (int[] pair : pairs) {
            int event = pair[0];
            int utility = pair[1];
            if (event == excludeEvent) {
                continue;
            }
            if (isNonPeriodic(event)) {
                continue;
            }
            totalUtility += utility;
        }
        return totalUtility;
    }

    /**
     * Get the remaining utility of the current time point, excluding a given set of events.
     * Only events after the given beta in the same time point are considered.
     * (used for PRU pruning in simultaneous extension)
     */
    public int getCurrentRemainUtilityWithExcludedSet(int timePoint, int beta, Set<Integer> excludedEvents) {
        if (!this.mapItemEET.containsKey(timePoint)) {
            return 0;
        }
        List<int[]> pairs = this.mapItemEET.get(timePoint).getPairs();
        int startIndex = -1;
        for (int i = 0; i < pairs.size(); i++) {
            if (pairs.get(i)[0] == beta) {
                startIndex = i + 1;
                break;
            }
        }
        if (startIndex == -1) {
            return 0;
        }
        int totalUtility = 0;
        for (int i = startIndex; i < pairs.size(); i++) {
            int event = pairs.get(i)[0];
            int utility = pairs.get(i)[1];
            if (excludedEvents != null && excludedEvents.contains(event)) continue;
            if (isNonPeriodic(event)) continue;
            totalUtility += utility;
        }
        return totalUtility;
    }

    /**
     * Get the remaining utility in the future window [endPoint+1, startPoint+maxDuration-1]
     */
    public int getFutureRemainUtility(int startPoint, int endPoint, int maxDuration) {
        int maxTID = Math.min(startPoint + maxDuration - 1, this.largestTID);
        int totalUtility = 0;
        for (int TID = endPoint + 1; TID <= maxTID; TID++) {
            if (this.mapItemEET.containsKey(TID)) {
                List<int[]> pairs = this.mapItemEET.get(TID).getPairs();
                for (int[] pair : pairs) {
                    if (!isNonPeriodic(pair[0])) {
                        totalUtility += pair[1];
                    }
                }
            }
        }
        return totalUtility;
    }

    /**
     * Get the future remaining utility with excluded sets (EPP and CEPS)
     */
    public int getFutureRemainUtilityWithExcludedSet(int startPoint, int endPoint, int maxDuration,
                                                     Set<Integer> eSet, Set<Integer> aSet) {
        int maxTID = Math.min(startPoint + maxDuration - 1, this.largestTID);
        int totalUtility = 0;
        for (int TID = endPoint + 1; TID <= maxTID; TID++) {
            if (!this.mapItemEET.containsKey(TID)) continue;
            for (int[] pair : this.mapItemEET.get(TID).getPairs()) {
                int event = pair[0];
                if (eSet != null && eSet.contains(event)) continue;
                if (aSet != null && aSet.contains(event)) continue;
                if (isNonPeriodic(event)) continue;
                totalUtility += pair[1];
            }
        }
        return totalUtility;
    }

    /**
     * Get the candidate pairs for i-extension at a given time point.
     * Only events after lastItem are returned, excluding non-periodic events and the excluded set.
     */
    public List<int[]> getPairsForIextensionWithPruning(int timePoint, int lastItem,
                                                        Set<Integer> excludedSet) {
        List<int[]> returnPairsList = new ArrayList<>();
        if (!this.mapItemEET.containsKey(timePoint)) {
            return returnPairsList;
        }
        List<int[]> pairs = this.mapItemEET.get(timePoint).getPairs();
        int startIndex = -1;
        for (int i = 0; i < pairs.size(); i++) {
            if (pairs.get(i)[0] == lastItem) {
                startIndex = i + 1;
                break;
            }
        }
        if (startIndex == -1) return returnPairsList;
        int estimatedSize = pairs.size() - startIndex;
        List<int[]> result = new ArrayList<>(estimatedSize);
        for (int i = startIndex; i < pairs.size(); i++) {
            int item = pairs.get(i)[0];
            if (isNonPeriodic(item)) continue;
            if (excludedSet != null && excludedSet.contains(item)) continue;
            result.add(pairs.get(i));
        }
        return result;
    }

    /**
     * Get the i-remaining utility (sum of utilities of events after the given item
     * at the same time point)
     */
    public int getIrutil(int timePoint, int item) {
        int iutil = 0;
        if (!this.mapItemEET.containsKey(timePoint)) {
            return iutil;
        }
        List<int[]> pairs = this.mapItemEET.get(timePoint).getPairs();
        boolean foundItem = false;
        for (int i = pairs.size() - 1; i >= 0; i--) {
            int currentItem = pairs.get(i)[0];
            if (currentItem == item) {
                foundItem = true;
                break;
            }
            if (!foundItem) {
                if (isNonPeriodic(currentItem)) {
                    continue;
                }
                iutil += pairs.get(i)[1];
            }
        }
        return iutil;
    }

    /**
     * Get the total utility over a time interval [start, end]
     */
    public int getTotalUtilityOfDuration(int start, int end) {
        if (start > this.largestTID) {
            return 0;
        }
        if (start < 1) {
            start = 1;
        }
        if (end > this.largestTID) {
            end = this.largestTID;
        }
        int totalUtility = 0;
        for (int TID = start; TID <= end; TID++) {
            if (this.mapItemEET.containsKey(TID)) {
                totalUtility += this.mapItemEET.get(TID).getTotalUtility();
            }
        }
        return totalUtility;
    }

    /**
     * Get the utility of an event set at a given TID
     */
    public int getEventsUtilityByTID(int[] eventset, int tid) {
        int utility = 0;
        int index = 0;
        if (!this.mapItemEET.containsKey(tid)) {
            return 0;
        }
        List<int[]> pairs = this.mapItemEET.get(tid).getPairs();
        for (int j = 0; j < pairs.size() && index < eventset.length; j++) {
            int item = pairs.get(j)[0];
            if (item == eventset[index]) {
                index++;
                utility += pairs.get(j)[1];
            }
        }
        return index == eventset.length ? utility : 0;
    }

    /**
     * Add an event with its utility to the sequence
     */
    public void add(int tid, int event, int utility) {
        EventsEventsUtilityTotalUtility eet = this.mapItemEET.get(tid);
        if (eet == null) {
            eet = new EventsEventsUtilityTotalUtility();
            this.mapItemEET.put(tid, eet);
        }
        eet.add(event, utility);
    }

    /**
     * Get the event set and utility at a given TID.
     * Non-periodic events and excluded events are filtered out if EPP is enabled.
     */
    public List<int[]> getEventSetAndItsUtilityByTID(int tid, Set<Integer> excludedSet) {
        EventsEventsUtilityTotalUtility eet = this.mapItemEET.get(tid);
        if (eet == null) {
            return Collections.emptyList();
        }
        List<int[]> pairs = eet.getPairs();
        if ((excludedSet == null || excludedSet.isEmpty())
                && (!nonPeriodicEventsEnabled || nonPeriodicEvents.isEmpty())) {
            return pairs;
        }
        List<int[]> remainPairs = new ArrayList<>();
        for (int i = 0; i < pairs.size(); i++) {
            int[] pair = pairs.get(i);
            int event = pair[0];
            if (nonPeriodicEventsEnabled && nonPeriodicEvents.contains(event)) continue;
            if (excludedSet != null && excludedSet.contains(event)) continue;
            remainPairs.add(pair);
        }
        return remainPairs;
    }

    /**
     * Overload without excluded set
     */
    public List<int[]> getEventSetAndItsUtilityByTID(int tid) {
        return getEventSetAndItsUtilityByTID(tid, null);
    }

    /**
     * Get the raw event set (including non-periodic events) for internal use
     */
    public List<int[]> getRawEventSetAndItsUtilityByTID(int tid) {
        if (!this.mapItemEET.containsKey(tid)) {
            return new ArrayList<>();
        }
        List<int[]> pairs = this.mapItemEET.get(tid).getPairs();
        List<int[]> result = new ArrayList<>();
        for (int[] pair : pairs) {
            result.add(new int[]{pair[0], pair[1]});
        }
        return result;
    }

    /**
     * Set the total utility of a given TID
     */
    public void setTotalUtility(int tid, int totalUtility) {
        if (this.mapItemEET.containsKey(tid)) {
            this.mapItemEET.get(tid).setTotalUtility(totalUtility);
        }
    }

    /**
     * Set the largest TID in the sequence
     */
    public void setLargestTID(int tid) {
        this.largestTID = tid;
    }

    /**
     * Get the largest TID
     */
    public int getLargestTID() {
        return this.largestTID;
    }

    /**
     * Get the number of time points in the sequence
     */
    public int size() {
        return this.mapItemEET.size();
    }

    /**
     * Check whether a given TID exists
     */
    public boolean containsTID(int tid) {
        return this.mapItemEET.containsKey(tid);
    }

    /**
     * Inner class: stores events, utilities, and total utility for one time point
     */
    public class EventsEventsUtilityTotalUtility {
        // List of (event, utility) pairs
        List<int[]> pairs;

        // Total utility of this time point
        int totalUtility;

        public EventsEventsUtilityTotalUtility() {
            this.pairs = new ArrayList<>();
            this.totalUtility = 0;
        }

        public EventsEventsUtilityTotalUtility(List<int[]> pairs, int totalUtility) {
            this.pairs = new ArrayList<>(pairs);
            this.totalUtility = totalUtility;
        }

        public void add(int event, int utility) {
            this.pairs.add(new int[] { event, utility });
        }

        public void setTotalUtility(int totalUtility) {
            this.totalUtility = totalUtility;
        }

        public int getTotalUtility() {
            return totalUtility;
        }

        public List<int[]> getPairs() {
            return pairs;
        }

        public void setPairs(List<int[]> pairs) {
            this.pairs = pairs;
        }

        /**
         * Get the i-remaining utility by a specific event
         */
        public int getIremainingUtilityByevent(int event) {
            int iRemainingUtility = 0;
            boolean foundEvent = false;
            for (int i = this.pairs.size() - 1; i >= 0; i--) {
                int[] pair = this.pairs.get(i);
                if (pair[0] == event) {
                    foundEvent = true;
                    break;
                }
                if (!foundEvent) {
                    iRemainingUtility += pair[1];
                }
            }
            return iRemainingUtility;
        }

        public int size() {
            return pairs.size();
        }

        public boolean containsEvent(int event) {
            for (int[] pair : pairs) {
                if (pair[0] == event) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Events: ");
            for (int[] pair : pairs) {
                sb.append(pair[0]).append("(").append(pair[1]).append(") ");
            }
            sb.append("| TotalUtility: ").append(totalUtility);
            return sb.toString();
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("ComplexSequence [largestTID=").append(largestTID).append("]\n");
        for (int TID = 1; TID <= largestTID; TID++) {
            if (mapItemEET.containsKey(TID)) {
                sb.append("  TID ").append(TID).append(": ").append(mapItemEET.get(TID)).append("\n");
            }
        }
        return sb.toString();
    }
}