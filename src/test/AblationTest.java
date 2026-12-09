package test;

import alogrithm.PHUEMiner;

import java.io.IOException;

public class AblationTest {
    public static void main(String[] args) throws IOException {

        // the output files


        String outputFile = "src/dataset/output1.txt";


//a simple test
//        String inputFile = "src/dataset/test.txt";
//        double minUtilityRatio=0.4;
//        int maxDuration = 5;
//        int minPer=1;
//        int maxPer=200;
//        int minAvg=1;
//        int maxAvg=100;

//kosorak
//        String inputFile = "src/dataset/kosarak_100k_utility_spmf.txt";//kosarak_utility_spmf
//        double minUtilityRatio = 0.015;//kosorak mtd=6 100k 0.015 0.04
//        int maxDuration = 6;
//        int minPer=1;
//        int maxPer=500;
//        int minAvg=1;
//        int maxAvg=200;
        // retail
        String inputFile = "src/dataset/retail_utility_spmf.txt";//retail_utility_spmf
        double minUtilityRatio = 0.0025;//retail，mtd=6 ur=0.0025~0.005 per=1-2000-1-1000
        int maxDuration = 6;
        int minPer=1;
        int maxPer=2000;
        int minAvg=1;
        int maxAvg=1000;



// foodmart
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

        boolean useSerialFirst=true;// use ExcluededSet
        boolean useCheckNewMaxUtility=false;// maxUtility

        boolean useGlobalSupportPruning;//preprocessing pruing
        boolean useEarlyPeriodicityPruning;//maxPer pruning
        boolean useCEPPruning;//candidate event pruning
        boolean useTighterUpperBound;//use PERU




        int condition;//ban which strategy
//        for (condition=2;condition<=4;condition+=3){
        for (condition=0;condition<=4;condition+=1){
            switch (condition) {
                case 0 -> {//useAll
//                    continue;//
                    useGlobalSupportPruning=true;//preprocessing pruing
                    useEarlyPeriodicityPruning=true;//maxPer pruning
                    useCEPPruning=true;//candidate event pruning
                    useTighterUpperBound=true;//use PERU
                    break;
                }

                case 1 -> {
//                    continue;//
                    useGlobalSupportPruning = false;//preprocessing pruing
                    useEarlyPeriodicityPruning = true;//maxPer pruning
                    useCEPPruning = true;//candidate event pruning
                    useTighterUpperBound = true;//use PERU
                    break;
                }
                case 2 -> {
//                    continue;
                    useGlobalSupportPruning=true;//preprocessing pruing
                    useEarlyPeriodicityPruning=false;//maxPer pruning
                    useCEPPruning=true;//candidate event pruning
                    useTighterUpperBound=true;//use PERU
                    break;
                }

                case 3 -> {
//                    continue;
                    useGlobalSupportPruning=true;//preprocessing pruing
                    useEarlyPeriodicityPruning=true;//maxPer pruning
                    useCEPPruning=false;//candidate event pruning
                    useTighterUpperBound=true;//use PERU
                    break;
                }

                 default -> {
//                    continue;
                    useGlobalSupportPruning=true;//preprocessing pruing
                    useEarlyPeriodicityPruning=true;//maxPer pruning
                    useCEPPruning=true;//candidate event pruning
                    useTighterUpperBound=false;//use PERU
                }


            }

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
            System.out.println("algo_v："+condition);
            algo1.printStats();

        }

    }
}
