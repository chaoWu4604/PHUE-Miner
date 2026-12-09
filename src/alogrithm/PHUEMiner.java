package alogrithm;

import java.util.*;
import tools.MemoryLogger;
import java.io.*;

public class PHUEMiner {
    // Use cursor method to find maximum utility; each MO of alpha only scans MTD times
    private boolean useYouBiaoFa = true;

    // Algorithm execution timestamps for performance measurement
    private long startTimestamp;
    private long endTimestamp;

    // Statistics: number of candidates and combined episodes explored
    private long candidateCount = 0;
    private long combinatedEpisodeCount = 0;

    // Strategy 1: Early Maximum Periodicity Pruning (EMPPS)
    private boolean useEarlyPeriodicityPruning;
    private long empPSPruningCount = 0;

    // Strategy 2: Periodicity-based Remaining Utility (PERU)
    private boolean useTighterUpperBound;
    private long peruPruningCount = 0;

    // Strategy 3: EPP preprocessing (filter non-periodic single events before mining)
    private boolean useEventPeriodicityFiltering;
    private long eppsPruningCount = 0;
    private Set<Integer> nonPeriodicEvents;

    // Strategy 4: Cross-Episode Pruning (CEPS)
    private boolean useCEPruning;
    private long cepsPruningCount = 0;

    // Execution order control: true = serial then simultaneous, false = simultaneous then serial
    private boolean serialFirst;

    // Counter for occurrences where a higher-utility matching was detected during max-U evaluation
    private int nonMaxMatchingDetectedCount = 0;

    // Enable/disable the maximum-utility matching strategy for minimal occurrences
    private boolean checkNewMaxUtility;

    // Utility threshold parameters
    private double minUtilityRatio;
    private double minUtil;

    // Maximum time duration constraint
    private int maxDuration;

    // Periodicity constraint thresholds
    private int minPer;
    private int maxPer;
    private double minAvgPer;
    private double maxAvgPer;

    // Sequence information
    private int largestTID;
    private long sequenceUtility = 0;

    // Output writer (null if results are stored in memory)
    private BufferedWriter writer = null;

    // Core data structures
    private ComplexSequence complexSequence;
    private Map<Integer, PUOList> mapSingleCandidatesWithMoListAndUtilityList;

    // Mining results
    private List<PeriodicHighUtilityEpisode> periodicEpisodes = null;
    private long phueCount = 0;

    // Maximum TID limit for scalability experiments
    private int maxLargestTID = Integer.MAX_VALUE;

    // Timings for statistics
    private long eppDeleteTime = 0;
    private int eppDeletedEventCount = 0;

    public void setMaxLargestTID(int maxLargestTID) {
        this.maxLargestTID = maxLargestTID;
    }

    public PHUEMiner() {}

    /**
     * Run the algorithm
     */
    public List<PeriodicHighUtilityEpisode> runAlgorithm(String inputFile, String outputFile, double minUtilityRatio,
                                                         int maxDuration, int minPer, int maxPer, double minAvgPer, double maxAvgPer,
                                                         boolean useTighterUpperBound,
                                                         boolean useEarlyPeriodicityPruning, boolean useEventPeriodicityFiltering,
                                                         boolean useCEPruning, boolean serialFirst, boolean checkNewMaxUtility) throws IOException {
        MemoryLogger.getInstance().reset();
        this.useEarlyPeriodicityPruning = useEarlyPeriodicityPruning;
        this.useTighterUpperBound = useTighterUpperBound;
        this.useEventPeriodicityFiltering = useEventPeriodicityFiltering;
        this.useCEPruning = useCEPruning;
        this.serialFirst = serialFirst;
        this.checkNewMaxUtility = checkNewMaxUtility;

        this.minUtilityRatio = minUtilityRatio;
        this.maxDuration = maxDuration;
        this.minPer = minPer;
        this.maxPer = maxPer;
        this.minAvgPer = minAvgPer;
        this.maxAvgPer = maxAvgPer;

        this.empPSPruningCount = 0;
        this.peruPruningCount = 0;
        this.eppsPruningCount = 0;
        this.cepsPruningCount = 0;
        this.nonMaxMatchingDetectedCount = 0;
        this.startTimestamp = System.currentTimeMillis();

        if (outputFile == null) {
            writer = null;
            this.periodicEpisodes = new ArrayList<>();
        } else {
            this.periodicEpisodes = null;
            this.writer = new BufferedWriter(new FileWriter(outputFile));
        }
        this.complexSequence = new ComplexSequence();
        this.mapSingleCandidatesWithMoListAndUtilityList = new HashMap<>();
        this.nonPeriodicEvents = new HashSet<>();
        scanDatabaseToFindHighUtilitySingleEpisodes(inputFile);

        // EPP strategy (preprocessing)
        if (this.useEventPeriodicityFiltering) {
            Iterator<Map.Entry<Integer, PUOList>> iterator =
                    this.mapSingleCandidatesWithMoListAndUtilityList.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<Integer, PUOList> entry = iterator.next();
                int event = entry.getKey();
                PUOList puList = entry.getValue();
                List<Integer> startPointsList = new ArrayList<>(puList.getStartPoints());
                boolean isPeriodic = checkEventPeriodicity(startPointsList, maxDuration);
                if (!isPeriodic) {
                    this.nonPeriodicEvents.add(event);
                    iterator.remove();
                    this.eppsPruningCount++;
                }
            }
            long deleteStart = System.currentTimeMillis();
            this.eppDeletedEventCount = this.complexSequence.physicallyDeleteNonPeriodicEvents(this.nonPeriodicEvents);
            this.eppDeleteTime = System.currentTimeMillis() - deleteStart;
        }

