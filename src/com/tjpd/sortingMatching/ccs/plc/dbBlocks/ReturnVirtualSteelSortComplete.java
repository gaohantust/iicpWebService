package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class ReturnVirtualSteelSortComplete {
    //状态	status	Int
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //工位编号(二级工位)	station_no	String[40]
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String stationNo;
    //分拣批次号	sort_batch_no	String[40]
    @S7Variable(byteOffset=44, type= S7Type.STRING,size = 40)
    public String sortBatchNo;
    //异常码	error_code	Int
    @S7Variable(byteOffset=86, type= S7Type.WORD)
    public int errorCode;
}
