package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;
import lombok.Data;

@Data
public class CompleteSortingS7 {
    /**
     * 状态	status	Int
     * 任务编号	taskNo	String[40]
     * 套料图型号	casingModel	String[40]
     * 二级分拣工位编号	stationNo2	String[20]
     */
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String taskNo;
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String casingModel;
    @S7Variable(byteOffset=86, type= S7Type.STRING,size = 20)
    public String stationNo2;
//    @S7Variable(byteOffset=108, type= S7Type.BYTE,arraySize = 191)
//    public Byte[] other = new Byte[191];
}
