package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class ReturnVirtualSteelReady {

    //状态
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //托盘位置编号（多个以逗号分割）
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String stationNo;
    //分拣批次号（多个以逗号分割）
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String sortBatchNo;
    @S7Variable(byteOffset=86, type= S7Type.WORD)
    public int errorCode;
}
