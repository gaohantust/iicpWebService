package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

/*
* 发送钢板厚度信息
* */
public class SteelThickness{
    //状态
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;

    //工位编号(二级工位)
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String stationNo;

    //厚度
    @S7Variable(byteOffset=44, type= S7Type.REAL)
    public double thickness;

    //钢板材质
    @S7Variable(byteOffset=48, type= S7Type.STRING,size = 40)
    public String steelMaterial;

    @Override
    public String toString() {
        return "SteelThickness{" +
                "status=" + status +
                ", stationNo='" + stationNo + '\'' +
                ", thickness=" + thickness +
                ", steelMaterial='" + steelMaterial + '\'' +
                '}';
    }
}
