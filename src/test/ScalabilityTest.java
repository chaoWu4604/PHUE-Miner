package test;

import alogrithm.PHUEMiner;

import java.io.IOException;

public class ScalabilityTest {
    public static void main(String[] args) throws IOException {
        String outputFile = "src/dataset/output1.txt";
        //chainstore
//        String inputFile = "src/dataset/chainstore.txt";
//        double minUtilityRatio = 0.0002;//chainstore 0.0000117,0.0002    1-20000-1-10000
//        int maxDuration = 5;
//        int minPer=1;
//        int maxPer=20000;
//        int minAvg=1;
//        int maxAvg=10000;

        //kosorak
        String inputFile = "src/dataset/kosarak_utility_spmf.txt";//kosarak_utility_spmf
        double minUtilityRatio = 0.03;//kosorak
        int maxDuration = 5;
        int minPer=1;
        int maxPer=500;
        int minAvg=1;
        int maxAvg=200;


        boolean useSerialFirst=true;// use ExcluededSet

        //PHUE-Miner_maxU
        boolean useCheckNewMaxUtility=false;// maxUtility



        boolean useTighterUpperBound=true;//use PERU
        boolean useEarlyPeriodicityPruning=true;//maxPer pruning
        boolean useGlobalSupportPruning=true;//preprocessing pruing
        boolean useCEPPruning=true;//candidate event pruning

        for (int maxlen = 150000; maxlen <= 900000; maxlen+=150000) {
            PHUEMiner algo1 = new PHUEMiner();
            algo1.setMaxLargestTID(maxlen);
            algo1.runAlgorithm(
                    inputFile,                        // 输入文件
                    outputFile,                       // 输出文件 (null则保存到内存)
                    minUtilityRatio,                  // 最小效用比率
                    maxDuration,                      // 最大持续时间
                    minPer,                           // 最小周期
                    maxPer,                           // 最大周期
                    minAvg,                        // 最小平均周期
                    maxAvg,                        // 最大平均周期
                    useTighterUpperBound,             // 策略2: TERU
                    useEarlyPeriodicityPruning,       // 策略1: EPP
                    useGlobalSupportPruning,           // 策略4: GSP
                    useCEPPruning,
                    useSerialFirst,
                    useCheckNewMaxUtility
            );

            algo1.printStats();
        }


    }
}
