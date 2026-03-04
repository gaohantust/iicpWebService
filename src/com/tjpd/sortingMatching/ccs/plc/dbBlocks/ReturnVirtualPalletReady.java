package com.tjpd.sortingMatching.ccs.plc.dbBlocks;

import com.tjpd.sortingMatching.ccs.plc.s7connector.api.annotation.S7Variable;
import com.tjpd.sortingMatching.ccs.plc.s7connector.impl.utils.S7Type;

public class ReturnVirtualPalletReady {
    //状态 0：默认，1：正常，2：异常。
    @S7Variable(byteOffset=0, type= S7Type.WORD)
    public int status;
    //托盘位置编号
    @S7Variable(byteOffset=2, type= S7Type.STRING,size = 40)
    public String palletPositionNo;
    //异常码
    @S7Variable(byteOffset=44, type= S7Type.WORD)
    public int errorCode;
}
