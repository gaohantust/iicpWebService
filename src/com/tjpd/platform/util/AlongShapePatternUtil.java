package com.tjpd.platform.util;

import org.springframework.util.StopWatch;

/**
 * @Description 随形码放工具类
 * @Author GH
 * @Date 2023/6/15 19:06:06
 * @Version 1.0
 */
public class AlongShapePatternUtil {

    public static void main(String[] args) throws InterruptedException{
        int palletGridRows = 80 ;
        int palletGridCols = 400 ;
        int partGridRows = 40;
        int partGridClos = 320;
        alongShapePattern( palletGridRows, palletGridCols,  partGridRows, partGridClos); // 位或 直取
       /* palletGridRows=4;
        palletGridCols=4;
        int [][] palletMatrix =  new int[palletGridRows][palletGridCols] ;
        for(int i=0;i<palletGridRows;i++){
            for(int j=0;j<palletGridCols;j++){
                if((i==0 && j==0) || (i==0 && j==2)|| (i==1 && j==1)|| (i==2 && j==1)|| (i==3 && j==2))
                    palletMatrix[i][j] = 1;
                else
                    palletMatrix[i][j] = 0;
            }
        }*/
      /*  getSplitMatrixValue22(palletMatrix,0,0,palletGridRows,palletGridCols,1);
        Long l = 16933L; //1010010001000010 -》 100001000100101
        System.out.println(Long.toBinaryString(l));*/
       // run11( palletGridRows, palletGridCols,  partGridRows, partGridClos); // 字符 直取
      //  run2( palletGridRows, palletGridCols,  partGridRows, partGridClos); // 位或 数组
      //  run1( palletGridRows, palletGridCols,  partGridRows, partGridClos); // 字符 数组
    }