        this.complexSequence.setNonPeriodicEvents(this.nonPeriodicEvents);
        this.complexSequence.setNonPeriodicEventsEnabled(this.useEventPeriodicityFiltering);

        // Sort remaining events
        long sortStartTime = System.currentTimeMillis();
        Map<Integer, double[]> mapEventPeriod = new HashMap<>();
        for (Map.Entry<Integer, PUOList> entry : this.mapSingleCandidatesWithMoListAndUtilityList.entrySet()) {
            int event = entry.getKey();
            PUOList puList = entry.getValue();
            puList.updatePeriodicity(this.largestTID);
            double[] periodInfo = new double[] {
                    puList.size(), puList.getMinPeriod(), puList.getMaxPeriod(), puList.getAvgPeriod()
            };
            mapEventPeriod.put(event, periodInfo);
        }
        this.complexSequence.sortEventsByPeriod(mapEventPeriod);
        long sortEndTime = System.currentTimeMillis();
        System.out.println("# 1-episode sorting time: " + (sortEndTime - sortStartTime));

        // Main loop
        for (Map.Entry<Integer, PUOList> entry : this.mapSingleCandidatesWithMoListAndUtilityList.entrySet()) {
            combinatedEpisodeCount++;
            int candidate = entry.getKey();
            List<int[]> alphaEpisode = new ArrayList<>();
            alphaEpisode.add(new int[] { candidate });

            PUOList puList = entry.getValue();
            List<Integer> alphaMOs = puList.getStartPoints();
            List<Integer> alphaUtilityList = puList.getUtilityList();
            List<Integer> alphaEndPoints = puList.getEndPoints();
            int alphaSize = puList.size();
            int[] result = calculateUtilityAndUpperBounds(candidate, alphaMOs, alphaEndPoints, alphaUtilityList, alphaSize, null, null);
            int totalUtility = result[0];
            int upperBoundSimultaneous = result[1];
            int upperBoundSerial = result[2];

            if (upperBoundSimultaneous >= this.minUtil) {
                if (totalUtility >= this.minUtil) {
                    saveWithPeriodInfo(alphaEpisode, totalUtility, puList);
                }
                this.candidateCount++;
                Set<Integer> initialExcludedSet = new HashSet<>();
                Set<Integer> aSet = new HashSet<>();
                if (this.serialFirst) {
                    if (upperBoundSerial >= minUtil) {
                        aSet = mineSerialPHUE(alphaEpisode, alphaMOs, alphaEndPoints,
                                alphaUtilityList, alphaSize, initialExcludedSet);
                    }
                    mineSimultaneousPHUE(alphaEpisode, alphaMOs, alphaEndPoints,
                            alphaUtilityList, alphaSize, initialExcludedSet, aSet);
                } else {
                    mineSimultaneousPHUE(alphaEpisode, alphaMOs, alphaEndPoints,
                            alphaUtilityList, alphaSize, initialExcludedSet, aSet);
                    if (upperBoundSerial >= this.minUtil) {
                        mineSerialPHUE(alphaEpisode, alphaMOs, alphaEndPoints,
                                alphaUtilityList, alphaSize, initialExcludedSet);
                    }
                }
                MemoryLogger.getInstance().checkMemory();
            } else {
                if (this.useTighterUpperBound) peruPruningCount++;
            }
        }
        if (writer != null) {
            writer.close();
        }
        endTimestamp = System.currentTimeMillis();
        MemoryLogger.getInstance().checkMemory();
        return periodicEpisodes;
    }

    /**
     * Scan database to find high-utility single episodes
     */
    private void scanDatabaseToFindHighUtilitySingleEpisodes(String inputFile) throws IOException {
        long startTime = System.currentTimeMillis();
        BufferedReader reader = new BufferedReader(new FileReader(inputFile));
        String line;
        int lineNumber = 0;
        while ((line = reader.readLine()) != null) {
            if (lineNumber >= this.maxLargestTID) break;
            lineNumber++;
            if (line.isEmpty() || line.charAt(0) == '#' || line.charAt(0) == '%' || line.charAt(0) == '@') {
                continue;
            }
            String[] lineSplited = line.split(":");
            String[] events = lineSplited[0].split(" ");
            int totalUtility = Integer.parseInt(lineSplited[1]);
            String[] eventsUtility = lineSplited[2].split(" ");
            for (int i = 0; i < events.length; i++) {
                Integer event = Integer.parseInt(events[i]);
                Integer eventUtility = Integer.parseInt(eventsUtility[i]);
                this.complexSequence.add(lineNumber, event, eventUtility);
                if (!this.mapSingleCandidatesWithMoListAndUtilityList.containsKey(event)) {
                    this.mapSingleCandidatesWithMoListAndUtilityList.put(event, new PUOList());
                }
                this.mapSingleCandidatesWithMoListAndUtilityList.get(event).add(lineNumber, eventUtility);
            }
            this.sequenceUtility += totalUtility;
            this.complexSequence.setTotalUtility(lineNumber, totalUtility);
        }
        reader.close();
        this.largestTID = lineNumber;
        this.complexSequence.setLargestTID(this.largestTID);
        this.minUtil = this.sequenceUtility * this.minUtilityRatio;
        System.out.println("# Database scan time: " + (System.currentTimeMillis() - startTime));
    }

    /**
     * Simultaneous extension mining for PHUE
     */
    @SuppressWarnings("serial")
    private void mineSimultaneousPHUE(List<int[]> alphaEpisode, List<Integer> alphaStartPoints,
                                      List<Integer> alphaEndPoints,
                                      List<Integer> alphaUtilityList, int alphaSize,
                                      Set<Integer> excludedSet, Set<Integer> aSet) throws IOException {
        Map<Integer, PUOList> mapBetaWithInfoList = new HashMap<>();
        int[] lastItemset = alphaEpisode.get(alphaEpisode.size() - 1);
        int lastItem = lastItemset[lastItemset.length - 1];
        for (int i = 0; i < alphaSize; i++) {
            int startPoint = alphaStartPoints.get(i);
            int endPoint = alphaEndPoints.get(i);
            int alphaUtility = alphaUtilityList.get(i);
            List<int[]> pairsForIextention = this.complexSequence.getPairsForIextensionWithPruning(endPoint, lastItem, excludedSet);
            loop1: for (int j = 0; j < pairsForIextention.size(); j++) {
                int beta = pairsForIextention.get(j)[0];
                int betaUtility = alphaUtility + pairsForIextention.get(j)[1];
                PUOList betaInfo = mapBetaWithInfoList.get(beta);
                if (betaInfo == null) {
                    betaInfo = new PUOList();
                    mapBetaWithInfoList.put(beta, betaInfo);
                }
                if (useEarlyPeriodicityPruning) {
                    int lastStart = betaInfo.size() == 0 ? -1 : betaInfo.getStartPoints().get(betaInfo.size() - 1);
                    if (lastStart != -1 && startPoint - lastStart > this.maxPer) {
                        this.empPSPruningCount++;
                        mapBetaWithInfoList.remove(beta);
                        continue loop1;
                    }
                }
                betaInfo.addSimult(startPoint, endPoint, betaUtility);
            }
        }

        Set<Integer> childExcludedSet = new HashSet<>(excludedSet);
        childExcludedSet.addAll(aSet);
        for (Map.Entry<Integer, PUOList> entry : mapBetaWithInfoList.entrySet()) {
            int beta = entry.getKey();
            PUOList betaInfo = entry.getValue();
            int betaSize = betaInfo.size();
            combinatedEpisodeCount++;
            if (betaSize == 0) continue;

            betaInfo.updatePeriodicity(this.largestTID);

            int[] result = calculateUtilityAndUpperBounds(beta, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                    betaInfo.getUtilityList(), betaSize, excludedSet, aSet);
            int totalUtility = result[0];
            int upperBoundSimultaneous = result[1];
            int upperBoundSerial = result[2];
            if (!this.useTighterUpperBound) {
                upperBoundSerial = upperBoundSimultaneous;
            }

            if (upperBoundSimultaneous >= this.minUtil) {
                int[] newLastItemset = new int[lastItemset.length + 1];
                System.arraycopy(lastItemset, 0, newLastItemset, 0, lastItemset.length);
                newLastItemset[lastItemset.length] = beta;
                List<int[]> betaEpisode = new ArrayList<int[]>(alphaEpisode.subList(0, alphaEpisode.size() - 1));
                betaEpisode.add(newLastItemset);
                boolean isPeriodic = checkPeriodicity(betaInfo);
                if (isPeriodic) {
                    if (totalUtility >= this.minUtil) {
                        saveWithPeriodInfo(betaEpisode, totalUtility, betaInfo);
                    }
                }

                if (serialFirst) {
                    if (upperBoundSerial >= this.minUtil) {
                        this.candidateCount++;
                        mineSerialPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                                betaInfo.getUtilityList(), betaSize, childExcludedSet);
                    } else {
                        if (this.useTighterUpperBound) this.peruPruningCount++;
                    }
                    mineSimultaneousPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                            betaInfo.getUtilityList(), betaSize, excludedSet, aSet);
                } else {
                    mineSimultaneousPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                            betaInfo.getUtilityList(), betaSize, excludedSet, new HashSet<>());
                    if (upperBoundSerial >= this.minUtil) {
                        this.candidateCount++;
                        mineSerialPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                                betaInfo.getUtilityList(), betaSize, excludedSet);
                    } else {
                        if (this.useTighterUpperBound) this.peruPruningCount++;
                    }
                }
            }
        }
        MemoryLogger.getInstance().checkMemory();
    }

    /**
     * Serial extension mining for PHUE
     * useYouBiaoFa = true  : cursor method (TID increases, cursor only moves forward)
     * useYouBiaoFa = false : original while loop (rescan for each pair)
     */
    @SuppressWarnings("serial")
    private Set<Integer> mineSerialPHUE(List<int[]> alphaEpisode, List<Integer> alphaStartPoints, List<Integer> alphaEndPoints,
                                        List<Integer> alphaUtilityList, int alphaSize,
                                        Set<Integer> excludedSet) throws IOException {
        Set<Integer> aSet = new HashSet<>();
        Map<Integer, PUOList> mapBetaWithInfoList = new HashMap<>();
        int previousStartPoint = -1;
        Set<Integer> effectiveExcluded = new HashSet<>(excludedSet);

        for (int i = 0; i < alphaSize; i++) {
            int startPoint = alphaStartPoints.get(i);
            if (startPoint != previousStartPoint) {
                previousStartPoint = startPoint;
                int endPoint = alphaEndPoints.get(i);
                int alphaUtility = alphaUtilityList.get(i);
                int j = i + 1;
                for (; j < alphaSize; j++) {
                    if (alphaStartPoints.get(j) != startPoint) {
                        break;
                    }
                }
                int endPointOfnextMO = this.largestTID;
                int extentionBound = endPointOfnextMO < startPoint + this.maxDuration - 1
                        ? endPointOfnextMO
                        : startPoint + this.maxDuration - 1;
                if (this.checkNewMaxUtility) {
                    extentionBound = Math.min(startPoint + this.maxDuration - 1, this.largestTID);
                }

                int cursor = i;
                int curMax = alphaUtility;
                for (int TID = endPoint + 1; TID <= extentionBound; TID++) {
                    int maximalAlphaUtility;
                    if (this.checkNewMaxUtility && alphaEpisode.size() >= 2) {
                        if (this.useYouBiaoFa) {
                            while (cursor < j && alphaEndPoints.get(cursor) < TID) {
                                int u = alphaUtilityList.get(cursor);
                                if (u > curMax) curMax = u;
                                cursor++;
                            }
                            maximalAlphaUtility = curMax;
                        } else {
                            maximalAlphaUtility = alphaUtility;
                            int k = i;
                            while (k < alphaSize
                                    && alphaStartPoints.get(k) == startPoint
                                    && alphaEndPoints.get(k) < TID) {
                                if (alphaUtilityList.get(k) > maximalAlphaUtility) {
                                    maximalAlphaUtility = alphaUtilityList.get(k);
                                }
                                k++;
                            }
                        }
                    } else {
                        maximalAlphaUtility = alphaUtility;
                    }

                    for (int[] pair : this.complexSequence.getEventSetAndItsUtilityByTID(TID, effectiveExcluded)) {
                        int beta = pair[0];
                        int betaUtility = maximalAlphaUtility + pair[1];
                        PUOList betaInfo = mapBetaWithInfoList.get(beta);
                        if (betaInfo == null) {
                            if (maximalAlphaUtility > alphaUtility) {
                                this.nonMaxMatchingDetectedCount++;
                            }
                            betaInfo = new PUOList();
                            mapBetaWithInfoList.put(beta, betaInfo);
                        }
                        if (useEarlyPeriodicityPruning) {
                            int lastStart = betaInfo.size() == 0 ? -1 : betaInfo.getStartPoints().get(betaInfo.size() - 1);
                            if (lastStart != -1 && startPoint - lastStart > this.maxPer) {
                                this.empPSPruningCount++;
                                if (useCEPruning) {
                                    aSet.add(beta);
                                    effectiveExcluded.add(beta);
                                }
                                mapBetaWithInfoList.remove(beta);
                                continue;
                            }
                        }
                        betaInfo.addSerial(startPoint, TID, betaUtility);
                    }
                }
            }
        }

        for (Map.Entry<Integer, PUOList> entry : mapBetaWithInfoList.entrySet()) {
            int beta = entry.getKey();
            PUOList betaInfo = entry.getValue();
            int betaSize = betaInfo.size();
            combinatedEpisodeCount++;
            if (betaSize == 0) continue;

            betaInfo.updatePeriodicity(this.largestTID);

            int[] result = calculateUtilityAndUpperBounds(beta, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                    betaInfo.getUtilityList(), betaSize, excludedSet, aSet);
            int totalUtility = result[0];
            int upperBoundSimultaneous = result[1];
            int upperBoundSerial = result[2];
            if (!this.useTighterUpperBound) {
                upperBoundSerial = upperBoundSimultaneous;
            }

            if (upperBoundSimultaneous >= this.minUtil) {
                List<int[]> betaEpisode = new ArrayList<int[]>(alphaEpisode.subList(0, alphaEpisode.size()));
                betaEpisode.add(new int[]{beta});
                boolean isPeriodic = checkPeriodicity(betaInfo);
                if (!isPeriodic) {
                    continue;
                } else {
                    if (totalUtility >= this.minUtil) {
                        saveWithPeriodInfo(betaEpisode, totalUtility, betaInfo);
                    }
                }

                if (serialFirst) {
                    Set<Integer> childASet = new HashSet<>();
                    if (upperBoundSerial >= this.minUtil) {
                        this.candidateCount++;
                        childASet = mineSerialPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                                betaInfo.getUtilityList(), betaSize, effectiveExcluded);
                    } else {
                        if (this.useTighterUpperBound) this.peruPruningCount++;
                    }
                    mineSimultaneousPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                            betaInfo.getUtilityList(), betaSize, effectiveExcluded, childASet);
                } else {
                    mineSimultaneousPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                            betaInfo.getUtilityList(), betaSize, excludedSet, new HashSet<>());
                    if (upperBoundSerial >= this.minUtil) {
                        this.candidateCount++;
                        mineSerialPHUE(betaEpisode, betaInfo.getStartPoints(), betaInfo.getEndPoints(),
                                betaInfo.getUtilityList(), betaSize, effectiveExcluded);
                    } else {
                        if (this.useTighterUpperBound) this.peruPruningCount++;
                    }
                }
            }
        }
        MemoryLogger.getInstance().checkMemory();
        return aSet;
    }

    /**
     * Check whether a single event satisfies periodicity constraints
     */
    private boolean checkEventPeriodicity(List<Integer> startPointsList, int maxDuration) {
        // prune per(e) > maxPer + MTD - 1
        if (startPointsList == null || startPointsList.isEmpty()) return false;
        int n = startPointsList.size();
        int[] periods = new int[n + 1];
        periods[0] = startPointsList.get(0);
        if (periods[0] > this.maxPer) return false;
        for (int i = 1; i < n; i++) {
            periods[i] = startPointsList.get(i) - startPointsList.get(i - 1);
            if (periods[i] > this.maxPer + maxDuration - 1) return false;
        }
        periods[n] = this.largestTID - startPointsList.get(n - 1);
        return periods[n] <= this.maxPer + maxDuration - 1;
    }

    /**
     * Check whether an episode satisfies periodicity constraints based on PUMoList info.
     * This uses the pre-computed minPeriod, maxPeriod, and avgPeriod fields.
     */
    private boolean checkPeriodicity(PUOList info) {
        if (info.size() == 0) return false;
        if (info.getMinPeriod() < this.minPer) return false;
        if (info.getMaxPeriod() > this.maxPer) return false;
        return !(info.getAvgPeriod() < this.minAvgPer) && !(info.getAvgPeriod() > this.maxAvgPer);
    }

    /**
     * Save a periodic high-utility episode using pre-computed periodicity info
     */
    public void saveWithPeriodInfo(List<int[]> episode, int utility, PUOList info) throws IOException {
        if (info.size() == 0) return;
        if (info.getMinPeriod() < this.minPer) return;
        if (info.getMaxPeriod() > this.maxPer) return;
        if (info.getAvgPeriod() < this.minAvgPer || info.getAvgPeriod() > this.maxAvgPer) return;

        this.phueCount++;
        PeriodicHighUtilityEpisode phue = new PeriodicHighUtilityEpisode(
                episode, utility, info.getMinPeriod(), info.getMaxPeriod(), info.getAvgPeriod());
        if (writer != null) {
            writer.write(phue.toString());
            writer.newLine();
        } else {
            this.periodicEpisodes.add(phue);
        }
    }

    /**
     * Test output
     */
    private String episodeToString(List<int[]> episode) {
        StringBuilder sb = new StringBuilder();
        sb.append("(");
        for (int i = 0; i < episode.size(); i++) {
            int[] itemset = episode.get(i);
            if (i > 0) sb.append(",");
            sb.append("(");
            for (int j = 0; j < itemset.length; j++) {
                if (j > 0) sb.append(",");
                sb.append(itemset[j]);
            }
            sb.append(")");
        }
        sb.append(")");
        return sb.toString();
    }

    /**
     * Calculate utility and upper bounds
     */
    private int[] calculateUtilityAndUpperBounds(int beta, List<Integer> betaStartPoints,
                                                 List<Integer> betaEndPoints,
                                                 List<Integer> betaUtilityList, int betaSize, Set<Integer> eSet, Set<Integer> aSet) {
        if (betaStartPoints == null || betaSize == 0) {
            return new int[] { 0, 0, 0 };
        }
        List<int[]> moSet = findMinimalOccurrencesWithUtility(betaStartPoints, betaEndPoints,
                betaUtilityList, betaSize);
        int totalUtility = 0;
        int eruSimult = 0;
        int eruSerial = 0;
        for (int[] mo : moSet) {
            int ts = mo[0];
            int te = mo[1];
            int util = mo[2];
            totalUtility += util;
            if (this.useTighterUpperBound) {
                int currentRemain = this.complexSequence.getCurrentRemainUtilityWithExcludedSet(te, beta, eSet);
                int futureRemain = this.complexSequence.getFutureRemainUtilityWithExcludedSet(ts, te, this.maxDuration, eSet, aSet);
                eruSimult += util + currentRemain + futureRemain;
                eruSerial += util + futureRemain;
            } else {
                int currentRemain = this.complexSequence.getCurrentRemainUtility(te, beta);
                int futureRemain = this.complexSequence.getFutureRemainUtility(ts, te, this.maxDuration);
                int totalWindow = util + currentRemain + futureRemain;
                eruSimult += totalWindow;
                eruSerial += totalWindow;
            }
        }
        return new int[] { totalUtility, eruSimult, eruSerial };
    }

    /**
     * Find minimal occurrences (without utility)
     */
    private List<int[]> findMinimalOccurrences(List<Integer> startPoints, List<Integer> endPoints, int size) {
        List<int[]> result = new ArrayList<>();
        if (startPoints == null || size == 0) {
            return result;
        }
        List<int[]> candidates = new ArrayList<>();
        int i = 0;
        while (i < size) {
            int ts = startPoints.get(i);
            candidates.add(new int[]{ts, endPoints.get(i)});
            while (i < size && startPoints.get(i) == ts) i++;
        }
        List<int[]> moSet = new ArrayList<>();
        int minTeAfter = Integer.MAX_VALUE;
        for (int a = candidates.size() - 1; a >= 0; a--) {
            int ts = candidates.get(a)[0];
            int te = candidates.get(a)[1];
            if (minTeAfter > te) {
                moSet.add(candidates.get(a));
            }
            if (te < minTeAfter) minTeAfter = te;
        }
        Collections.reverse(moSet);
        return moSet;
    }

    /**
     * Find minimal occurrences (with utility)
     */
    private List<int[]> findMinimalOccurrencesWithUtility(List<Integer> startPoints, List<Integer> endPoints,
                                                          List<Integer> utilityList, int size) {
        List<int[]> result = new ArrayList<>();
        if (startPoints == null || size == 0) {
            return result;
        }
        List<int[]> candidates = new ArrayList<>();
        int i = 0;
        while (i < size) {
            int ts = startPoints.get(i);
            candidates.add(new int[]{ts, endPoints.get(i), utilityList.get(i)});
            while (i < size && startPoints.get(i) == ts) i++;
        }
        List<int[]> moSet = new ArrayList<>();
        int minTeAfter = Integer.MAX_VALUE;
        for (int a = candidates.size() - 1; a >= 0; a--) {
            int ts = candidates.get(a)[0];
            int te = candidates.get(a)[1];
            int util = candidates.get(a)[2];
            if (minTeAfter > te) {
                moSet.add(candidates.get(a));
            }
            if (te < minTeAfter) minTeAfter = te;
        }
        Collections.reverse(moSet);
        return moSet;
    }

    /**
     * Print statistics
     */
    public void printStats() {
        System.out.println("=============  PHUE-MO V_2.0  - STATS ===============");
        System.out.println(" min utility absolute : " + this.minUtil);
        System.out.println(" largest TID : " + this.largestTID);
        System.out.println(" minPer : " + this.minPer + ", maxPer : " + this.maxPer);
        System.out.println(" minAvgPer : " + this.minAvgPer + ", maxAvgPer : " + this.maxAvgPer);
        System.out.println(" Strategy 1 (EMPPS)     : " + (this.useEarlyPeriodicityPruning ? "✓ ENABLED" : "✗ DISABLED"));
        System.out.println(" Strategy 2 (PERU)      : " + (this.useTighterUpperBound ? "✓ ENABLED" : "✗ DISABLED"));
        System.out.println(" Strategy 3 (EPPS)      : " + (this.useEventPeriodicityFiltering ? "✓ ENABLED" : "✗ DISABLED"));
        System.out.println(" Strategy 4 (CEPS)      : " + (this.useCEPruning ? "✓ ENABLED" : "✗ DISABLED"));
        System.out.println(" Execution Order        : " + (this.serialFirst ? "Serial → Parallel" : "Parallel → Serial"));
        System.out.print(" Max memory usage: " + MemoryLogger.getInstance().getMaxMemory() + " mb \n");
        System.out.println(" # EPP delete time : " + this.eppDeleteTime + " , deleted events : " + this.eppDeletedEventCount);
        System.out.println(" PHUE counts : " + this.phueCount);
        System.out.println(" Candidate counts : " + this.candidateCount);
        System.out.println(" Combined episode counts : " + this.combinatedEpisodeCount);
        System.out.println(" Non-max matching detected count : " + this.nonMaxMatchingDetectedCount);
        System.out.println("──────────────────────────────────────────────────");
        System.out.println(" 【Pruning Statistics】");
        System.out.println("  Strategy 1 (EMPPS) pruning count : " + this.empPSPruningCount);
        System.out.println("  Strategy 2 (PERU)  pruning count : " + this.peruPruningCount);
        System.out.println("  Strategy 3 (EPPS)  pruning count : " + this.eppsPruningCount);
        System.out.println("  Strategy 4 (CEPS)  pruning count : " + this.cepsPruningCount);
        System.out.println("──────────────────────────────────────────────────");
        System.out.println(" Total time ~ " + (endTimestamp - startTimestamp) + " ms");
        System.out.println("===================================================");
    }
}