package alogrithm;

import java.io.IOException;

public class MainTestPHUE {
    public static void main(String[] args) throws IOException {

        // the output files

        String outputFile = "src/dataset/output1.txt";

        //the input files and settings
//a simple test
        String inputFile = "src/dataset/test.txt";
        double minUtilityRatio=0.4;
        int maxDuration = 5;
        int minPer=1;
        int maxPer=100;
        int minAvg=1;
        int maxAvg=100;

//kosorak
//        String inputFile = "src/dataset/kosarak_100k_utility_spmf.txt";//kosarak_utility_spmf
//        double minUtilityRatio = 0.015;//kosorak mtd=6 100k 0.015 0.04
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=500;
//        int minAvg=1;
//        int maxAvg=200;

//retail
//        String inputFile = "src/dataset/retail_utility_spmf.txt";//retail_utility_spmf
//        double minUtilityRatio = 0.0025;//retail，mtd=6 ur=0.0025~0.005 per=1-2000-1-1000
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

//foodmart
//        String inputFile = "src/dataset/foodmart.txt";//foodmart
//        double minUtilityRatio = 0.0031;//foodmart 0.0026,0.0031
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

//chainstore
//        String inputFile = "src/dataset/chainstore.txt";
//        double minUtilityRatio = 0.005;//chainstore 0.005 0.0025   1-20000-1-10000
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=20000;
//        int minAvg=1;
//        int maxAvg=10000;

//ecommerce
//        String inputFile = "src/dataset/ecommerce_utility_no_timestamps.txt";//
//        double minUtilityRatio = 0.0048; //0.0033 0.0048
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=2000;
//        int minAvg=1;
//        int maxAvg=1000;

//BMS
//        String inputFile = "src/dataset/BMS_utility_spmf.txt";//
//        double minUtilityRatio = 0.0272;//BMS
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=8000;
//        int minAvg=1;
//        int maxAvg=4000;



        //eSet and seSet
        boolean useSerialFirst=true;// use ExcluededSet
        //PHUE-Miner_maxU
        boolean useCheckNewMaxUtility=true;// maxUtility


        //four pruning strategy
        boolean useTighterUpperBound=true;//use PERU
        boolean useEarlyPeriodicityPruning=true;//maxPer pruning
        boolean useGlobalSupportPruning=true;//preprocessing pruing
        boolean useCEPPruning=true;//candidate event pruning





        PHUEMiner algo1 = new PHUEMiner();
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