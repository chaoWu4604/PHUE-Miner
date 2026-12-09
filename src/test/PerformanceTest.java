package test;

import alogrithm.PHUEMiner;

import java.io.IOException;

public class PerformanceTest {
    public static void main(String[] args) throws IOException {

        // the output files

        String outputFile = "src/dataset/output1.txt";

//kosorak
//        String inputFile = "src/dataset/kosarak_100k_utility_spmf.txt";//kosarak_utility_spmf
//        double minUtilityRatio = 0.015;//kosorak mtd=6 100k 0.015 0.04
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=500;
//        int minAvg=1;
//        int maxAvg=200;

// retail
//        String inputFile = "src/dataset/retail_utility_spmf.txt";//retail_utility_spmf
//        double minUtilityRatio = 0.0025;//retail，mtd=6 ur=0.0025~0.005 per=1-2000-1-1000
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

// foodmart
//        String inputFile = "src/dataset/foodmart.txt";//foodmart
//        double minUtilityRatio = 0.0006;//foodmart 0.0016,0.0006
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

//chainstore
//        String inputFile = "src/dataset/chainstore.txt";
//        double minUtilityRatio = 0.005;//chainstore 0.003 0.001   1-20000-1-10000
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=20000;
//        int minAvg=1;
//        int maxAvg=10000;



//ecommerce
//        String inputFile = "src/dataset/ecommerce_utility_no_timestamps.txt";//
//        double minUtilityRatio = 0.001;//ecommerce// 0.0005,0.001
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

        //BMS
        String inputFile = "src/dataset/BMS_utility_spmf.txt";//
        double minUtilityRatio = 0.0268;//BMS 0.0268-0.0273
        int maxDuration = 6;
        int minPer=1;
        int maxPer=8000;
        int minAvg=1;
        int maxAvg=4000;
        boolean useSerialFirst=true;// use ExcluededSet
        //PHUE-Miner_maxU
        boolean useCheckNewMaxUtility=false;// maxUtility



        boolean useTighterUpperBound=true;//use PERU
        boolean useEarlyPeriodicityPruning=true;//maxPer pruning
        boolean useGlobalSupportPruning=true;//preprocessing pruing
        boolean useCEPPruning=true;//candidate event pruning





//        for (double mur=0.0025;mur<=0.0051;mur+=0.0005){//retail
        for (double mur=0.0272;mur<=0.028201;mur+=0.0002){//BMS
//        for (double mur=0.0026;mur<=0.003101;mur+=0.0001){//foormart
//        for (double mur=0.015;mur<=0.04;mur+=0.005){//kosarak
//        for (double mur=0.0033;mur<=0.0048;mur+=0.0003){//ecommerce
//        for (double mur=0.0025;mur<=0.00501;mur+=0.0005){//chainstore
            PHUEMiner algo1 = new PHUEMiner();
            algo1.runAlgorithm(
                    inputFile,                        // 输入文件
                    outputFile,                       // 输出文件 (null则保存到内存)
                    mur,                  // 最小效用比率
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
