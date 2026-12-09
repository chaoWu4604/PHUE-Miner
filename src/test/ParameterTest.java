package test;

import alogrithm.PHUEMiner;

import java.io.IOException;

public class ParameterTest {
    public static void main(String[] args) throws IOException {
        String outputFile = "src/dataset/output1.txt";
        // retail
        String inputFile = "src/dataset/retail_utility_spmf.txt";//retail_utility_spmf
        double minUtilityRatio = 0.005;//retail，mtd=6 ur=0.0025~0.005 per=1-2000-1-1000
        int maxDuration = 6;
        int minPer=1;
        int maxPer=2000;
        int minAvg=1;
        int maxAvg=1000;


        boolean useSerialFirst=true;// use ExcluededSet
        //PHUE-Miner_maxU
        boolean useCheckNewMaxUtility=true;// maxUtility

        //都开
        boolean useTighterUpperBound=true;//use PERU
        boolean useEarlyPeriodicityPruning=true;//maxPer pruning
        boolean useGlobalSupportPruning=true;//preprocessing pruing
        boolean useCEPPruning=true;//candidate event pruning
//MTD
//        for (int MTD=2; MTD <= 7; MTD++) {
//            PHUE algo1 = new PHUE();
//            algo1.runAlgorithm(
//                    inputFile,                        // 输入文件
//                    outputFile,                       // 输出文件 (null则保存到内存)
//                    minUtilityRatio,                  // 最小效用比率
//                    MTD,                      // 最大持续时间
//                    minPer,                           // 最小周期
//                    maxPer,                           // 最大周期
//                    minAvg,                        // 最小平均周期
//                    maxAvg,                        // 最大平均周期
//                    useTighterUpperBound,             // 策略2: TERU
//                    useEarlyPeriodicityPruning,       // 策略1: EPP
//                    useGlobalSupportPruning,           // 策略4: GSP
//                    useCEPPruning,
//                    useSerialFirst,
//                    useCheckNewMaxUtility
//            );
//
//            algo1.printStats();
//        }

//maxper
        for (int mp=1000,avp=500; mp <= 3500; mp+=500,avp+=250) {
            PHUEMiner algo1 = new PHUEMiner();
            algo1.runAlgorithm(
                    inputFile,                        // 输入文件
                    outputFile,                       // 输出文件 (null则保存到内存)
                    minUtilityRatio,                  // 最小效用比率
                    maxDuration,                      // 最大持续时间
                    minPer,                           // 最小周期
                    mp,                           // 最大周期
                    minAvg,                        // 最小平均周期
                    avp,                        // 最大平均周期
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