    //按位或直取 3ms
    public static int [] alongShapePattern(int palletGridRows,int palletGridCols, int partGridRows,int partGridClos) throws InterruptedException {
        //展示托盘上工件的放置情况的二维矩阵，托盘网格被放置过工件标识为1，否则为0
        int [][] palletMatrix =  new int[palletGridRows][palletGridCols] ;
        for(int i=0;i<palletGridRows;i++){
            for(int j=0;j<palletGridCols;j++){
                if(i>=39 && j>=79)
                    palletMatrix[i][j] = 0;
                else
                    palletMatrix[i][j] = 1;
            }
        }
        //展示工件形状的二维矩阵，网格被占用工件标识为1，否则为0
        int [][] partMatrix =  new int[partGridRows][partGridClos];
        for(int i=0;i<partGridRows;i++){
            for(int j=0;j<partGridClos;j++){
                partMatrix[i][j] = 1;
            }
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start("task01");
        //工件可划分的网格总数
        int partTotelNum = partGridClos*partGridRows;
        //托盘上是否存在放置工件的位置
        boolean flag = false;
        //跳过所有不可用的区域
        boolean firstUseable = true;
        int [] returnArea = new int[2];
        int  partSplitNums = partTotelNum/Global.MAX_NUMBER_DIGIT+1; //工件可切成片数
        long [] partValues = getSplitMatrixValue2(partMatrix,0,0,partGridRows,partGridClos,partSplitNums);
        for(int x=0;x<palletGridRows-partGridRows;x++){
            if(flag) {
                break;
            }
            for(int y=0;y<palletGridCols-partGridClos;y++){
                if(flag) {
                    break;
                }
                //  long[] palletValus = getSplitMatrixValue2(palletMatrix,x,y,partGridRows,partGridClos,partSplitNums);
                for(int splitNum=1;splitNum <= partSplitNums;splitNum++){
                    long partValue = partValues[splitNum-1];
                    //  long partValue = getSplitMatrixValue22(partMatrix,0,0,partGridRows,partGridClos,splitNum);
                    // long palletValue = palletValus[splitNum-1];
                    long palletValue = getSplitMatrixValue22(palletMatrix,x,y,partGridRows,partGridClos,splitNum);
                    long calResult = palletValue & partValue;
                    if(calResult != 0){ // 分片后的工件有一个网格不能继续放置
                        break;
                    }
                    if(splitNum == partSplitNums){
                        returnArea[0] = x;
                        returnArea[1] = y;
                        flag = true;
                        break;
                    }

                }

            }
        }

        stopWatch.stop();
        if(flag)
            System.out.println("(按位或直取)找到LT位置：" + returnArea[0] + ","+returnArea[1]);
        else
            System.out.println("未找到可用区域");
        System.out.println("处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
        return returnArea;
    }

    //字符 数组 386ms
    public static int [] run1(int palletGridRows,int palletGridCols, int partGridRows,int partGridClos) throws InterruptedException {
        //展示托盘上工件的放置情况的二维矩阵，托盘网格被放置过工件标识为1，否则为0
        int [][] palletMatrix =  new int[palletGridRows][palletGridCols] ;
        for(int i=0;i<palletGridRows;i++){
            for(int j=0;j<palletGridCols;j++){
                if(i>=39 && j>=79)
                    palletMatrix[i][j] = 0;
                else if(i==10 || i==20 || i==30)
                    palletMatrix[i][j] = 0;
                else
                    palletMatrix[i][j] = 1;
            }
        }

        //展示工件形状的二维矩阵，网格被占用工件标识为1，否则为0
        int [][] partMatrix =  new int[partGridRows][partGridClos];
        for(int i=0;i<partGridRows;i++){
            for(int j=0;j<partGridClos;j++){
                partMatrix[i][j] = 1;
            }
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start("task01");
        //工件可划分的网格总数
        int partTotelNum = partGridClos*partGridRows;
        //托盘上是否存在放置工件的位置
        boolean flag = false;
        //跳过所有不可用的区域
        boolean firstUseable = true;
        int [] returnArea = new int[2];
        int  partSplitNums = partTotelNum/Global.MAX_NUMBER_DIGIT+1; //工件可切成片数
        long[] partValue = getSplitMatrixValue1(partMatrix,0,0,partGridRows,partGridClos,partSplitNums);
        for(int x=0;x<palletGridRows-partGridRows;x++){
            if(flag)
                break;
            for(int y=0;y<palletGridCols-partGridClos;y++){
                if(flag)
                    break;
                long[] palletValue = getSplitMatrixValue1(palletMatrix,x,y,partGridRows,partGridClos,partSplitNums);
                for(int splitNum=1;splitNum <= partSplitNums;splitNum++){
                    long calResult = palletValue[splitNum] & partValue[splitNum];
                    if(calResult != 0){ // 分片后的工件有一个网格不能继续放置
                        break;
                    }
                    if(splitNum+1 == partSplitNums){
                        returnArea[0] = x;
                        returnArea[1] = y;
                        flag = true;
                        break;
                    }

                }

            }
        }

        stopWatch.stop();
        if(flag)
            System.out.println("(按字符数组)找到LT位置：" + returnArea[0] + ","+returnArea[1]);
        else
            System.out.println("未找到可用区域");
        System.out.println("处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
        return returnArea;
    }

    //  字符 直取 18ms
    public static int [] run11(int palletGridRows,int palletGridCols, int partGridRows,int partGridClos) throws InterruptedException {

        //展示托盘上工件的放置情况的二维矩阵，托盘网格被放置过工件标识为1，否则为0
        int [][] palletMatrix =  new int[palletGridRows][palletGridCols] ;
        for(int i=0;i<palletGridRows;i++){
            for(int j=0;j<palletGridCols;j++){
                if(i>=39 && j>=79)
                    palletMatrix[i][j] = 0;
                else
                    palletMatrix[i][j] = 1;
            }
        }
        //展示工件形状的二维矩阵，网格被占用工件标识为1，否则为0
        int [][] partMatrix =  new int[partGridRows][partGridClos];
        for(int i=0;i<partGridRows;i++){
            for(int j=0;j<partGridClos;j++){
                partMatrix[i][j] = 1;
            }
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start("task01");
        //工件可划分的网格总数
        int partTotelNum = partGridClos*partGridRows;
        //托盘上是否存在放置工件的位置
        boolean flag = false;
        //跳过所有不可用的区域
        boolean firstUseable = true;
        int [] returnArea = new int[2];
        int  partSplitNums = partTotelNum/Global.MAX_NUMBER_DIGIT+1; //工件可切成片数

        for(int x=0;x<palletGridRows-partGridRows;x++){
            if(flag)
                break;
            for(int y=0;y<palletGridCols-partGridClos;y++){
                if(flag)
                    break;
                for(int splitNum=1;splitNum <= partSplitNums;splitNum++){
                    long partValue = getSplitMatrixValue11(partMatrix,0,0,partGridRows,partGridClos,splitNum);
                    long palletValue = getSplitMatrixValue11(palletMatrix,x,y,partGridRows,partGridClos,splitNum);
                    long calResult = palletValue & partValue;
                    if(calResult != 0){ // 分片后的工件有一个网格不能继续放置
                        break;
                    }
                    if(splitNum+1 == partSplitNums){
                        returnArea[0] = x;
                        returnArea[1] = y;
                        flag = true;
                        break;
                    }

                }

            }
        }

        stopWatch.stop();
        if(flag)
            System.out.println("(按字符直取)找到LT位置：" + returnArea[0] + ","+returnArea[1]);
        else
            System.out.println("未找到可用区域");
        System.out.println("处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
        return returnArea;
    }
    //按位或数组 45ms
    public static int [] run2(int palletGridRows,int palletGridCols, int partGridRows,int partGridClos) throws InterruptedException {

        //展示托盘上工件的放置情况的二维矩阵，托盘网格被放置过工件标识为1，否则为0
        int [][] palletMatrix =  new int[palletGridRows][palletGridCols] ;
        for(int i=0;i<palletGridRows;i++){
            for(int j=0;j<palletGridCols;j++){
                if(i>=39 && j>=79)
                    palletMatrix[i][j] = 0;
                else if(i==10 || i==20 || i==30)
                    palletMatrix[i][j] = 0;
                else
                    palletMatrix[i][j] = 1;
            }
        }
        //展示工件形状的二维矩阵，网格被占用工件标识为1，否则为0
        int [][] partMatrix =  new int[partGridRows][partGridClos];
        for(int i=0;i<partGridRows;i++){
            for(int j=0;j<partGridClos;j++){
                partMatrix[i][j] = 1;
            }
        }

        StopWatch stopWatch = new StopWatch();
        stopWatch.start("task01");
        //工件可划分的网格总数
        int partTotelNum = partGridClos*partGridRows;
        //托盘上是否存在放置工件的位置
        boolean flag = false;
        //跳过所有不可用的区域
        boolean firstUseable = true;
        int [] returnArea = new int[2];
        int  partSplitNums = partTotelNum/Global.MAX_NUMBER_DIGIT+1; //工件可切成片数
        long[] partValue = getSplitMatrixValue2(partMatrix,0,0,partGridRows,partGridClos,partSplitNums);
        for(int x=0;x<palletGridRows-partGridRows;x++){
            if(flag)
                break;
            for(int y=0;y<palletGridCols-partGridClos;y++){
                if(flag)
                    break;
                long[] palletValue = getSplitMatrixValue2(palletMatrix,x,y,partGridRows,partGridClos,partSplitNums);
                for(int splitNum=1;splitNum <= partSplitNums;splitNum++){
                    long calResult = palletValue[splitNum] & partValue[splitNum];
                    if(calResult != 0){ // 分片后的工件有一个网格不能继续放置
                        break;
                    }
                    if(splitNum+1 == partSplitNums){
                        returnArea[0] = x;
                        returnArea[1] = y;
                        flag = true;
                        break;
                    }

                }

            }
        }

        stopWatch.stop();
        if(flag)
            System.out.println("(按位或数组)找到LT位置：" + returnArea[0] + ","+returnArea[1]);
        else
            System.out.println("未找到可用区域");
        System.out.println("处理耗时：" + stopWatch.getLastTaskTimeMillis() + "ms");
        return returnArea;
    }




    /**
     * 获取工件或者托盘工件的占用区域的矩形区域对应的长整型数值
     * @param matrix 工件或者托盘矩阵
     * @param x 返回区域矩阵左上角坐标X值
     * @param y 返回区域矩阵左上角坐标y值
     * @param OffsetX 返回区域矩阵基于左上角的纵向偏移值
     * @param OffsetY 返回区域矩阵基于左上角的横向偏移值
     * @return
     */
/*    static long getMatrixValue(int [][] matrix,int x,int y,int OffsetX,int OffsetY){
        StringBuffer valueStr = new StringBuffer();
        for(int x_=x;x_<x+OffsetX;x_++){
            for(int y_=y;y_<y+OffsetY;y_++){
                valueStr.append(matrix[x_][y_]);
            }
        }
        return Long.parseLong(valueStr.toString(),2); //将二进制字符串转换成长整型数字
    }*/

    //字符 数组
    static long[] getSplitMatrixValue1(int [][] matrix,int x,int y,int OffsetX,int OffsetY,int splitNum){
        long [] msx = new long[splitNum];
        StringBuffer valueStr = new StringBuffer();
        int n = 0;
        int cursor = 0;
        for(int x_= x;x_< x+OffsetX;x_++){
            for(int y_=y;y_< y+OffsetY;y_++){
                if(cursor == Global.MAX_NUMBER_DIGIT){
                    msx[n] = Long.parseLong(valueStr.toString(),2);
                    cursor = 0;
                    valueStr = new StringBuffer();
                    n++;
                }
                valueStr.append(matrix[x_][y_]);
                cursor++;
            }
        }
        if(n == splitNum){
            msx[n-1] = Long.parseLong(valueStr.toString(),2);
        }
        return msx;
    }

    /**
     * 获取工件占用区域的不规则区域对应的长整型数值(按位字符串方式)
     * @param matrix 工件或者托盘矩阵
     * @param x 返回矩阵左上角坐标X值
     * @param y 返回矩阵左上角坐标y值
     * @param OffsetX 返回矩阵基于左上角的纵向偏移值
     * @param OffsetY 返回矩阵基于左上角的横向偏移值
     * @param splitNum 当前被切分块数
     * @return
     */
    //字符 直取 14
    static long getSplitMatrixValue11(int [][] matrix,int x,int y,int OffsetX,int OffsetY,int splitNum){
        StringBuffer valueStr = new StringBuffer();
        //当前块第一个网格基于工件网格矩阵的网格顺序号
        int curFirstCursor = Global.MAX_NUMBER_DIGIT * (splitNum-1)+1;
        int min_row = x +  curFirstCursor/OffsetY;
        int min_col = y +  curFirstCursor%OffsetY;

        int cursor = 0;
        for(int x_= min_row;x_< x+OffsetX;x_++){
            for(int y_=min_col;y_< y+OffsetY;y_++){
                if(cursor == Global.MAX_NUMBER_DIGIT){
                    return Long.parseLong(valueStr.toString(),2);
                }
                valueStr.append(matrix[x_][y_]);
                cursor++;
            }
        }
        return Long.parseLong(valueStr.toString(),2);
    }


    /**
     * 获取工件占用区域的不规则区域对应的长整型数值(按位或方式)
     * @param matrix 工件或者托盘矩阵
     * @param x 返回矩阵左上角坐标X值
     * @param y 返回矩阵左上角坐标y值
     * @param OffsetX 返回矩阵基于左上角的纵向偏移值
     * @param OffsetY 返回矩阵基于左上角的横向偏移值
     * @param partSplitNums 需切分的总块数
     * @return
     */
    //取或 数组// 47ms
    static long[] getSplitMatrixValue2(int [][] matrix,int x,int y,int OffsetX,int OffsetY,int partSplitNums){
        //定义返回的区域数字数组
        long [] dst = new long[partSplitNums];
        //初始化数据
        /*for(int i=0;i<partSplitNums;i++){
            dst[i] = 0;
        }*/
        //纵向遍历游标
        int m = 0;
        //横向遍历游标
        int n = 0;
        //或操作的参数值
        long pattern = 1;
        for(int x_= x;x_<x+OffsetX;x_++){
            for(int y_=y;y_<y+OffsetY;y_++){
                if(matrix[x_][y_] == 1){
                    dst[m] |= pattern; // 采用取或的方式设置该位
                }
                n ++;
                pattern = pattern << 1;
                if (n >= Global.MAX_NUMBER_DIGIT) {
                    n = 0;
                    m ++;
                    pattern = 1;
                }
            }
        }
        return dst;
    }

    /**
     * 获取工件占用区域的不规则区域对应的长整型数值(按位字符串方式)
     * @param matrix 工件或者托盘矩阵
     * @param x 返回矩阵左上角坐标X值
     * @param y 返回矩阵左上角坐标y值
     * @param OffsetX 最小工件矩阵网格行数
     * @param OffsetY 最小工件矩阵网格列数
     * @param splitNum 当前被切分块数
     * @return
     */
    //3ms //取或 直取
    static long getSplitMatrixValue22(int [][] matrix,int x,int y,int OffsetX,int OffsetY,int splitNum){
        long returnValue = 0;
        //当前块第一个网格基于工件网格矩阵的网格顺序号
        int curFirstCursor = Global.MAX_NUMBER_DIGIT * (splitNum-1);
        int min_row = x +  curFirstCursor/OffsetY;
        int min_col = y +  curFirstCursor%OffsetY;
        long pattern = 1;
        //遍历游标
        int cursor = 0;
        for(int x_= min_row;x_< x+OffsetX;x_++){
            for(int y_= min_col;y_< y+OffsetY;y_++){
                if(matrix[x_][y_] == 1){
                    returnValue |= pattern; // 采用取或的方式设置该位
                }
                if (cursor == Global.MAX_NUMBER_DIGIT) {
                    return returnValue;
                }
                pattern = pattern << 1;
                cursor ++;
            }
            min_col = y;
        }
        return returnValue;
    }
}
