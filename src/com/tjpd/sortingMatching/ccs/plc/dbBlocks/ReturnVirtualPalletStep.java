package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class ReturnVirtualPalletStep {
    //状态
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //托盘位置编号（多个以逗号分割）
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 100)
    public String palletPositionNos;
    //分拣批次号（多个以逗号分割）
    @S7Variable(byteOffset=104, type= S7Type.STRING,size = 200)
    public String sortBatchNos;
    @S7Variable(byteOffset=306, type= S7Type.WORD)
    public int errorCode;

}
