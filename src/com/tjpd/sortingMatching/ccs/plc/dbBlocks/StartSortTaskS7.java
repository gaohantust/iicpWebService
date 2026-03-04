package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class StartSortTaskS7 {
    /**
     * 状态	status	Int
     * 任务编号	taskNo	String[40]
     * 套料图型号	casingModel	String[40]
     * 二级分拣工位编号	stationNo2	String[20]
     * 基于排版图原点的抓取点最左侧x坐标 centerReachLeft double
     * 基于排版图原点的抓取点最右侧x坐标 centerReachRight double
     * 钢板X方向偏移量	steelXOffset	double
     * 钢板Y方向偏移量	steelYOffset	double
     * 钢板角度偏移量	steelAngleOffset	double
     * 预留字段 other Array[0..191]
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String taskNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String casingModel;
    @S7Variable(byteOffset=86, type= S7Type.STRING,size = 20)
    public String stationNo2;
    @S7Variable(byteOffset=108, type= S7Type.REAL)
    public Double centerReachLeft;
    @S7Variable(byteOffset=112, type= S7Type.REAL)
    public Double centerReachRight;
    @S7Variable(byteOffset=116, type= S7Type.REAL)
    public Double steel_x_offset;
    @S7Variable(byteOffset=120, type= S7Type.REAL)
    public Double steel_y_offset;
    @S7Variable(byteOffset=124, type= S7Type.REAL)
    public Double steel_angle_offset;
//    @S7Variable(byteOffset=128, type= S7Type.BYTE,arraySize = 191)
//    public Byte[] other = new Byte[191];

}
